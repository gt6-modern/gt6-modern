#!/usr/bin/env bash

# This file is sourced by qa/run-acceptance.sh. It intentionally uses the
# harness functions instead of starting its own Minecraft process.

run_phase5_powered_chain() {
    local engine='3000 100 3000'
    local crusher='3001 100 3000'
    local state=''
    local progress=0

    current_step='phase5_no_power_pause'
    log 'Phase 5: validating no-power pause on the real server'
    rcon 'forceload add 3000 3000 3001 3000' >/dev/null
    rcon "setblock ${engine} air" >/dev/null
    rcon "setblock ${crusher} air" >/dev/null
    rcon "setblock ${engine} gt6modern:bronze_steam_engine[facing=east]" >/dev/null
    rcon "setblock ${crusher} gt6modern:kinetic_crusher[facing=east]" >/dev/null
    rcon "data merge block ${crusher} {gt6modern_machine:{inventory:{Size:2,Items:[{Slot:0b,id:\"gt6modern:copper_ore\",count:1}]}}}" >/dev/null
    sleep 3
    state="$(rcon "data get block ${crusher} gt6modern_machine")"
    assert_text "$state" 'phase: "IDLE"' 'Crusher must remain idle without KU'
    assert_text "$state" 'stored_units: 0L' 'Crusher must not invent KU'
    assert_text "$state" 'gt6modern:copper_ore' 'Crusher must retain its input without KU'

    current_step='phase5_direct_powered_processing'
    log 'Phase 5: validating direct Bronze Steam Engine to Crusher KU transfer'
    rcon "data merge block ${engine} {gt6modern_machine:{stored_kinetic_units:24000L,piston_phase:0}}" >/dev/null
    wait_for_block_text "$crusher" 'gt6modern:copper_crushed' 20
    state="$(rcon "data get block ${crusher} gt6modern_machine")"
    assert_text "$state" 'phase: "IDLE"' 'Crusher must return to idle after completion'
    assert_text "$state" 'count: 2' 'Copper recipe must produce exactly two outputs'
    assert_not_text "$state" 'gt6modern:copper_ore' 'Consumed Copper input must not remain'

    current_step='phase5_save_restart'
    log 'Phase 5: validating mid-process save, stop and restart'
    rcon "setblock ${engine} air" >/dev/null
    rcon "setblock ${crusher} air" >/dev/null
    rcon "setblock ${engine} gt6modern:bronze_steam_engine[facing=east]" >/dev/null
    rcon "setblock ${crusher} gt6modern:kinetic_crusher[facing=east]" >/dev/null
    rcon "data merge block ${crusher} {gt6modern_machine:{inventory:{Size:2,Items:[{Slot:0b,id:\"gt6modern:iron_ore\",count:1}]}}}" >/dev/null
    rcon "data merge block ${engine} {gt6modern_machine:{stored_kinetic_units:24000L,piston_phase:0}}" >/dev/null

    for _ in $(seq 1 15); do
        state="$(rcon "data get block ${crusher} gt6modern_machine")"
        if [[ $state =~ progress:\ ([0-9]+)L ]]; then
            progress="${BASH_REMATCH[1]}"
            if (( progress >= 20 && progress < 384 )); then
                break
            fi
        fi
        sleep 1
    done
    if (( progress < 20 || progress >= 384 )); then
        fail "Iron did not reach a usable mid-process save point; progress=${progress}"
    fi
    saved_progress="$progress"
    rcon 'save-all flush' >/dev/null
    stop_acceptance_server

    start_acceptance_server "$report_directory/server-restart.log"
    current_step='phase5_restart_completion'
    rcon 'forceload add 3000 3000 3001 3000' >/dev/null
    state="$(rcon "data get block ${crusher} gt6modern_machine")"
    if [[ $state == *'progress: '* ]] && [[ $state =~ progress:\ ([0-9]+)L ]]; then
        local restored_progress="${BASH_REMATCH[1]}"
        if (( restored_progress < saved_progress )); then
            fail "Iron progress moved backwards after restart: saved=${saved_progress}, restored=${restored_progress}"
        fi
    fi

    wait_for_block_text "$crusher" 'gt6modern:iron_dust' 60
    state="$(rcon "data get block ${crusher} gt6modern_machine")"
    assert_text "$state" 'phase: "IDLE"' 'Crusher must finish after restart'
    assert_text "$state" 'gt6modern:iron_dust' 'Iron recipe must produce Iron Dust after restart'
    assert_text "$state" 'count: 2' 'Iron recipe must produce exactly two Iron Dust outputs after restart'
    assert_not_text "$state" 'gt6modern:iron_ore' 'Iron input must not be duplicated after restart'
    rcon 'forceload remove 3000 3000 3001 3000' >/dev/null

    server_world_status='passed'
}
