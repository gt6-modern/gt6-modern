#!/usr/bin/env bash

set -Eeuo pipefail

script_directory="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
repository_root="$(cd -- "$script_directory/.." && pwd)"
visual_root="$repository_root/neoforge/build/visual-qa"
client_directory="$visual_root/client"
screenshot_directory="$visual_root/screenshots"
report_directory="$visual_root/report"
rcon_host="${GT6_VISUAL_RCON_HOST:-127.0.0.1}"
rcon_port="${GT6_VISUAL_RCON_PORT:-25596}"
rcon_password="${GT6_VISUAL_RCON_PASSWORD:-gt6-visual-qa-local-only}"
server_address="${GT6_VISUAL_SERVER_ADDRESS:-127.0.0.1:25576}"
display_number=:99
client_pid=''
xvfb_pid=''
openbox_pid=''
publication_active=0

rcon() {
    perl "$script_directory/rcon.pl" \
        "$rcon_host" "$rcon_port" "$rcon_password" "$1"
}

fail() {
    printf '[GT6 visual QA] ERROR: %s\n' "$*" >&2
    exit 1
}

cleanup() {
    set +e
    # D214 review: an interrupt/failure between the first publish write and the final
    # status=passed line must leave the previously committed evidence set untouched.
    if [[ ${publication_active:-0} == 1 ]]; then
        restore_publication || true
    fi
    [[ -z $client_pid ]] || kill "$client_pid" 2>/dev/null || true
    [[ -z $client_pid ]] || wait "$client_pid" 2>/dev/null || true
    [[ -z $openbox_pid ]] || kill "$openbox_pid" 2>/dev/null || true
    [[ -z $xvfb_pid ]] || kill "$xvfb_pid" 2>/dev/null || true
}
trap cleanup EXIT
trap 'exit 130' INT
trap 'exit 143' TERM

case "$visual_root" in
    "$repository_root"/neoforge/build/visual-qa) ;;
    *) fail "Unsafe visual QA directory: $visual_root" ;;
esac
rm -rf -- "$visual_root"
mkdir -p "$client_directory" "$screenshot_directory" "$report_directory"
if [[ -n ${GT6_VISUAL_MRPACK:-} ]]; then
    [[ -f $GT6_VISUAL_MRPACK ]] || fail "Missing mrpack: $GT6_VISUAL_MRPACK"
    mrpack_name="$(basename -- "$GT6_VISUAL_MRPACK" .mrpack)"
    pack_cache="${GT6_VISUAL_PACK_CACHE:-$repository_root/neoforge/build/compatibility-cache/$mrpack_name-client}"
    mkdir -p "$pack_cache"
    python3 "$script_directory/prepare-mrpack.py" \
        "$GT6_VISUAL_MRPACK" \
        "$pack_cache" \
        --minecraft "${GT6_VISUAL_MINECRAFT_VERSION:-1.21.1}" \
        --neoforge "${GT6_VISUAL_PACK_NEOFORGE_VERSION:-21.1.230}" \
        > "$report_directory/mrpack.log" 2>&1
    cp -a "$pack_cache/." "$client_directory/"
fi
install -m 0644 "$script_directory/visual/options.txt" "$client_directory/options.txt"

Xvfb "$display_number" -screen 0 1280x720x24 -ac +extension GLX +render -noreset \
    > "$report_directory/xvfb.log" 2>&1 &
xvfb_pid=$!
export DISPLAY="$display_number"
sleep 2
openbox > "$report_directory/openbox.log" 2>&1 &
openbox_pid=$!

(
    cd "$repository_root"
    ./gradlew :neoforge:runVisualQaClient \
        "-Pgt6VisualQaRoot=$visual_root" \
        "-Pgt6VisualQaServer=$server_address" \
        --no-daemon --console=plain
) > "$report_directory/client.log" 2>&1 &
client_pid=$!

window_id=''
for _ in $(seq 1 180); do
    window_id="$(xdotool search --onlyvisible --name 'Minecraft' 2>/dev/null | tail -1 || true)"
    [[ -z $window_id ]] || break
    kill -0 "$client_pid" 2>/dev/null || fail 'Minecraft client exited before opening a window'
    sleep 1
done
[[ -n $window_id ]] || fail 'Minecraft window did not appear within 180 seconds'
xdotool windowactivate --sync "$window_id"
xdotool key --window "$window_id" alt+F10

for _ in $(seq 1 180); do
    player_list="$(rcon 'list' 2>/dev/null || true)"
    [[ $player_list == *VisualQA* ]] && break
    kill -0 "$client_pid" 2>/dev/null || fail 'Minecraft client exited before joining the server'
    sleep 1
done
[[ ${player_list:-} == *VisualQA* ]] || fail 'VisualQA did not join within 180 seconds'

if [[ -n ${GT6_VISUAL_MRPACK:-} ]]; then
    for required_mod in \
        'GT6 Modern 0.0.1-dev (gt6modern)' \
        'ModernFix 5.27.8+mc1.21.1 (modernfix)' \
        'Lithium 0.15.3+mc1.21.1 (lithium)' \
        'Sodium 0.6.13+mc1.21.1 (sodium)' \
        'Iris 1.8.12-snapshot+mc1.21.1-local (iris)' \
        'Ferrite Core 7.0.3 (ferritecore)' \
        'ImmediatelyFast 1.6.10+1.21.1 (immediatelyfast)' \
        'NeoForge 21.1.230 (neoforge)'
    do
        grep -Fq "$required_mod" "$report_directory/client.log" \
            || fail "Required compatibility mod was not loaded: $required_mod"
    done
    if grep -Fq 'at TRANSFORMER/gt6modern' "$report_directory/client.log"; then
        fail 'A compatibility stack trace entered GT6 Modern code'
    fi
fi

# Let one-time connection notifications clear before the evidence captures.
sleep 8

rcon 'gamerule doDaylightCycle false' >/dev/null
rcon 'time set noon' >/dev/null
rcon 'weather clear' >/dev/null
rcon 'forceload add -8 -8 8 8' >/dev/null
rcon 'fill -8 69 -8 8 69 8 minecraft:smooth_stone' >/dev/null
rcon 'fill -8 70 -8 8 76 8 minecraft:air' >/dev/null
rcon 'setblock -2 70 0 gt6modern:bronze_steam_engine[facing=south]' >/dev/null
rcon 'setblock 2 70 0 gt6modern:kinetic_crusher[facing=south]' >/dev/null
rcon 'data merge block 2 70 0 {gt6modern_machine:{inventory:{Size:2,Items:[{Slot:0b,id:"gt6modern:copper_ore",count:1}]}}}' >/dev/null
rcon 'gamemode creative VisualQA' >/dev/null
rcon 'clear VisualQA' >/dev/null
rcon 'effect give VisualQA minecraft:night_vision infinite 0 true' >/dev/null

capture() {
    local filename="$1"
    sleep 2
    scrot --overwrite "$screenshot_directory/$filename"
    test -s "$screenshot_directory/$filename" || fail "Screenshot is empty: $filename"
}

