#!/usr/bin/env bash

# This file is sourced by qa/run-acceptance.sh.

phase9_control_item_pipe='3060 100 3060'
phase9_control_item_chest='3061 100 3060'
phase9_control_item_input='3060 100 3059'
phase9_control_fluid_source='3065 100 3060'
phase9_control_fluid_target='3066 100 3060'
phase9_control_fluid_input='3065 100 3059'

prepare_phase9_cover_control() {
    local state=''
    current_step='phase9_cover_control_blocked'
    log 'Phase 9: validating unpowered Cover Controllers close normal Shutters'
    rcon 'forceload add 3060 3059 3066 3060' >/dev/null
    rcon 'fill 3060 100 3059 3066 100 3060 air' >/dev/null

    rcon "setblock ${phase9_control_item_pipe} gt6modern:brass_item_pipe" >/dev/null
    rcon "setblock ${phase9_control_item_chest} minecraft:chest[facing=south]" >/dev/null
    rcon "data merge block ${phase9_control_item_pipe} {gt6modern_attachments:{schema_version:1,sides:[{side:\"north\",id:\"gt6modern:cover_controller\",configuration:{},state:{mode:\"input_on\"}},{side:\"east\",id:\"gt6modern:shutter_cover\",configuration:{},state:{mode:\"normal\"}}]},gt6modern_item_pipe:{schema_version:1,inventory:{Size:1,Items:[{Slot:0b,id:\"minecraft:iron_ingot\",count:5}]},counter_window:0L,transfers:0}}" >/dev/null
    sleep 2
    assert_block_state \
        "$phase9_control_item_pipe" \
        'gt6modern:brass_item_pipe[east=false]' \
        'Stopped normal Shutter must hide the item connection'
    state="$(rcon "data get block ${phase9_control_item_pipe} gt6modern_item_pipe")"
    assert_text "$state" 'minecraft:iron_ingot' 'Closed Shutter must retain the item source'
    assert_text "$state" 'count: 5' 'Closed Shutter must retain all five items'
    state="$(rcon "data get block ${phase9_control_item_chest}")"
    assert_not_text "$state" 'minecraft:iron_ingot' 'Closed Shutter must not leak items'
    state="$(rcon "data get block ${phase9_control_item_pipe} gt6modern_attachments.host_state")"
    assert_text "$state" 'stopped: 1b' 'Unpowered default controller must stop its covers'

    rcon "setblock ${phase9_control_fluid_source} gt6modern:bronze_fluid_pipe" >/dev/null
    rcon "setblock ${phase9_control_fluid_target} gt6modern:bronze_fluid_pipe" >/dev/null
    rcon "data merge block ${phase9_control_fluid_source} {gt6modern_attachments:{schema_version:1,sides:[{side:\"north\",id:\"gt6modern:cover_controller\",configuration:{},state:{mode:\"input_on\"}},{side:\"east\",id:\"gt6modern:shutter_cover\",configuration:{},state:{mode:\"normal\"}}]},gt6modern_pipe:{schema_version:1,tank:{schema_version:1,fluid_id:\"gt6modern:steam\",amount_mb:900L}}}" >/dev/null
    sleep 2
    assert_block_state \
        "$phase9_control_fluid_source" \
        'gt6modern:bronze_fluid_pipe[east=false]' \
        'Stopped normal Shutter must hide the fluid connection'
    assert_block_state \
        "$phase9_control_fluid_target" \
        'gt6modern:bronze_fluid_pipe[west=false]' \
        'Fluid neighbor must see the closed Shutter reciprocally'
    state="$(rcon "data get block ${phase9_control_fluid_source} gt6modern_pipe")"
    assert_text "$state" 'gt6modern:steam' 'Closed Shutter must retain Steam identity'
    assert_text "$state" 'amount_mb: 900L' 'Closed Shutter must retain all 900 mB'
    state="$(rcon "data get block ${phase9_control_fluid_target} gt6modern_pipe")"
    assert_not_text "$state" 'fluid_id' 'Closed Shutter must not leak fluid'
    rcon 'save-all flush' >/dev/null
}

verify_phase9_cover_control() {
    local state=''
    current_step='phase9_cover_control_restart'
    log 'Phase 9: validating saved control state then powered Shutter reopening'
    rcon 'forceload add 3060 3059 3066 3060' >/dev/null

    state="$(rcon "data get block ${phase9_control_item_pipe} gt6modern_attachments")"
    assert_text "$state" 'gt6modern:cover_controller' 'Cover Controller must survive restart'
    assert_text "$state" 'gt6modern:shutter_cover' 'Item Shutter must survive restart'
    assert_text "$state" 'stopped: 1b' 'Stopped host state must survive restart'
    state="$(rcon "data get block ${phase9_control_item_pipe} gt6modern_item_pipe")"
    assert_text "$state" 'count: 5' 'Restarted closed Shutter must retain all items'

    rcon "setblock ${phase9_control_item_input} minecraft:redstone_block" >/dev/null
    wait_for_block_data "$phase9_control_item_chest" 'Items' 'minecraft:iron_ingot' 20
    assert_block_state \
        "$phase9_control_item_pipe" \
        'gt6modern:brass_item_pipe[east=true]' \
        'Powered default controller must reopen the item Shutter'
    state="$(rcon "data get block ${phase9_control_item_chest}")"
    assert_text "$state" 'count: 5' 'Reopened Shutter must deliver exactly five items'
    state="$(rcon "data get block ${phase9_control_item_pipe} gt6modern_item_pipe")"
    assert_not_text "$state" 'minecraft:iron_ingot' 'Reopened Shutter must not duplicate items'
    state="$(rcon "data get block ${phase9_control_item_pipe} gt6modern_attachments.host_state")"
    assert_text "$state" 'stopped: 0b' 'Powered default controller must resume its covers'

    state="$(rcon "data get block ${phase9_control_fluid_source} gt6modern_attachments")"
    assert_text "$state" 'gt6modern:cover_controller' 'Fluid controller must survive restart'
    assert_text "$state" 'gt6modern:shutter_cover' 'Fluid Shutter must survive restart'
    rcon "setblock ${phase9_control_fluid_input} minecraft:redstone_block" >/dev/null
    wait_for_block_data "$phase9_control_fluid_target" 'gt6modern_pipe' 'gt6modern:steam' 20
    sleep 1
    assert_block_state \
        "$phase9_control_fluid_source" \
        'gt6modern:bronze_fluid_pipe[east=true]' \
        'Powered default controller must reopen the fluid Shutter'
    assert_block_state \
        "$phase9_control_fluid_target" \
        'gt6modern:bronze_fluid_pipe[west=true]' \
        'Fluid Shutter reopening must be reciprocal'
    state="$(rcon "data get block ${phase9_control_fluid_source} gt6modern_pipe")"
    assert_text "$state" 'amount_mb: 450L' 'Fluid source must retain exactly half after equalization'
    state="$(rcon "data get block ${phase9_control_fluid_target} gt6modern_pipe")"
    assert_text "$state" 'amount_mb: 450L' 'Fluid target must receive exactly half after equalization'

    rcon 'fill 3060 100 3059 3066 100 3060 air' >/dev/null
    rcon 'forceload remove 3060 3059 3066 3060' >/dev/null
}
