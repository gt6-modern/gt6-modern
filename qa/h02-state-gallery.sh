#!/usr/bin/env bash
# Prepared fixture only. Root executes on the disposable H02 visual server.
set -Eeuo pipefail
script_directory="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
rcon() {
    perl "$script_directory/rcon.pl" "${GT6_VISUAL_RCON_HOST:-127.0.0.1}" \
        "${GT6_VISUAL_RCON_PORT:-25596}" \
        "${GT6_VISUAL_RCON_PASSWORD:-gt6-visual-qa-local-only}" "$1"
}
rcon 'kill @e[tag=h02_state_gallery]'
rcon 'forceload add 430 420 474 436'
rcon 'fill 430 99 420 474 99 436 minecraft:smooth_stone'
rcon 'fill 430 100 420 474 109 428 minecraft:air'
# This is the fixed disposable QA player, not a production player's inventory.
rcon 'clear VisualQA'
tool_index=0
tool() {
    local id="$1" primary="$2" secondary="$3" damage="$4" energy="$5" capacity="$6" mode="$7"
    local state="{version:1,primary_material:\"gt6modern:$primary\",secondary_material:\"gt6modern:$secondary\",maximum_durability:1000L,damage:${damage}L,stored_energy:${energy}L,energy_capacity:${capacity}L,voltage:32L,mode:\"$mode\"}"
    local x=$((436 + tool_index * 2))
    rcon "summon minecraft:item_display $x 104 420 {Tags:[\"h02_state_gallery\"],billboard:\"center\",item_display:\"gui\",item:{id:\"gt6modern:standalone_tool_$id\",count:1,components:{\"gt6modern:tool_state\":$state}}}"
    rcon "summon minecraft:text_display $x 103 421 {Tags:[\"h02_state_gallery\"],billboard:\"center\",background:0,text:'{\"text\":\"$id $primary/$secondary d=$damage E=$energy $mode\"}',transformation:{scale:[0.12f,0.12f,0.12f]}}"
    rcon "give VisualQA gt6modern:standalone_tool_$id[gt6modern:tool_state=$state]"
    tool_index=$((tool_index + 1))
}
tool pickaxe copper spruce 0 0 0 default
tool pickaxe gold acacia 0 0 0 default
tool pickaxe copper spruce 1000 0 0 default
tool drill_lv steel spruce 200 0 1024 default
tool drill_lv steel spruce 200 1024 1024 default
tool pocket_knife steel spruce 0 0 0 default
tool pocket_knife steel spruce 0 0 0 pocket_saw
front='[0,0,0,32,0,0,0,0,256,0,0,0,0,0,0,0]'
back='[0,0,0,0,0,0,1024,0,256,0,0,0,0,0,0,0]'
coin="{version:1,material:\"gt6modern:copper\",unique:0b,front:$front,back:$back}"
gold_coin="{version:1,material:\"gt6modern:gold\",unique:0b,front:$front,back:$back}"
rcon "summon minecraft:item_display 454 104 420 {Tags:[\"h02_state_gallery\",\"h02_coin_mutable\"],billboard:\"center\",item_display:\"gui\",item:{id:\"gt6modern:machine/placeable/32700\",count:1,components:{\"gt6modern:coin_state\":$coin}},transformation:{scale:[2f,2f,2f]}}"
rcon "summon minecraft:item_display 458 104 420 {Tags:[\"h02_state_gallery\"],billboard:\"center\",item_display:\"gui\",item:{id:\"gt6modern:machine/placeable/32700\",count:1,components:{\"gt6modern:coin_state\":$gold_coin}},transformation:{scale:[2f,2f,2f]}}"
rcon "give VisualQA gt6modern:machine/placeable/32700[gt6modern:coin_state=$coin]"
rcon "give VisualQA gt6modern:machine/placeable/32700[gt6modern:coin_state=$gold_coin]"
rcon "setblock 442 100 424 gt6modern:machine/placeable/32700{gt6modern_coin:{version:1,coin:$coin,piles:[I;0,0,0,0,0,0,8,0,0,16,0,0,0,0,0,0]}}"
rcon 'tp VisualQA 447 104 434 180 0'
# Required evidence: actual display count 9, inventory's nine typed items,
# coin block's full gt6modern_coin payload, screenshots and client reload log.
rcon 'data get entity VisualQA Inventory'
rcon 'data get block 442 100 424 gt6modern_coin'