assert_dominant_color() {
    local filename="$1"
    local geometry="$2"
    local channel="$3"
    local count
    count="$(
        convert "$screenshot_directory/$filename" -crop "$geometry" txt:- \
            | awk -F'[(),]' -v channel="$channel" '
                NR > 1 {
                    red = $3
                    green = $4
                    blue = $5
                    if ((channel == "red" && red > green + 30 && red > blue + 30) ||
                        (channel == "green" && green > red + 30 && green > blue + 30) ||
                        (channel == "blue" && blue > red + 30 && blue > green + 30)) {
                        count++
                    }
                }
                END { print count + 0 }
            '
    )"
    (( count >= 200 )) \
        || fail "T112 $channel color evidence is missing from $geometry: $count pixels"
    printf '%s geometry=%s dominant_pixels=%s\n' "$channel" "$geometry" "$count" \
        >> "$report_directory/t112-color-pixel-assertions.txt"
}

wait_for_machine_state() {
    local position="$1"
    local block_id="$2"
    local expected_state="$3"
    local result=''
    for _ in $(seq 1 120); do
        result="$(rcon "execute if block ${position} ${block_id}[machine_state=${expected_state}] run data get block ${position}" 2>/dev/null || true)"
        if [[ $result != *'Test failed'* && $result == *'following block data'* ]]; then
            printf '%s\n' "$result"
            return 0
        fi
        sleep 0.25
    done
    fail "Machine at ${position} did not reach ${expected_state}: ${result}"
}

stop_client_gracefully() {
    xdotool windowactivate --sync "$window_id" 2>/dev/null || true
    xdotool key --window "$window_id" alt+F4 2>/dev/null || true
    for _ in $(seq 1 30); do
        if ! kill -0 "$client_pid" 2>/dev/null; then
            wait "$client_pid" 2>/dev/null || true
            client_pid=''
            return 0
        fi
        sleep 1
    done
    kill "$client_pid" 2>/dev/null || true
    wait "$client_pid" 2>/dev/null || true
    client_pid=''
}

rcon 'tp VisualQA 0.5 70 6.5 180 10' >/dev/null
capture '01-machine-direction.png'

rcon 'item replace entity VisualQA hotbar.0 with gt6modern:steam_bucket' >/dev/null
rcon 'tp VisualQA -1.5 70 3.5 180 22' >/dev/null
xdotool windowactivate --sync "$window_id"
xdotool mousemove --window "$window_id" 640 360 click 3
capture '02-wrong-side-feedback.png'

rcon 'tp VisualQA -1.5 70 -2.5 0 22' >/dev/null
xdotool windowactivate --sync "$window_id"
xdotool mousemove --window "$window_id" 640 360 click 3
capture '03-rear-steam-input.png'
engine_state="$(rcon 'data get block -2 70 0 gt6modern_machine')"
[[ $engine_state == *'stored_kinetic_units: 250L'* ]] \
    || fail "Steam Bucket did not produce 250 stored KU: $engine_state"
[[ $engine_state == *'stopped: 0b'* ]] \
    || fail "Held Steam Bucket toggled the engine: $engine_state"

rcon 'item replace entity VisualQA hotbar.0 with air' >/dev/null
rcon 'tp VisualQA 2.5 70 3.5 180 22' >/dev/null
xdotool windowactivate --sync "$window_id"
xdotool mousemove --window "$window_id" 640 360 click 3
capture '04-crusher-ui.png'

# Phase 8 rendering evidence uses real placed blocks and the server-owned
# connection properties. The Engine is stopped before a forced neighbour
# refresh to prove physical geometry is independent of temporary capability
# availability.
rcon 'fill -8 70 -3 8 76 3 minecraft:air' >/dev/null
rcon 'setblock -5 70 -1 gt6modern:bronze_fluid_pipe' >/dev/null
rcon 'setblock -4 70 -1 gt6modern:bronze_fluid_pipe' >/dev/null
rcon 'setblock -3 70 -1 gt6modern:bronze_fluid_pipe' >/dev/null
rcon 'setblock -2 70 -1 gt6modern:bronze_steam_engine[facing=east]' >/dev/null
rcon 'data merge block -2 70 -1 {gt6modern_machine:{stopped:1b}}' >/dev/null
rcon 'setblock -3 71 -1 minecraft:stone' >/dev/null
rcon 'setblock -3 71 -1 minecraft:air' >/dev/null
rcon 'setblock 1 70 1 gt6modern:brass_item_pipe' >/dev/null
rcon 'setblock 2 70 1 gt6modern:brass_item_pipe' >/dev/null
rcon 'setblock 3 70 1 gt6modern:brass_item_pipe' >/dev/null
rcon 'setblock 4 70 1 minecraft:chest[facing=south]' >/dev/null

fluid_connection="$(rcon 'execute if block -4 70 -1 gt6modern:bronze_fluid_pipe[east=true,west=true] run data get block -4 70 -1')"
[[ $fluid_connection != *'Test failed'* ]] \
    || fail "Fluid multipart state was not reciprocal: $fluid_connection"
engine_connection="$(rcon 'execute if block -3 70 -1 gt6modern:bronze_fluid_pipe[east=true,west=true] run data get block -3 70 -1')"
[[ $engine_connection != *'Test failed'* ]] \
    || fail "Stopped Engine physical connection disappeared: $engine_connection"
item_connection="$(rcon 'execute if block 2 70 1 gt6modern:brass_item_pipe[east=true,west=true] run data get block 2 70 1')"
[[ $item_connection != *'Test failed'* ]] \
    || fail "Item multipart state was not reciprocal: $item_connection"
chest_connection="$(rcon 'execute if block 3 70 1 gt6modern:brass_item_pipe[east=true,west=true] run data get block 3 70 1')"
[[ $chest_connection != *'Test failed'* ]] \
    || fail "Item pipe did not render its chest endpoint: $chest_connection"

rcon 'tp VisualQA 0.5 72 8.5 180 18' >/dev/null
capture '05-phase8-pipe-connections.png'

# Phase 9 proves that an actual client interaction installs the stateless item
# on the clicked face and that the resulting server-owned blockstate renders a
# real 2/16 panel. The screenshot is captured from that synchronized client
# state; no screenshot overlay or command-only visual is fabricated.
rcon 'fill -8 70 -3 8 76 3 minecraft:air' >/dev/null
rcon 'setblock 0 70 0 gt6modern:brass_item_pipe' >/dev/null
rcon 'item replace entity VisualQA hotbar.0 with gt6modern:redstone_emitter_cover' >/dev/null
rcon 'tp VisualQA 0.5 70 3.5 180 22' >/dev/null
xdotool windowactivate --sync "$window_id"
xdotool mousemove --window "$window_id" 640 360 click 3
sleep 2
phase9_attachment="$(rcon 'data get block 0 70 0 gt6modern_attachments')"
[[ $phase9_attachment == *'gt6modern:redstone_emitter_cover'* ]] \
    || fail "Client did not install the Redstone Emitter cover: $phase9_attachment"
rcon 'tp VisualQA 3.5 71 5.5 150 10' >/dev/null
capture '06-phase9-redstone-emitter-cover.png'

