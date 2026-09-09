#!/usr/bin/env bash
# Called only by the root-owned disposable H02 visual server harness.
set -Eeuo pipefail
script_directory="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
manifest="${1:?Pass the executed h02-gallery.txt manifest}"
[[ -f "$manifest" ]] || { echo 'Missing actual-family manifest' >&2; exit 1; }
rcon() {
    perl "$script_directory/rcon.pl" "${GT6_VISUAL_RCON_HOST:-127.0.0.1}" \
        "${GT6_VISUAL_RCON_PORT:-25596}" \
        "${GT6_VISUAL_RCON_PASSWORD:-gt6-visual-qa-local-only}" "$1"
}
# Separate from the existing machine gallery. Only these tagged display entities
# and this bounded disposable gallery volume are replaced on repeat execution.
rcon 'kill @e[tag=h02_family_gallery]'
rcon 'forceload add 400 400 474 416'
rcon 'fill 400 99 400 474 99 416 minecraft:smooth_stone'
rcon 'fill 400 100 400 474 109 408 minecraft:air'
rcon 'gamemode creative VisualQA'
rcon 'time set noon'
rcon 'weather clear'
item_index=0
block_index=0
while IFS='|' read -r kind family material form color; do
    kind="$(echo "$kind" | xargs)"
    family="$(echo "$family" | xargs)"
    material="$(echo "$material" | xargs)"
    form="$(echo "$form" | xargs)"
    [[ "$kind" == 'H02-GALLERY ITEM' || "$kind" == 'H02-GALLERY BLOCK' ]] || continue
    if [[ "$kind" == 'H02-GALLERY ITEM' ]]; then
        x=$((450 + (item_index % 10) * 2))
        y=$((101 + (item_index / 10) * 2))
        rcon "summon minecraft:item_display $x $y 400 {Tags:[\"h02_family_gallery\"],billboard:\"center\",item_display:\"gui\",item:{id:\"gt6modern:$form\",count:1,components:{\"gt6modern:material_id\":\"$material\"}}}"
        item_index=$((item_index + 1))
    else
        x=$((400 + (block_index % 10) * 2))
        y=$((100 + (block_index / 10) * 2))
        rcon "setblock $x $y 400 gt6modern:$form{schema:1,material:\"$material\"}"
        block_index=$((block_index + 1))
    fi
    rcon "summon minecraft:text_display $x $y 401 {Tags:[\"h02_family_gallery\"],billboard:\"center\",line_width:200,background:0,text:'{\"text\":\"$family / $material\",\"color\":\"white\"}',transformation:{scale:[0.2f,0.2f,0.2f]}}"
done < "$manifest"
[[ $item_index == 40 && $block_index == 39 ]] || { echo "Unexpected actual-family counts: $item_index / $block_index" >&2; exit 1; }

# These are the nine GT-owned fluids that already have real LiquidBlock
# carriers. They exercise the same FluidType presentation table as all 681
# identities without inventing blocks for catalog-only fluids.
fluid_blocks=(
    liquid_extra_heavy_oil liquid_heavy_oil liquid_medium_oil liquid_light_oil
    gas_natural_gas watergeothermal sea_water riverwater water_dirty
)
fluid_index=0
for fluid in "${fluid_blocks[@]}"; do
    x=$((402 + fluid_index * 4))
    rcon "fill $((x - 1)) 99 411 $((x + 1)) 99 413 minecraft:smooth_stone"
    rcon "fill $((x - 1)) 100 411 $((x + 1)) 100 413 minecraft:smooth_stone"
    rcon "setblock $x 100 412 gt6modern:$fluid"
    rcon "summon minecraft:text_display $x 102 412 {Tags:[\"h02_family_gallery\"],billboard:\"center\",line_width:160,background:0,text:'{\"text\":\"$fluid\",\"color\":\"white\"}',transformation:{scale:[0.16f,0.16f,0.16f]}}"
    fluid_index=$((fluid_index + 1))
done
[[ $fluid_index == 9 ]] || { echo "Unexpected fluid presentation count: $fluid_index" >&2; exit 1; }

# Dynamic bucket models must expose the same source sprite/tint contract as the
# FluidType instead of rendering every filled bucket as the vanilla empty icon.
bucket_ids=(
    molten_copper_bucket oxygen_bucket dragonbreath_bucket
    dye_watermixed_black_bucket distilled_water_bucket
)
bucket_index=0
for bucket in "${bucket_ids[@]}"; do
    x=$((450 + bucket_index * 3))
    rcon "summon minecraft:item_display $x 108 412 {Tags:[\"h02_family_gallery\"],billboard:\"center\",item_display:\"gui\",item:{id:\"gt6modern:$bucket\",count:1},transformation:{scale:[2f,2f,2f]}}"
    rcon "summon minecraft:text_display $x 106 412 {Tags:[\"h02_family_gallery\"],billboard:\"center\",line_width:160,background:0,text:'{\"text\":\"$bucket\",\"color\":\"white\"}',transformation:{scale:[0.14f,0.14f,0.14f]}}"
    bucket_index=$((bucket_index + 1))
done
rcon 'summon minecraft:item_display 465 108 412 {Tags:["h02_family_gallery"],billboard:"center",item_display:"gui",item:{id:"minecraft:bucket",count:1},transformation:{scale:[2f,2f,2f]}}'
rcon "summon minecraft:text_display 465 106 412 {Tags:[\"h02_family_gallery\"],billboard:\"center\",line_width:160,background:0,text:'{\"text\":\"empty bucket\",\"color\":\"white\"}',transformation:{scale:[0.14f,0.14f,0.14f]}}"
[[ $bucket_index == 5 ]] || { echo "Unexpected bucket presentation count: $bucket_index" >&2; exit 1; }
rcon 'tp VisualQA 459 103 414 180 0'
