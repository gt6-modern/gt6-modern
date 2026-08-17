#!/usr/bin/env bash

# This file is sourced by qa/run-acceptance.sh.

phase9_pipe='3040 100 3040'
phase9_lamp_east='3041 100 3040'
phase9_lamp_west='3039 100 3040'

prepare_phase9_redstone_cover() {
    local state=''
    current_step='phase9_redstone_cover'
    log 'Phase 9: validating a saved side-specific Redstone Emitter cover'
    rcon 'forceload add 3039 3040 3041 3040' >/dev/null
    rcon 'fill 3039 100 3040 3041 100 3040 air' >/dev/null
    rcon "setblock ${phase9_pipe} gt6modern:bronze_fluid_pipe" >/dev/null
    rcon "data merge block ${phase9_pipe} {gt6modern_attachments:{schema_version:1,sides:[{side:\"east\",id:\"gt6modern:redstone_emitter_cover\",configuration:{strong:\"0\"},state:{signal:\"15\"}}]}}" >/dev/null
    rcon "setblock ${phase9_lamp_east} minecraft:redstone_lamp" >/dev/null
    rcon "setblock ${phase9_lamp_west} minecraft:redstone_lamp" >/dev/null

    assert_block_state \
        "$phase9_lamp_east" \
        'minecraft:redstone_lamp[lit=true]' \
        'East-side Redstone Emitter must power its adjacent lamp'
    assert_block_state \
        "$phase9_lamp_west" \
        'minecraft:redstone_lamp[lit=false]' \
        'Redstone Emitter must not power the opposite face'
    state="$(rcon "data get block ${phase9_pipe} gt6modern_attachments")"
    assert_text "$state" 'gt6modern:redstone_emitter_cover' 'Cover identity must be saved'
    assert_text "$state" 'signal: "15"' 'Cover signal must be saved exactly'
    assert_text "$state" 'strong: "0"' 'Weak/strong configuration must be saved exactly'
    rcon 'save-all flush' >/dev/null
}

verify_phase9_redstone_cover() {
    local state=''
    current_step='phase9_redstone_cover_restart'
    log 'Phase 9: validating cover state, geometry and redstone after restart'
    rcon 'forceload add 3039 3040 3041 3040' >/dev/null
    assert_block_state \
        "$phase9_lamp_east" \
        'minecraft:redstone_lamp[lit=true]' \
        'Saved Redstone Emitter signal must remain active after restart'
    state="$(rcon "data get block ${phase9_pipe} gt6modern_attachments")"
    assert_text "$state" 'signal: "15"' 'Saved Redstone Emitter signal must survive restart'
    rcon 'fill 3039 100 3040 3041 100 3040 air' >/dev/null
    rcon 'forceload remove 3039 3040 3041 3040' >/dev/null
}