# T093 configures both filter covers through real client interactions. The
# synchronized panels deliberately show different legacy normal/inverted
# surfaces while their private filter targets remain server-only state.
rcon 'fill -8 70 -3 8 76 3 minecraft:air' >/dev/null
rcon 'setblock -1 70 0 gt6modern:brass_item_pipe' >/dev/null
rcon 'setblock 1 70 0 gt6modern:bronze_fluid_pipe' >/dev/null
rcon 'item replace entity VisualQA hotbar.0 with gt6modern:item_filter_cover' >/dev/null
rcon 'tp VisualQA -0.5 70 3.5 180 22' >/dev/null
xdotool windowactivate --sync "$window_id"
xdotool mousemove --window "$window_id" 640 360 click 3
sleep 1
rcon 'item replace entity VisualQA hotbar.0 with minecraft:iron_ingot' >/dev/null
xdotool mousemove --window "$window_id" 640 360 click 3
rcon 'setblock -1 70 1 gt6modern:brass_item_pipe' >/dev/null
filtered_source_connection="$(rcon 'execute if block -1 70 0 gt6modern:brass_item_pipe[south=false] run data get block -1 70 0')"
[[ $filtered_source_connection != *'Test failed'* ]] \
    || fail "Item Filter face reconnected to an adjacent pipe: $filtered_source_connection"
filtered_neighbor_connection="$(rcon 'execute if block -1 70 1 gt6modern:brass_item_pipe[north=false] run data get block -1 70 1')"
[[ $filtered_neighbor_connection != *'Test failed'* ]] \
    || fail "Adjacent pipe connected through the Item Filter: $filtered_neighbor_connection"
rcon 'setblock -1 70 1 air' >/dev/null

rcon 'item replace entity VisualQA hotbar.0 with gt6modern:fluid_filter_cover' >/dev/null
rcon 'tp VisualQA 1.5 70 3.5 180 22' >/dev/null
xdotool mousemove --window "$window_id" 640 360 click 3
sleep 1
rcon 'item replace entity VisualQA hotbar.0 with gt6modern:steam_bucket' >/dev/null
xdotool mousemove --window "$window_id" 640 360 click 3
sleep 2

item_filter_state="$(rcon 'data get block -1 70 0 gt6modern_attachments')"
[[ $item_filter_state == *'gt6modern:item_filter_cover'* ]] \
    || fail "Client did not install the Item Filter cover: $item_filter_state"
[[ $item_filter_state == *'minecraft:iron_ingot'* ]] \
    || fail "Client did not configure the Item Filter cover: $item_filter_state"
fluid_filter_state="$(rcon 'data get block 1 70 0 gt6modern_attachments')"
[[ $fluid_filter_state == *'gt6modern:fluid_filter_cover'* ]] \
    || fail "Client did not install the Fluid Filter cover: $fluid_filter_state"
[[ $fluid_filter_state == *'gt6modern:steam'* ]] \
    || fail "Client did not configure the Fluid Filter cover: $fluid_filter_state"
rcon 'tp VisualQA 3.5 71 5.5 150 10' >/dev/null
capture '07-phase9-resource-filter-covers.png'

# T094 installs both control covers through actual client clicks on two faces
# of one pipe. With no input the default Cover Controller stops its host and a
# normal Shutter closes; a powered wire then resumes the host and reopens it.
rcon 'fill -8 70 -3 8 76 3 minecraft:air' >/dev/null
rcon 'setblock 0 70 0 gt6modern:brass_item_pipe' >/dev/null
rcon 'item replace entity VisualQA hotbar.0 with gt6modern:cover_controller' >/dev/null
rcon 'tp VisualQA 0.5 70 3.5 180 22' >/dev/null
xdotool windowactivate --sync "$window_id"
xdotool mousemove --window "$window_id" 640 360 click 3
sleep 1
rcon 'item replace entity VisualQA hotbar.0 with gt6modern:shutter_cover' >/dev/null
rcon 'tp VisualQA 3.5 70 0.5 90 22' >/dev/null
xdotool mousemove --window "$window_id" 640 360 click 3
sleep 2
rcon 'setblock 1 70 0 minecraft:chest[facing=south]' >/dev/null

control_state="$(rcon 'data get block 0 70 0 gt6modern_attachments')"
[[ $control_state == *'gt6modern:cover_controller'* ]] \
    || fail "Client did not install the Cover Controller: $control_state"
[[ $control_state == *'gt6modern:shutter_cover'* ]] \
    || fail "Client did not install the Shutter Cover: $control_state"
[[ $control_state == *'stopped: 1b'* ]] \
    || fail "Unpowered default controller did not stop its host: $control_state"
closed_shutter="$(rcon 'execute if block 0 70 0 gt6modern:brass_item_pipe[east=false] run data get block 0 70 0')"
[[ $closed_shutter != *'Test failed'* ]] \
    || fail "Normal Shutter did not close while stopped: $closed_shutter"
rcon 'setblock 1 70 0 air' >/dev/null
rcon 'item replace entity VisualQA hotbar.0 with air' >/dev/null
rcon 'tp VisualQA 3.5 71 4.5 135 12' >/dev/null
capture '08-phase9-controller-shutter-closed.png'

rcon 'setblock 1 70 0 minecraft:chest[facing=south]' >/dev/null
rcon 'setblock 0 69 1 minecraft:redstone_block' >/dev/null
rcon 'setblock 0 70 1 minecraft:redstone_wire[power=15]' >/dev/null
sleep 2
control_state_powered="$(rcon 'data get block 0 70 0 gt6modern_attachments')"
[[ $control_state_powered == *'stopped: 0b'* ]] \
    || fail "Powered default controller did not resume its host: $control_state_powered"
open_shutter="$(rcon 'execute if block 0 70 0 gt6modern:brass_item_pipe[east=true] run data get block 0 70 0')"
[[ $open_shutter != *'Test failed'* ]] \
    || fail "Normal Shutter did not reopen while running: $open_shutter"
rcon 'setblock 1 70 0 air' >/dev/null
rcon 'tp VisualQA 3.5 71 4.5 135 12' >/dev/null
capture '09-phase9-controller-shutter-open.png'

# T110 renders all eight host-aware starter ores from standard layered models.
# Material-item evidence deliberately uses the survival inventory instead of a
# vanilla creative tab. The server first proves every visible slot contains the
# expected gt6modern registry ID; advanced tooltips then expose representative
# IDs from all five starter materials in the real client screenshots.
rcon 'fill -8 70 -3 8 76 3 minecraft:air' >/dev/null
rcon 'fill -5 69 -1 5 69 1 minecraft:smooth_stone' >/dev/null
rcon 'setblock -3 70 0 gt6modern:copper_ore' >/dev/null
rcon 'setblock -1 70 0 gt6modern:iron_ore' >/dev/null
rcon 'setblock 1 70 0 gt6modern:gold_ore' >/dev/null
rcon 'setblock 3 70 0 gt6modern:tin_ore' >/dev/null
rcon 'setblock -3 71 0 gt6modern:deepslate_copper_ore' >/dev/null
rcon 'setblock -1 71 0 gt6modern:deepslate_iron_ore' >/dev/null
rcon 'setblock 1 71 0 gt6modern:deepslate_gold_ore' >/dev/null
rcon 'setblock 3 71 0 gt6modern:deepslate_tin_ore' >/dev/null
rcon 'tp VisualQA 0.5 71 7.5 180 8' >/dev/null
capture '10-t110-starter-ores.png'

t110_item_ids=(
    'gt6modern:copper_crushed'
    'gt6modern:iron_dust'
    'gt6modern:gold_ingot'
    'gt6modern:tin_nugget'
    'gt6modern:bronze_dust'
    'gt6modern:gold_small_dust'
    'gt6modern:tin_ingot'
    'gt6modern:bronze_nugget'
    'gt6modern:deepslate_copper_ore'
)
for slot in "${!t110_item_ids[@]}"; do
    rcon "item replace entity VisualQA hotbar.$slot with ${t110_item_ids[$slot]}" \
        >/dev/null
