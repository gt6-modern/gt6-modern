#!/usr/bin/env bash

# This file is sourced by qa/run-acceptance.sh.

phase8_fluid_source='3020 100 3020'
phase8_fluid_middle='3021 100 3020'
phase8_fluid_output='3022 100 3020'
phase8_fluid_engine='3023 100 3020'
phase8_item_source='3030 100 3020'
phase8_item_middle='3031 100 3020'
phase8_item_output='3032 100 3020'
phase8_item_chest='3033 100 3020'

assert_block_state() {
    local position="$1"
    local expected_state="$2"
    local description="$3"
    local response=''
    response="$(rcon "execute if block ${position} ${expected_state} run data get block ${position}")"
    assert_not_text "$response" 'Test failed' "$description"
    assert_not_text "$response" 'That block is not a block entity' "$description"
}

wait_for_block_data() {
    local position="$1"
    local path="$2"
    local expected="$3"
    local timeout_seconds="$4"
    local state=''
    for _ in $(seq 1 "$timeout_seconds"); do
        state="$(rcon "data get block ${position} ${path}")"
        if [[ $state == *"$expected"* ]]; then
            return 0
        fi
        sleep 1
    done
    fail "Timed out waiting for $expected at $position path $path; last state: $state"
}

prepare_phase8_transport() {
    local state=''
    current_step='phase8_transport_connections'
    log 'Phase 8: validating real pipe connection states and medium geometry hosts'
    rcon 'forceload add 3020 3020 3033 3020' >/dev/null
    rcon 'fill 3020 100 3020 3033 100 3020 air' >/dev/null

    rcon "setblock ${phase8_fluid_source} gt6modern:bronze_fluid_pipe" >/dev/null
    rcon "setblock ${phase8_fluid_middle} gt6modern:bronze_fluid_pipe" >/dev/null
    rcon "setblock ${phase8_fluid_output} gt6modern:bronze_fluid_pipe" >/dev/null
    rcon "setblock ${phase8_fluid_engine} gt6modern:bronze_steam_engine[facing=east]" >/dev/null
    rcon "data merge block ${phase8_fluid_engine} {gt6modern_machine:{stopped:1b}}" >/dev/null

    assert_block_state \
        "$phase8_fluid_middle" \
        'gt6modern:bronze_fluid_pipe[east=true,west=true]' \
        'Middle fluid pipe must expose reciprocal east/west rendering state'
    assert_block_state \
        "$phase8_fluid_output" \
        'gt6modern:bronze_fluid_pipe[east=true,west=true]' \
        'Stopped Engine rear port must remain physically connected'

    current_step='phase8_fluid_distribution'
    log 'Phase 8: validating bounded fluid distribution through a real pipe line'
    rcon "data merge block ${phase8_fluid_source} {gt6modern_pipe:{schema_version:1,tank:{schema_version:1,fluid_id:\"gt6modern:steam\",amount_mb:900L}}}" >/dev/null
    wait_for_block_data "$phase8_fluid_output" 'gt6modern_pipe' 'gt6modern:steam' 20
    state="$(rcon "data get block ${phase8_fluid_source} gt6modern_pipe")"
    assert_text "$state" 'gt6modern:steam' 'Fluid source must retain the transported fluid identity'
    state="$(rcon "data get block ${phase8_fluid_middle} gt6modern_pipe")"
    assert_text "$state" 'gt6modern:steam' 'Fluid middle pipe must receive Steam'
    state="$(rcon "data get block ${phase8_fluid_output} gt6modern_pipe")"
    assert_text "$state" 'gt6modern:steam' 'Fluid output pipe must receive Steam'

    rcon "data merge block ${phase8_fluid_engine} {gt6modern_machine:{stopped:0b}}" >/dev/null
    wait_for_block_text "$phase8_fluid_engine" 'gt6modern:distilled_water' 20
    state="$(rcon "data get block ${phase8_fluid_engine} gt6modern_machine")"
    assert_text "$state" 'gt6modern:distilled_water' 'Steam must traverse the pipe line into the Engine'

    current_step='phase8_item_routing'
    log 'Phase 8: validating cached weighted item routing into a real chest'
    rcon "setblock ${phase8_item_source} gt6modern:brass_item_pipe" >/dev/null
    rcon "setblock ${phase8_item_middle} gt6modern:brass_item_pipe" >/dev/null
    rcon "setblock ${phase8_item_output} gt6modern:brass_item_pipe" >/dev/null
    rcon "setblock ${phase8_item_chest} minecraft:chest[facing=south]" >/dev/null
    assert_block_state \
        "$phase8_item_middle" \
        'gt6modern:brass_item_pipe[east=true,west=true]' \
        'Middle item pipe must expose reciprocal east/west rendering state'
    assert_block_state \
        "$phase8_item_output" \
        'gt6modern:brass_item_pipe[east=true,west=true]' \
        'Output item pipe must connect to the chest capability'

    rcon "data merge block ${phase8_item_source} {gt6modern_item_pipe:{schema_version:1,inventory:{Size:1,Items:[{Slot:0b,id:\"minecraft:iron_ingot\",count:5}]},counter_window:0L,transfers:0}}" >/dev/null
    wait_for_block_data "$phase8_item_chest" 'Items' 'minecraft:iron_ingot' 20
    state="$(rcon "data get block ${phase8_item_chest}")"
    assert_text "$state" 'count: 5' 'Item route must deliver exactly five Iron Ingots'
    state="$(rcon "data get block ${phase8_item_source} gt6modern_item_pipe")"
    assert_not_text "$state" 'minecraft:iron_ingot' 'Item source must not duplicate delivered contents'
}

verify_phase8_transport() {
    local state=''
    current_step='phase8_transport_restart'
    log 'Phase 8: validating pipe graph and transported state after server restart'
    rcon 'forceload add 3020 3020 3033 3020' >/dev/null
    assert_block_state \
        "$phase8_fluid_middle" \
        'gt6modern:bronze_fluid_pipe[east=true,west=true]' \
        'Fluid connections must reconstruct after restart'
    assert_block_state \
        "$phase8_item_middle" \
        'gt6modern:brass_item_pipe[east=true,west=true]' \
        'Item connections must reconstruct after restart'
    state="$(rcon "data get block ${phase8_item_chest}")"
    assert_text "$state" 'minecraft:iron_ingot' 'Delivered item identity must survive restart'
    assert_text "$state" 'count: 5' 'Delivered item count must survive restart exactly'
    state="$(rcon "data get block ${phase8_fluid_engine} gt6modern_machine")"
    assert_text "$state" 'gt6modern:distilled_water' 'Pipe-delivered condensate must survive restart'
    rcon 'fill 3020 100 3020 3033 100 3020 air' >/dev/null
    rcon 'forceload remove 3020 3020 3033 3020' >/dev/null
}
