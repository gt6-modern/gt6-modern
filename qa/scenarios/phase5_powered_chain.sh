#!/usr/bin/env bash

# This file is sourced by qa/run-acceptance.sh. It intentionally uses the
# harness functions instead of starting its own Minecraft process.

verify_phase5_restart_state() {
    local crusher="$1"
    local saved_progress="$2"
    local require_completed="${3:-0}"
    local state=''
    local processing=''
    local phase=''

    if ! state="$(rcon "data get block ${crusher} gt6modern_machine")"; then
        fail 'Failed to read Crusher state after restart'
        return 1
    fi
    if [[ ! $state =~ processing:\ \{(.*)\},\ kinetic_energy: ]]; then
        fail "Crusher restart state has malformed processing snapshot; actual: $state"
        return 1
    fi
    processing="${BASH_REMATCH[1]}"
    if [[ ! $processing =~ (^|,\ )phase:\ \"([A-Z_]+)\"($|,\ ) ]]; then
        fail "Crusher restart state has missing or malformed processing phase; actual: $state"
        return 1
    fi
    phase="${BASH_REMATCH[2]}"
    if (( require_completed != 0 )) && [[ $phase != IDLE ]]; then
        fail "Crusher must be IDLE after waiting for restart completion; actual phase: $phase"
        return 1
    fi

    case "$phase" in
        PROCESSING|AWAITING_COMPLETION|OUTPUT_BLOCKED)
            if [[ ! $processing =~ (^|,\ )progress:\ ([0-9]+)L($|,\ ) ]]; then
                fail "Crusher $phase restart state requires Long progress; actual: $state"
                return 1
            fi
            local restored_progress="${BASH_REMATCH[2]}"
            if (( restored_progress < saved_progress )); then
                fail "Copper progress moved backwards after restart: saved=${saved_progress}, restored=${restored_progress}"
                return 1
            fi
            ;;
        IDLE)
            if [[ ! $state =~ inventory:\ \{Size:\ 2,\ Items:\ \[([^\]]*)\] ]]; then
                fail "Completed Crusher restart state has malformed inventory; actual: $state"
                return 1
            fi
            local items="${BASH_REMATCH[1]}"
            local remaining_items="$items"
            local output_stack=''
            local input_present=0
            while [[ $remaining_items =~ (\{[^\{\}]*\}) ]]; do
                local item_stack="${BASH_REMATCH[1]}"
                remaining_items="${remaining_items#*"$item_stack"}"
                if [[ $item_stack =~ (^|\{|,\ )Slot:\ 0($|,\ |\}) ]]; then
                    input_present=1
                elif [[ $item_stack =~ (^|\{|,\ )Slot:\ 1($|,\ |\}) ]]; then
                    output_stack="$item_stack"
                fi
            done
            if [[ -z $output_stack ]]; then
                fail "Completed Crusher must contain an output stack in Slot 1; actual: $state"
                return 1
            fi
            if [[ ! $output_stack =~ id:\ \"gt6modern:copper_crushed\"($|,|\}) ]] \
                || [[ ! $output_stack =~ count:\ 2($|,|\}) ]]; then
                fail "Completed Crusher must contain exactly two Crushed Copper in output Slot 1; actual: $state"
                return 1
            fi
            if (( input_present != 0 )); then
                fail "Completed Crusher must have no input remaining; actual: $state"
                return 1
            fi
            ;;
        *)
            fail "Crusher restart state has unknown processing phase: $phase"
            return 1
            ;;
    esac
}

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
    rcon "data merge block ${crusher} {gt6modern_machine:{inventory:{Size:2,Items:[{Slot:0b,id:\"gt6modern:copper_ore\",count:1}]}}}" >/dev/null
    rcon "data merge block ${engine} {gt6modern_machine:{stored_kinetic_units:24000L,piston_phase:0}}" >/dev/null

    for _ in $(seq 1 15); do
        state="$(rcon "data get block ${crusher} gt6modern_machine")"
        if [[ $state =~ progress:\ ([0-9]+)L ]]; then
            progress="${BASH_REMATCH[1]}"
            if (( progress >= 20 && progress < 128 )); then
                break
            fi
        fi
        sleep 1
    done
    if (( progress < 20 || progress >= 128 )); then
        fail "Copper did not reach a usable mid-process save point; progress=${progress}"
    fi
    saved_progress="$progress"
    rcon 'save-all flush' >/dev/null
    stop_acceptance_server

    start_acceptance_server "$report_directory/server-restart.log"
    current_step='phase5_restart_completion'
    rcon 'forceload add 3000 3000 3001 3000' >/dev/null
    verify_phase5_restart_state "$crusher" "$saved_progress" 0 || return

    wait_for_block_text "$crusher" 'gt6modern:copper_crushed' 60
    verify_phase5_restart_state "$crusher" "$saved_progress" 1 || return
    rcon 'forceload remove 3000 3000 3001 3000' >/dev/null

    server_world_status='passed'
}