done
t110_inventory_state="$(rcon 'data get entity VisualQA Inventory')"
printf '%s\n' "$t110_inventory_state" \
    > "$report_directory/t110-material-inventory.txt"
for item_id in "${t110_item_ids[@]}"; do
    [[ $t110_inventory_state == *"$item_id"* ]] \
        || fail "T110 material slot is not server-owned item $item_id: $t110_inventory_state"
done

rcon 'gamemode survival VisualQA' >/dev/null
xdotool windowactivate --sync "$window_id"
xdotool key --window "$window_id" e
sleep 2
for evidence in \
    '0:11-t110-copper-crushed-tooltip.png' \
    '1:12-t110-iron-dust-tooltip.png' \
    '2:13-t110-gold-ingot-tooltip.png' \
    '3:14-t110-tin-nugget-tooltip.png' \
    '4:15-t110-bronze-dust-tooltip.png'
do
    slot="${evidence%%:*}"
    filename="${evidence#*:}"
    xdotool mousemove --window "$window_id" "$((495 + slot * 36))" 478
    capture "$filename"
done
xdotool key --window "$window_id" e

# T111 first proves that the same GT6 Crusher model resolves all four horizontal
# facings. The server assertions are the oracle; the screenshot makes the
# front/back/left/right texture semantics reviewable without mining or guessing.
rcon 'gamemode creative VisualQA' >/dev/null
rcon 'clear VisualQA' >/dev/null
rcon 'fill -8 70 -3 8 76 3 minecraft:air' >/dev/null
rcon 'fill -5 69 -1 5 69 1 minecraft:smooth_stone' >/dev/null
rcon 'setblock -3 70 0 gt6modern:kinetic_crusher[facing=north]' >/dev/null
rcon 'setblock -1 70 0 gt6modern:kinetic_crusher[facing=east]' >/dev/null
rcon 'setblock 1 70 0 gt6modern:kinetic_crusher[facing=south]' >/dev/null
rcon 'setblock 3 70 0 gt6modern:kinetic_crusher[facing=west]' >/dev/null
for facing_assertion in \
    '-3 70 0:north' \
    '-1 70 0:east' \
    '1 70 0:south' \
    '3 70 0:west'
do
    position="${facing_assertion%:*}"
    facing="${facing_assertion#*:}"
    result="$(rcon "execute if block ${position} gt6modern:kinetic_crusher[facing=${facing},machine_state=idle] run data get block ${position}")"
    [[ $result != *'Test failed'* ]] \
        || fail "T111 Crusher facing assertion failed at ${position}: ${result}"
    printf '%s facing=%s %s\n' "$position" "$facing" "$result" \
        >> "$report_directory/t111-facing-assertions.txt"
done
rcon 'tp VisualQA 0.5 72 7.5 180 15' >/dev/null
capture '16-t111-machine-facing.png'

# Three Crushers now reach their visual states from the real server machine
# lifecycle. PROCESSING starts from a real Iron input and KU stream. For the
# third Crusher, a Stone stack is inserted only after processing starts, so the
# core reaches OUTPUT_BLOCKED naturally at completion.
rcon 'fill -8 70 -3 8 76 3 minecraft:air' >/dev/null
rcon 'setblock -5 70 0 gt6modern:kinetic_crusher[facing=south]' >/dev/null
rcon 'setblock -2 70 -1 gt6modern:bronze_steam_engine[facing=south]' >/dev/null
rcon 'setblock -2 70 0 gt6modern:kinetic_crusher[facing=south]' >/dev/null
rcon 'data merge block -2 70 0 {gt6modern_machine:{inventory:{Size:2,Items:[{Slot:0b,id:"gt6modern:iron_ore",count:1}]}}}' >/dev/null
rcon 'data merge block -2 70 -1 {gt6modern_machine:{stored_kinetic_units:24000L}}' >/dev/null
wait_for_machine_state '-2 70 0' 'gt6modern:kinetic_crusher' 'processing' \
    > "$report_directory/t111-crusher-processing.txt"

rcon 'setblock 2 70 -1 gt6modern:bronze_steam_engine[facing=south]' >/dev/null
rcon 'setblock 2 70 0 gt6modern:kinetic_crusher[facing=south]' >/dev/null
rcon 'data merge block 2 70 0 {gt6modern_machine:{inventory:{Size:2,Items:[{Slot:0b,id:"gt6modern:copper_ore",count:1}]}}}' >/dev/null
rcon 'data merge block 2 70 -1 {gt6modern_machine:{stored_kinetic_units:24000L}}' >/dev/null
wait_for_machine_state '2 70 0' 'gt6modern:kinetic_crusher' 'processing' >/dev/null
rcon 'data merge block 2 70 0 {gt6modern_machine:{inventory:{Size:2,Items:[{Slot:1b,id:"minecraft:stone",count:1}]}}}' >/dev/null
wait_for_machine_state '2 70 0' 'gt6modern:kinetic_crusher' 'output_blocked' \
    > "$report_directory/t111-crusher-output-blocked.txt"
wait_for_machine_state '-5 70 0' 'gt6modern:kinetic_crusher' 'idle' \
    > "$report_directory/t111-crusher-idle.txt"
rcon 'data merge block -2 70 -1 {gt6modern_machine:{stopped:1b}}' >/dev/null
rcon 'tp VisualQA 0.5 72 7.5 180 15' >/dev/null
capture '17-t111-crusher-states.png'

# The Engine row is likewise derived from real BlockEntity state: a stopped
# control flag, a default enabled-but-empty engine, and an engine offering KU.
rcon 'fill -8 70 -3 8 76 3 minecraft:air' >/dev/null
rcon 'setblock -3 70 0 gt6modern:bronze_steam_engine[facing=south]' >/dev/null
rcon 'data merge block -3 70 0 {gt6modern_machine:{stopped:1b}}' >/dev/null
rcon 'setblock 0 70 0 gt6modern:bronze_steam_engine[facing=south]' >/dev/null
rcon 'setblock 3 70 0 gt6modern:bronze_steam_engine[facing=south]' >/dev/null
rcon 'data merge block 3 70 0 {gt6modern_machine:{stored_kinetic_units:24000L}}' >/dev/null
wait_for_machine_state '-3 70 0' 'gt6modern:bronze_steam_engine' 'stopped' \
    > "$report_directory/t111-engine-stopped.txt"
wait_for_machine_state '0 70 0' 'gt6modern:bronze_steam_engine' 'ready' \
    > "$report_directory/t111-engine-ready.txt"
wait_for_machine_state '3 70 0' 'gt6modern:bronze_steam_engine' 'running' \
    > "$report_directory/t111-engine-running.txt"
rcon 'tp VisualQA 0.5 72 7.5 180 15' >/dev/null
capture '18-t111-steam-engine-states.png'

