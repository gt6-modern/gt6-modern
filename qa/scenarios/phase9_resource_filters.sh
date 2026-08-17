#!/usr/bin/env bash

# This file is sourced by qa/run-acceptance.sh.

phase9_filter_item_pipe='3050 100 3050'
phase9_filter_item_chest='3051 100 3050'
phase9_filter_fluid_source='3055 100 3050'
phase9_filter_fluid_target='3056 100 3050'

prepare_phase9_resource_filters() {
    local state=''
    current_step='phase9_resource_filters'
    log 'Phase 9: validating real item/fluid whitelist covers without resource loss'
    rcon 'forceload add 3050 3050 3056 3050' >/dev/null
    rcon 'fill 3050 100 3050 3056 100 3050 air' >/dev/null

    rcon "setblock ${phase9_filter_item_pipe} gt6modern:brass_item_pipe" >/dev/null
    rcon "setblock ${phase9_filter_item_chest} minecraft:chest[facing=south]" >/dev/null
    rcon "data merge block ${phase9_filter_item_pipe} {gt6modern_attachments:{schema_version:1,sides:[{side:\"east\",id:\"gt6modern:item_filter_cover\",configuration:{filter:\"minecraft:iron_ingot\"},state:{mode:\"whitelist\"}}]},gt6modern_item_pipe:{schema_version:1,inventory:{Size:1,Items:[{Slot:0b,id:\"minecraft:gold_ingot\",count:5}]},counter_window:0L,transfers:0}}" >/dev/null
    sleep 2
    state="$(rcon "data get block ${phase9_filter_item_pipe} gt6modern_item_pipe")"
    assert_text "$state" 'minecraft:gold_ingot' 'Item whitelist must retain rejected Gold Ingots'
    assert_text "$state" 'count: 5' 'Rejected item count must remain exact'
    state="$(rcon "data get block ${phase9_filter_item_chest}")"
    assert_not_text "$state" 'minecraft:gold_ingot' 'Item whitelist must not leak Gold Ingots'

    rcon "data modify block ${phase9_filter_item_pipe} gt6modern_item_pipe.inventory.Items set value [{Slot:0b,id:\"minecraft:iron_ingot\",count:5}]" >/dev/null
    wait_for_block_data "$phase9_filter_item_chest" 'Items' 'minecraft:iron_ingot' 20
    state="$(rcon "data get block ${phase9_filter_item_chest}")"
    assert_text "$state" 'count: 5' 'Item whitelist must deliver exactly five matching items'
    assert_not_text "$state" 'minecraft:gold_ingot' 'Rejected item must never appear at destination'
    rcon "setblock ${phase9_filter_item_chest} gt6modern:brass_item_pipe" >/dev/null
    assert_block_state \
        "$phase9_filter_item_pipe" \
        'gt6modern:brass_item_pipe[east=false]' \
        'Item Filter face must not reconnect to a later adjacent item pipe'
    assert_block_state \
        "$phase9_filter_item_chest" \
        'gt6modern:brass_item_pipe[west=false]' \
        'Adjacent item pipe must see the filtered face as disconnected'

    rcon "setblock ${phase9_filter_fluid_source} gt6modern:bronze_fluid_pipe" >/dev/null
    rcon "setblock ${phase9_filter_fluid_target} gt6modern:bronze_fluid_pipe" >/dev/null
    rcon "data merge block ${phase9_filter_fluid_source} {gt6modern_attachments:{schema_version:1,sides:[{side:\"east\",id:\"gt6modern:fluid_filter_cover\",configuration:{filter:\"gt6modern:steam\"},state:{mode:\"whitelist\"}}]},gt6modern_pipe:{schema_version:1,tank:{schema_version:1,fluid_id:\"gt6modern:distilled_water\",amount_mb:900L}}}" >/dev/null
    sleep 2
    state="$(rcon "data get block ${phase9_filter_fluid_source} gt6modern_pipe")"
    assert_text "$state" 'gt6modern:distilled_water' 'Fluid whitelist must retain rejected Distilled Water'
    assert_text "$state" 'amount_mb: 900L' 'Rejected fluid amount must remain exact'
    state="$(rcon "data get block ${phase9_filter_fluid_target} gt6modern_pipe")"
    assert_not_text "$state" 'fluid_id' 'Fluid whitelist must not leak a rejected fluid'

    rcon "data merge block ${phase9_filter_fluid_source} {gt6modern_pipe:{schema_version:1,tank:{schema_version:1,fluid_id:\"gt6modern:steam\",amount_mb:900L}}}" >/dev/null
    wait_for_block_data "$phase9_filter_fluid_target" 'gt6modern_pipe' 'gt6modern:steam' 20
    state="$(rcon "data get block ${phase9_filter_fluid_target} gt6modern_pipe")"
    assert_text "$state" 'gt6modern:steam' 'Fluid whitelist must deliver matching Steam'
    assert_not_text "$state" 'gt6modern:distilled_water' 'Rejected fluid must never appear at destination'

    state="$(rcon "data get block ${phase9_filter_item_pipe} gt6modern_attachments")"
    assert_text "$state" 'minecraft:iron_ingot' 'Item filter identity must be saved'
    state="$(rcon "data get block ${phase9_filter_fluid_source} gt6modern_attachments")"
    assert_text "$state" 'gt6modern:steam' 'Fluid filter identity must be saved'
    rcon 'save-all flush' >/dev/null
}

verify_phase9_resource_filters() {
    local state=''
    current_step='phase9_resource_filters_restart'
    log 'Phase 9: validating resource filters after server restart'
    rcon 'forceload add 3050 3050 3056 3050' >/dev/null
    state="$(rcon "data get block ${phase9_filter_item_pipe} gt6modern_attachments")"
    assert_text "$state" 'gt6modern:item_filter_cover' 'Item Filter cover must survive restart'
    assert_text "$state" 'filter: "minecraft:iron_ingot"' 'Item filter target must survive restart'
    assert_text "$state" 'mode: "whitelist"' 'Item filter mode must survive restart'
    state="$(rcon "data get block ${phase9_filter_fluid_source} gt6modern_attachments")"
    assert_text "$state" 'gt6modern:fluid_filter_cover' 'Fluid Filter cover must survive restart'
    assert_text "$state" 'filter: "gt6modern:steam"' 'Fluid filter target must survive restart'
    rcon 'fill 3050 100 3050 3056 100 3050 air' >/dev/null
    rcon 'forceload remove 3050 3050 3056 3050' >/dev/null
}
