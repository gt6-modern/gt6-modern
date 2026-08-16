#!/usr/bin/env bash

# This file is sourced by qa/run-acceptance.sh.

phase6_condensate_engine='3002 100 3000'

prepare_phase6_fluid_lifecycle() {
    local state=''
    current_step='phase6_condensate_conversion'
    log 'Phase 6: validating real steam-to-distilled-water conversion'
    rcon 'forceload add 3002 3000' >/dev/null
    rcon "setblock ${phase6_condensate_engine} air" >/dev/null
    rcon "setblock ${phase6_condensate_engine} gt6modern:bronze_steam_engine[facing=east]" >/dev/null
    rcon "data merge block ${phase6_condensate_engine} {gt6modern_machine:{schema_version:3,steam_tank:{schema_version:1,fluid_id:\"gt6modern:steam\",amount_mb:200L},condensate_tank:{schema_version:1},stored_kinetic_units:0L,stopped:0b,piston_phase:0}}" >/dev/null
    wait_for_block_text "$phase6_condensate_engine" 'gt6modern:distilled_water' 10
    state="$(rcon "data get block ${phase6_condensate_engine} gt6modern_machine")"
    assert_text "$state" 'amount_mb: 1L' 'Engine must retain exactly one mB condensate'
    assert_text "$state" 'stored_kinetic_units: 50L' 'Condensate conversion must retain 50 KU'
}

verify_phase6_fluid_lifecycle() {
    local state=''
    current_step='phase6_condensate_restart'
    log 'Phase 6: validating condensate survives the real server restart'
    rcon 'forceload add 3002 3000' >/dev/null
    state="$(rcon "data get block ${phase6_condensate_engine} gt6modern_machine")"
    assert_text "$state" 'gt6modern:distilled_water' 'Condensate identity must survive restart'
    assert_text "$state" 'amount_mb: 1L' 'Condensate amount must survive restart exactly'
    rcon "setblock ${phase6_condensate_engine} air" >/dev/null
    rcon 'forceload remove 3002 3000' >/dev/null
}