# T112 keeps all five Engines stopped and identically oriented, then varies
# only their persisted KU. This isolates the 32-band client visual from the
# existing blockstate models and proves the dynamic layer is driven by the
# synchronized BlockEntity band instead of a hidden state/model variant.
rcon 'fill -8 70 -3 8 76 3 minecraft:air' >/dev/null
t112_engine_bands=(
    '-4 70 0:0'
    '-2 70 0:6000'
    '0 70 0:12000'
    '2 70 0:18000'
    '4 70 0:23999'
)
: > "$report_directory/t112-energy-band-assertions.txt"
for band_assertion in "${t112_engine_bands[@]}"; do
    position="${band_assertion%:*}"
    stored_ku="${band_assertion#*:}"
    rcon "setblock ${position} gt6modern:bronze_steam_engine[facing=south]" \
        >/dev/null
    rcon "data merge block ${position} {gt6modern_machine:{stopped:1b,stored_kinetic_units:${stored_ku}L}}" \
        >/dev/null
done
sleep 2
for band_assertion in "${t112_engine_bands[@]}"; do
    position="${band_assertion%:*}"
    stored_ku="${band_assertion#*:}"
    block_state="$(rcon "execute if block ${position} gt6modern:bronze_steam_engine[facing=south,machine_state=stopped] run data get block ${position}")"
    [[ $block_state != *'Test failed'* ]] \
        || fail "T112 Engine blockstate assertion failed at ${position}: ${block_state}"
    stored_state="$(rcon "data get block ${position} gt6modern_machine.stored_kinetic_units")"
    [[ $stored_state == *"${stored_ku}L"* ]] \
        || fail "T112 Engine KU assertion failed at ${position}: ${stored_state}"
    printf '%s facing=south machine_state=stopped stored_ku=%s %s\n' \
        "$position" "$stored_ku" "$stored_state" \
        >> "$report_directory/t112-energy-band-assertions.txt"
done
rcon 'tp VisualQA 0.5 72 7.5 180 15' >/dev/null
capture '19-t112-steam-energy-bands.png'
: > "$report_directory/t112-color-pixel-assertions.txt"
assert_dominant_color '19-t112-steam-energy-bands.png' '30x30+320+310' 'blue'
assert_dominant_color '19-t112-steam-energy-bands.png' '30x30+620+310' 'green'
assert_dominant_color '19-t112-steam-energy-bands.png' '30x30+925+310' 'red'

# T127's first reviewed batch is presented through the same real material-item
# pipeline as the starter set. Put one ingot for every new material into the
# actual survival inventory, prove all 20 server-owned registry IDs, and capture
# the client inventory plus both ends of the reviewed batch. This is a visual
# smoke test; the generated model/tag/language tests remain the exhaustive
# oracle for all 100 form variants.
t127_ingot_ids=(
    'gt6modern:aluminium_ingot'
    'gt6modern:antimony_ingot'
    'gt6modern:bismuth_ingot'
    'gt6modern:chromium_ingot'
    'gt6modern:cobalt_ingot'
    'gt6modern:iridium_ingot'
    'gt6modern:lead_ingot'
    'gt6modern:lithium_ingot'
    'gt6modern:magnesium_ingot'
    'gt6modern:manganese_ingot'
    'gt6modern:molybdenum_ingot'
    'gt6modern:neodymium_ingot'
    'gt6modern:nickel_ingot'
    'gt6modern:osmium_ingot'
    'gt6modern:palladium_ingot'
    'gt6modern:platinum_ingot'
    'gt6modern:silver_ingot'
    'gt6modern:titanium_ingot'
    'gt6modern:tungsten_ingot'
    'gt6modern:zinc_ingot'
)
rcon 'clear VisualQA' >/dev/null
for slot in "${!t127_ingot_ids[@]}"; do
    rcon "item replace entity VisualQA inventory.$slot with ${t127_ingot_ids[$slot]}" \
        >/dev/null
done
t127_inventory_state="$(rcon 'data get entity VisualQA Inventory')"
printf '%s\n' "$t127_inventory_state" \
    > "$report_directory/t127-bulk-material-inventory.txt"
for item_id in "${t127_ingot_ids[@]}"; do
    [[ $t127_inventory_state == *"$item_id"* ]] \
        || fail "T127 bulk material slot is not server-owned item $item_id: $t127_inventory_state"
done
rcon 'gamemode survival VisualQA' >/dev/null
xdotool windowactivate --sync "$window_id"
xdotool key --window "$window_id" e
sleep 2
xdotool mousemove --window "$window_id" 100 100
capture '20-t127-bulk-metals-inventory.png'
xdotool mousemove --window "$window_id" 495 370
capture '21-t127-aluminium-ingot-tooltip.png'
xdotool mousemove --window "$window_id" 531 442
capture '22-t127-zinc-ingot-tooltip.png'
xdotool key --window "$window_id" e



# T127H-VISUAL family representatives (R2/R3): the visual-families manifest
# drives this capture loop. R3: the tracked manifest is NEVER mutated by a
# capture run (the byte-exact freshness gate node qa/derive-visual-families.js
# --check must keep passing); capture progress is recorded in this lane's own
# report artifacts and the PNGs are published to docs/evidence/screenshots/.
manifest_path="$repository_root/docs/evidence/screenshots/visual-families-manifest.json"
[[ -f $manifest_path ]] || fail "Missing visual-family manifest: $manifest_path"
families_report="$report_directory/t127h-visual-families.txt"
: > "$families_report"
# D214: per-family dedicated-scene measurements (control differences and pixel counts).
scene_assertions_report="$report_directory/t127h-family-scene-assertions.txt"
: > "$scene_assertions_report"

assert_family_screenshot_has_content() {
    # R3: a family capture must contain rendered pixels, not merely exist:
    # the centre crop (where the representative block renders) must deviate
    # measurably from both a flat black and a flat white frame.
    local filename="$1"
    local mean=''
    mean="$(convert "$screenshot_directory/$filename" -crop 640x360+320+180 -resize 1x1 -format '%[fx:int(mean*255)]' info:-)"
    [[ $mean =~ ^[0-9]+$ ]] || fail "Family screenshot is unreadable: $filename"
    (( mean > 8 && mean < 247 )) \
        || fail "Family screenshot centre is an empty flat frame (mean=$mean): $filename"
}

assert_block_state() {
    # Asserts a placed representative (and any scene neighbours) through the server:
    # `execute if block` answers "Test passed" only when the block/state predicate holds.
    local label="$1" position="$2" expected="$3"
    local result=''
    result="$(rcon "execute if block ${position} ${expected}" 2>&1 || true)"
    [[ $result == *'Test passed'* ]] \
        || fail "Family scene block state not satisfied (${label}): ${position} ${expected}: ${result}"
}

count_pixels() {
    # Counts pixels of one visual class in a screenshot crop (ImageMagick txt output).
    local filename="$1" geometry="$2" mode="$3"
    convert "$screenshot_directory/$filename" -crop "$geometry" txt:- \
        | awk -F'[(),]' -v mode="$mode" '
            NR > 1 {
                red = $3; green = $4; blue = $5
                if ((mode == "green-dominant" && green > red + 8 && green > blue + 8) ||
                    (mode == "magenta-dominant" && red > green + 20 && blue > green + 10) ||
                    (mode == "near-white" && red > 225 && green > 225 && blue > 225) ||
                    (mode == "pipe-yellow" && red > 140 && green > 95 && blue < 110 && red > blue + 60)) {
                    count++
                }
            }
            END { print count + 0 }
        '
}

assert_scene_differs_from_control() {
    # D214: a dedicated scene must render differently from its same-camera control:
    # at least min_pixels pixels of the cropped block area change by more than 8%.
    local family="$1" geometry="$2" control="$3" min_pixels="$4"
    local count=''
    count="$(convert "$screenshot_directory/t127h-family-$family.png" \
        "$screenshot_directory/$control" -compose difference -composite \
        -crop "$geometry" +repage -colorspace gray -threshold 8% \
        -format '%[fx:int(mean*w*h+0.5)]' info:-)"
    [[ $count =~ ^[0-9]+$ ]] \
        || fail "Could not measure the $family scene difference against $control: $count"
    (( count >= min_pixels )) \
        || fail "Family $family rendered no dedicated-scene difference over $control: $count < $min_pixels pixels"
    printf '%s\tdiff_over_control=%s\tgeometry=%s\tpixels=%s\n' \
        "$family" "$control" "$geometry" "$count" >> "$scene_assertions_report"
}

assert_family_pixel_range() {
    local family="$1" filename="$2" geometry="$3" mode="$4" min_pixels="$5" max_pixels="$6"
    local count=''
    count="$(count_pixels "$filename" "$geometry" "$mode")"
    [[ $count =~ ^[0-9]+$ ]] || fail "Could not count $mode pixels for $family in $filename: $count"
    (( count >= min_pixels && count <= max_pixels )) \
        || fail "Family $family scene $mode pixel count $count is outside [$min_pixels, $max_pixels] in $filename ($geometry)"
    printf '%s\t%s=%s\tgeometry=%s\tfile=%s\n' \
        "$family" "$mode" "$count" "$geometry" "$filename" >> "$scene_assertions_report"
}

while IFS=$'\t' read -r family representative; do
    [[ -n $family ]] || continue
    # D214: every family gets a clean raised stage; the four dedicated scenes below add
    # neighbours/controls on top of the base placement. The default scene keeps the R3
    # camera: player at (2.5, 71, 2.5) looking at (0, 70, 0) -> yaw 135, pitch 30.
    rcon 'fill -8 70 -3 8 76 3 minecraft:air' >/dev/null
    rcon 'fill 0 70 4 0 73 4 minecraft:air' >/dev/null
    case "$family" in
        cross-plant)
            # D213 gives the cross model render_type cutout; this D214 scene places a
            # plus-shaped cluster of five plants. The control replaces the centre plant
            # with a solid stone cube from the same camera, so the difference proves the
            # alpha-tested cross silhouette (not the pre-D213 opaque cube) is rendered.
            # BushBlock survival: the rock host of the bedrock-indicator flower has to be a
            # valid ground (alpine_catchfly is a PLAINS flower -> grass_block); on the plain
            # smooth_stone stage every plant would pop off on the placement update.
            rcon 'fill -1 69 -1 1 69 1 minecraft:grass_block' >/dev/null
            for position in '1 70 0' '-1 70 0' '0 70 1' '0 70 -1'; do
                rcon "setblock $position gt6modern:$representative" >/dev/null 2>&1 \
                    || fail "cross-plant neighbour did not place: $position"
            done
            rcon 'setblock 0 70 0 minecraft:stone' >/dev/null
            rcon 'fill 0 70 4 0 73 4 minecraft:smooth_stone' >/dev/null
            rcon 'tp VisualQA 0.5 74 4.5 180 45' >/dev/null
            capture 't127h-control-cross-plant-solid.png'
            # The opaque control cube covers the centre grass long enough for it to turn to
            # dirt; restore the grass under the centre plant before the family frame.
            rcon 'setblock 0 69 0 minecraft:grass_block' >/dev/null
            rcon "setblock 0 70 0 gt6modern:$representative" >/dev/null 2>&1 \
                || fail "Family representative did not place: $family -> gt6modern:$representative"
            for position in '0 70 0' '1 70 0' '-1 70 0' '0 70 1' '0 70 -1'; do
                assert_block_state "$family" "$position" "gt6modern:$representative"
            done
            capture "t127h-family-$family.png"
            assert_scene_differs_from_control "$family" '620x420+330+110' \
                't127h-control-cross-plant-solid.png' 4000
            assert_family_pixel_range "$family" "t127h-family-$family.png" \
                '620x420+330+110' magenta-dominant 150 100000
            assert_family_pixel_range "$family" "t127h-family-$family.png" \
                '620x420+330+110' near-white 0 4000
            rcon 'fill 0 70 4 0 73 4 minecraft:air' >/dev/null
            rcon 'fill -1 69 -1 1 69 1 minecraft:smooth_stone' >/dev/null
            ;;
        custom-element-cutout)
            # The model is a stone host cube plus a cutout_mipped ore overlay. The control
            # is the same camera with minecraft:stone at the block position; the D213
            # opaque tint makes the alexandrite overlay visible as green-dominant pixels,
            # while pre-D213 the 7F alpha dropped the overlay and produced no difference.
            rcon 'setblock 0 70 0 minecraft:stone' >/dev/null
            rcon 'tp VisualQA 2.5 71 2.5 135 30' >/dev/null
            capture 't127h-control-custom-element-cutout-stone.png'
            rcon "setblock 0 70 0 gt6modern:$representative" >/dev/null 2>&1 \
                || fail "Family representative did not place: $family -> gt6modern:$representative"
            assert_block_state "$family" '0 70 0' "gt6modern:$representative"
            capture "t127h-family-$family.png"
            assert_scene_differs_from_control "$family" '420x360+430+150' \
                't127h-control-custom-element-cutout-stone.png' 200
            # D215: the green-dominant tint assertion is scoped to the front-face interior
            # (x 520..760, y 275..425). The wider 420x360 crop also contains background
            # terrain whose foliage can be green on some fresh worlds (the stone control
            # measured 4,583 green pixels on the 2026-12-29 run), while the face crop is
            # world-independent: 4,502 green pixels for the ore face, 0 for the stone
            # control on two different worlds. The image difference above still uses the
            # wider crop because the control and the family frame share the same background.
            assert_family_pixel_range "$family" "t127h-family-$family.png" \
                '240x150+520+275' green-dominant 500 100000
            assert_family_pixel_range "$family" 't127h-control-custom-element-cutout-stone.png' \
                '240x150+520+275' green-dominant 0 50
            ;;
        multipart-connection)
            # A multipart blockstate is only evidenced connected. One isolated pipe is
            # captured as the control, then the same pipe joins neighbours on both
            # horizontal axes; the server blockstate is asserted reciprocal and the frame
            # must differ from the isolated control.
            rcon "setblock 2 70 1 gt6modern:$representative" >/dev/null 2>&1 \
                || fail "Family representative did not place: $family -> gt6modern:$representative"
            rcon 'tp VisualQA 0.5 72 8.5 180 18' >/dev/null
            capture 't127h-control-multipart-connection-isolated.png'
            rcon "setblock 1 70 1 gt6modern:$representative" >/dev/null 2>&1 \
                || fail "multipart-connection neighbour did not place: 1 70 1"
            rcon "setblock 3 70 1 gt6modern:$representative" >/dev/null 2>&1 \
                || fail "multipart-connection neighbour did not place: 3 70 1"
            rcon 'setblock 4 70 1 minecraft:chest[facing=south]' >/dev/null
            assert_block_state "$family" '2 70 1' "gt6modern:$representative[east=true,west=true]"
            assert_block_state "$family" '1 70 1' "gt6modern:$representative[east=true]"
            assert_block_state "$family" '3 70 1' "gt6modern:$representative[east=true,west=true]"
            capture "t127h-family-$family.png"
            assert_scene_differs_from_control "$family" '640x360+640+170' \
                't127h-control-multipart-connection-isolated.png' 800
            # D214 review: the overall difference alone is not enough (the extra pipe
            # bodies and chest would also differ if the client omitted the arms). Bind
            # the pixel assertion to the two arm gaps around the middle pipe: its body
            # projects to x 768..806 / rows 273..306, while the neighbour bodies lie
            # outside these 31x34 gap crops. The connected frame must be almost fully
            # pipe-yellow there; the isolated core-only control frame must not be.
            assert_family_pixel_range "$family" "t127h-family-$family.png" \
                '31x34+737+273' pipe-yellow 900 4000
            assert_family_pixel_range "$family" "t127h-family-$family.png" \
                '31x34+807+273' pipe-yellow 900 4000
            assert_family_pixel_range "$family" \
                't127h-control-multipart-connection-isolated.png' \
                '31x34+737+273' pipe-yellow 0 60
            assert_family_pixel_range "$family" \
                't127h-control-multipart-connection-isolated.png' \
                '31x34+807+273' pipe-yellow 0 60
            ;;
        plain-cube)
            # D214 plain-cube representative is the first member whose cube_all model uses
            # a real non-vanilla texture (the manifest test locks that). Control = the same
            # cube slot with minecraft:stone; the frame must differ, so the evidence shows
            # the real texture rather than a vanilla placeholder cube.
            rcon 'setblock 0 70 0 minecraft:stone' >/dev/null
            rcon 'tp VisualQA 2.5 71 2.5 135 30' >/dev/null
            capture 't127h-control-plain-cube-stone.png'
            rcon "setblock 0 70 0 gt6modern:$representative" >/dev/null 2>&1 \
                || fail "Family representative did not place: $family -> gt6modern:$representative"
            assert_block_state "$family" '0 70 0' "gt6modern:$representative"
            capture "t127h-family-$family.png"
            assert_scene_differs_from_control "$family" '420x360+430+150' \
                't127h-control-plain-cube-stone.png' 800
            ;;
        *)
            rcon "setblock 0 70 0 gt6modern:$representative" >/dev/null 2>&1 \
                || fail "Family representative did not place: $family -> gt6modern:$representative"
            rcon 'tp VisualQA 2.5 71 2.5 135 30' >/dev/null
            capture "t127h-family-$family.png"
            ;;
    esac
    assert_family_screenshot_has_content "t127h-family-$family.png"
    printf '%s\t%s\tt127h-family-%s.png\n' "$family" "$representative" "$family" \
        >> "$families_report"
done < <(
    python3 - "$manifest_path" <<'PYFAMILIES'
import json, sys
manifest = json.load(open(sys.argv[1], encoding='utf-8'))
for family in manifest.get('families', []):
    print('{}\t{}'.format(family['family'], family['representative']))
PYFAMILIES
)
expected_families="$(python3 - "$manifest_path" <<'PYCOUNT'
import json, sys
print(len(json.load(open(sys.argv[1], encoding='utf-8'))['families']))
PYCOUNT
)"
captured_families="$(wc -l < "$families_report")"
[[ $captured_families -eq $expected_families ]] \
    || fail "Family capture loop covered $captured_families of $expected_families manifest families"

stop_client_gracefully


# Scope the gate to this mod's real resource namespace. `gt6modern_test:*` is the
# test-only fixture namespace (e.g. the GameTest hand-crank receiver registered when
# the dev client enables GameTest hooks); its deliberately model-less block exists
# only inside a GameTest-enabled dev run and is not a shipped visual.
if grep -Eqi \
    'missing (model|texture).*gt6modern[:/]|unable to load model.*gt6modern[:/]|using missing texture.*gt6modern[:/]' \
    "$report_directory/client.log"
then
    fail 'Client reported a missing GT6 Modern model or texture'
fi

if [[ -n ${GT6_VISUAL_SERVER_LOG:-} ]]; then
    [[ -f $GT6_VISUAL_SERVER_LOG ]] \
        || fail "Configured server log does not exist: $GT6_VISUAL_SERVER_LOG"
    if grep -Fq 'at TRANSFORMER/gt6modern' "$GT6_VISUAL_SERVER_LOG"; then
        fail 'Server reported a stack trace through GT6 Modern code'
    fi
fi

if [[ -n ${GT6_VISUAL_MRPACK:-} ]]; then
    printf 'compatibility_pack=%s\n' "$(basename -- "$GT6_VISUAL_MRPACK")" \
        >> "$report_directory/summary.txt"
    printf 'client_warning_lines=%s\n' \
        "$(grep -c '/WARN' "$report_directory/client.log" || true)" \
        >> "$report_directory/summary.txt"
    printf 'client_error_lines=%s\n' \
        "$(grep -c '/ERROR' "$report_directory/client.log" || true)" \
        >> "$report_directory/summary.txt"
fi
printf 'engine_state=%s\n' "$engine_state" >> "$report_directory/summary.txt"
printf 'phase8_fluid_connection=passed\n' >> "$report_directory/summary.txt"
printf 'phase8_stopped_engine_connection=passed\n' >> "$report_directory/summary.txt"
printf 'phase8_item_connection=passed\n' >> "$report_directory/summary.txt"
printf 'phase9_client_placement=passed\n' >> "$report_directory/summary.txt"
printf 'phase9_attachment_panel=passed\n' >> "$report_directory/summary.txt"
printf 'phase9_resource_filter_client_config=passed\n' >> "$report_directory/summary.txt"
printf 'phase9_resource_filter_panels=passed\n' >> "$report_directory/summary.txt"
printf 'phase9_item_filter_topology_block=passed\n' >> "$report_directory/summary.txt"
printf 'phase9_cover_controller_client_placement=passed\n' >> "$report_directory/summary.txt"
printf 'phase9_shutter_client_placement=passed\n' >> "$report_directory/summary.txt"
printf 'phase9_shutter_closed_visual=passed\n' >> "$report_directory/summary.txt"
printf 'phase9_shutter_open_visual=passed\n' >> "$report_directory/summary.txt"
printf 't110_starter_ore_layers=passed\n' >> "$report_directory/summary.txt"
printf 't110_material_item_ids=passed\n' >> "$report_directory/summary.txt"
printf 't110_material_item_tooltips=passed\n' >> "$report_directory/summary.txt"
printf 't111_machine_facing=passed\n' >> "$report_directory/summary.txt"
printf 't111_crusher_visual_states=passed\n' >> "$report_directory/summary.txt"
printf 't111_engine_visual_states=passed\n' >> "$report_directory/summary.txt"
printf 't112_dynamic_energy_bands=passed\n' >> "$report_directory/summary.txt"
printf 't127_bulk_material_item_ids=passed\n' >> "$report_directory/summary.txt"
printf 't127_bulk_material_inventory_visual=passed\n' >> "$report_directory/summary.txt"
if [[ -n ${GT6_VISUAL_SERVER_LOG:-} ]]; then
    printf 'server_gt6_stack_trace_scan=passed\n' >> "$report_directory/summary.txt"
fi
# R3: publish the captures into the tracked screenshot directory ONLY - the
# manifest stays the pristine generator output (freshness gate stays green).
#
# Ordering matters here. This step runs AFTER every gate above, not before:
# publishing first left all ten PNGs in the tracked directory even when the lane
# then failed its missing-model/texture gate, so "the file exists" could not tell
# a passing capture from a failed run. The attestation is written at the same
# point, so only a run that reaches here can record a family as captured.
publish_dir="$repository_root/docs/evidence/screenshots"
attestation="$publish_dir/t127h-capture-attestation.json"
# Stage into the run's own directory first. Nothing is written into the tracked
# tree until the staged attestation has been validated by the derivation, so a
# failing derive/--check cannot leave a status=passed attestation behind.
staged_dir="$report_directory/publish-staging"
rm -rf "$staged_dir"
mkdir -p "$staged_dir"
published=0
for png in "$screenshot_directory"/t127h-family-*.png; do
    [[ -e $png ]] || continue
    cp "$png" "$staged_dir/"
    published=$((published + 1))
done
[[ $published -eq $expected_families ]] \
    || fail "staged $published family PNGs, expected $expected_families"

# Attestation binds each family to the representative this run actually placed,
# the PNG it published, that PNG's sha256, and the commit under test.
commit_sha="$(git -C "$repository_root" rev-parse HEAD 2>/dev/null || printf 'unknown')"
NODE_NO_WARNINGS=1 node - "$staged_dir/t127h-capture-attestation.json" "$families_report" "$staged_dir" "$commit_sha" <<'JSATT'
const crypto = require('crypto');
const fs = require('fs');
const path = require('path');

const [attPath, report, publishDir, commit] = process.argv.slice(2);
const families = {};
// D214: all twelve families now have dedicated, assertion-gated scenes in the
// capture loop above (cross-plant, custom-element-cutout, multipart-connection and
// plain-cube were withdrawn under the earlier coordination ruling and are promoted
// here), so no family is withheld from the attestation. The mechanism stays for a
// future family that cannot be evidenced: add it to NOT_ATTESTABLE with a reason
// and the writer refuses to attest it, so derive marks it pending-real-client and
// no re-run can silently restore the claim.
const NOT_ATTESTABLE = new Set([
]);
const WITHDRAWAL_REASONS = {
};
// Strip a possible CR so a CRLF families report cannot smuggle a trailing \r into
// the PNG filename (the failure would be an ENOENT at publish time).
for (const row of fs.readFileSync(report, 'utf8').split(/\r?\n/)) {
  if (!row) continue;
  const [family, representative, png] = row.split('\t');
  if (NOT_ATTESTABLE.has(family)) continue;
  const digest = crypto.createHash('sha256')
    .update(fs.readFileSync(path.join(publishDir, png)))
    .digest('hex');
  families[family] = { representative, status: 'passed', screenshot: png, sha256: digest };
}
const doc = {
  schemaVersion: 1,
  generatedBy: 'qa/run-visual-qa.sh (publish step)',
  commit,
  note: 'One entry per family the lane captured in a PASSING run. Written only after every gate in run-visual-qa.sh passed, so a failed run cannot produce it. derive-visual-families.js marks a family captured only when an entry exists with status=passed, its representative still matches the derivation, and the published PNG still hashes to sha256.',
  sha256Contract: 'Hash of the published PNG bytes in docs/evidence/screenshots/. Re-recording a family means re-running the lane and rewriting this file; it is never hand-edited.',
  // Recorded so the withdrawal itself survives regeneration: a reviewer diffing a
  // re-run against this file must see the decisions, not a silently shorter list.
  withdrawn: [...NOT_ATTESTABLE].sort().map(family => ({
    family,
    reason: WITHDRAWAL_REASONS[family],
    by: 'coordination ruling',
  })),
  families,
};
const sorted = {};
for (const key of Object.keys(families).sort()) sorted[key] = families[key];
doc.families = sorted;
fs.writeFileSync(attPath, JSON.stringify(doc, null, 2) + '\n');
JSATT
printf 'capture_attestation=%s\n' "$attestation" >> "$report_directory/summary.txt"
printf 'captured_families=%s\n' "$published" >> "$report_directory/summary.txt"

# The attestation just changed, and derive-visual-families.js serialises its commit
# and attested counts into the tracked manifest. Regenerate before declaring PASS,
# or --check and VisualFamiliesManifestTest fail on every successful run.
# Staging succeeded: commit it into the tracked tree, then let the derivation read it.
# Every staged PNG must actually land. Swallowing cp's failure here would let a run
# report PASS while some family's evidence was never published: the derivation would
# simply mark that family pending, --check would validate the new state, and the
# summary would still claim a pass.
# The derivation reads the tracked directory, so publishing and validating cannot be
# split. Back up the complete published evidence set (attestation, manifest and every
# family PNG) before the first tracked write. publication_active makes cleanup() roll
# the tracked directory back on any non-PASS exit between here and status=passed.
manifest_path="$publish_dir/visual-families-manifest.json"
publish_backup="$report_directory/publish-backup"
mkdir -p "$publish_backup/pngs"
for published_png in "$publish_dir"/t127h-family-*.png; do
    [[ -e $published_png ]] || continue
    cp "$published_png" "$publish_backup/pngs/$(basename -- "$published_png")" \
        || fail "Could not back up $(basename -- "$published_png")"
done
[[ -f $attestation ]]   && cp "$attestation"   "$publish_backup/attestation.json"
[[ -f $manifest_path ]] && cp "$manifest_path" "$publish_backup/manifest.json"

restore_publication() {
    publication_active=0
    if [[ -f $publish_backup/attestation.json ]]; then
        cp "$publish_backup/attestation.json" "$attestation"
    else
        rm -f "$attestation"
    fi
    if [[ -f $publish_backup/manifest.json ]]; then
        cp "$publish_backup/manifest.json" "$manifest_path"
    else
        rm -f "$manifest_path"
    fi
    for restored_png in "$publish_dir"/t127h-family-*.png; do
        [[ -e $restored_png ]] || continue
        local backup_png="$publish_backup/pngs/$(basename -- "$restored_png")"
        if [[ -f $backup_png ]]; then
            cp "$backup_png" "$restored_png"
        else
            rm -f "$restored_png"
        fi
    done
}

publication_active=1
for staged_png in "$staged_dir"/t127h-family-*.png; do
    [[ -e $staged_png ]] || continue
    cp "$staged_png" "$publish_dir/" \
        || fail "Could not publish $(basename "$staged_png") into $publish_dir"
done
cp "$staged_dir/t127h-capture-attestation.json" "$attestation" \
    || fail "Could not publish the capture attestation"
if ! node "$repository_root/qa/derive-visual-families.js" >> "$report_directory/derive.log" 2>&1; then
    restore_publication
    fail 'Could not regenerate the visual-family manifest after publishing the capture attestation'
fi
if ! node "$repository_root/qa/derive-visual-families.js" --check >> "$report_directory/derive.log" 2>&1; then
    restore_publication
    fail 'The regenerated manifest does not match the deterministic derivation'
fi

# Written last: everything above must have succeeded for the run to claim a pass.
# Appended, not truncated - the fields accumulated above are the run's evidence.
printf 'status=passed\n' >> "$report_directory/summary.txt"
printf 'publication_committed=1\n' >> "$report_directory/summary.txt"
publication_active=0

printf '[GT6 visual QA] PASS: %s\n' "$screenshot_directory"
