#!/usr/bin/env bash
# SPDX-License-Identifier: AGPL-3.0-or-later
# B10 (D216): real-client bilingual (en_us / zh_cn) and resource-reload acceptance.
#
# Requires a running dedicated server (same RCON/port defaults as run-visual-qa.sh).
# For each locale the client is started on a fresh game directory whose options.txt sets
# the language, joins the server, resolves three GT6 translation keys through real
# server `tellraw {"translate":...}` messages (the client resolves them, and the client
# log records the resulting [CHAT] text), then presses F3+T to reload resources, checks
# the reload started and produced no missing GT6 resource, and resolves the same keys
# again after the reload. Server-side state is untouched by the language client.

set -Eeuo pipefail

script_directory="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
repository_root="$(cd -- "$script_directory/.." && pwd)"
qa_root="$repository_root/neoforge/build/localization-qa"
server_address="${GT6_VISUAL_SERVER_ADDRESS:-127.0.0.1:25576}"
rcon_host="${GT6_VISUAL_RCON_HOST:-127.0.0.1}"
rcon_port="${GT6_VISUAL_RCON_PORT:-25596}"
rcon_password="${GT6_VISUAL_RCON_PASSWORD:-gt6-visual-qa-local-only}"
display_number="${GT6_LOCALIZATION_DISPLAY:-:99}"
client_pid=''
xvfb_pid=''
openbox_pid=''
window_id=''

rcon() {
    perl "$script_directory/rcon.pl" \
        "$rcon_host" "$rcon_port" "$rcon_password" "$1"
}

fail() {
    printf '[GT6 localization QA] ERROR: %s\n' "$*" >&2
    exit 1
}

kill_process_tree() {
    # The Gradle client runs in a subshell; its Java/Gradle children are not
    # children of this script after the subshell exits, so terminate the whole
    # tree from the leaves up instead of only the subshell PID.
    local pid="$1" child
    for child in $(pgrep -P "$pid" 2>/dev/null || true); do
        kill_process_tree "$child"
    done
    kill "$pid" 2>/dev/null || true
}

stop_client() {
    [[ -n $client_pid ]] || return 0
    if [[ -n $window_id ]]; then
        xdotool windowactivate --sync "$window_id" 2>/dev/null || true
        xdotool key --window "$window_id" alt+F4 2>/dev/null || true
    fi
    for _ in $(seq 1 30); do
        if ! kill -0 "$client_pid" 2>/dev/null; then
            wait "$client_pid" 2>/dev/null || true
            client_pid=''
            window_id=''
            return 0
        fi
        sleep 1
    done
    kill_process_tree "$client_pid"
    wait "$client_pid" 2>/dev/null || true
    client_pid=''
    window_id=''
}

cleanup() {
    set +e
    stop_client
    [[ -z $openbox_pid ]] || kill "$openbox_pid" 2>/dev/null || true
    [[ -z $xvfb_pid ]] || kill "$xvfb_pid" 2>/dev/null || true
}
trap cleanup EXIT
trap 'exit 130' INT
trap 'exit 143' TERM

case "$qa_root" in
    "$repository_root"/neoforge/build/localization-qa) ;;
    *) fail "Unsafe localization QA directory: $qa_root" ;;
esac
rm -rf -- "$qa_root"
report_directory="$qa_root/report"
mkdir -p "$report_directory"
summary="$report_directory/summary.txt"
reload_lines="$report_directory/reload-lines.txt"
: > "$summary"
: > "$reload_lines"

# Expected values come from the committed generated language files, never from the
# strings in this script. Keys are complete stable block/item names with distinct en/zh
# text and no placeholders.
python3 - "$repository_root" > "$report_directory/expected.tsv" <<'PYEXP'
import json, sys
root = sys.argv[1]
base = root + '/neoforge/src/generated/resources/assets/gt6modern/lang/'
en = json.load(open(base + 'en_us.json', encoding='utf-8'))
zh = json.load(open(base + 'zh_cn.json', encoding='utf-8'))
for key in (
    'block.gt6modern.bronze_steam_engine',
    'item.gt6modern.bronze_ingot',
    'block.gt6modern.brass_item_pipe',
):
    assert key in en and key in zh, key
    assert en[key] != zh[key], key
    assert '\t' not in en[key] and '\t' not in zh[key], key
    print('\t'.join((key, en[key], zh[key])))
PYEXP
[[ $(wc -l < "$report_directory/expected.tsv") -eq 3 ]] \
    || fail 'Could not read the three expected translation pairs from the committed language files'

Xvfb "$display_number" -screen 0 1280x720x24 -ac +extension GLX +render -noreset \
    > "$report_directory/xvfb.log" 2>&1 &
xvfb_pid=$!
sleep 2
if ! kill -0 "$xvfb_pid" 2>/dev/null; then
    fail "Xvfb failed to start on display $display_number (see report/xvfb.log); refusing to reuse an existing X server"
fi
export DISPLAY="$display_number"
openbox > "$report_directory/openbox.log" 2>&1 &
openbox_pid=$!

chat_count() {
    # Count client-chat messages whose complete text after the "[CHAT] " marker
    # equals the expected resolved string. A substring/prefix match would accept a
    # translation that merely contains the expected text plus extra suffix.
    awk -v expected="$2" '
        {
            marker = index($0, "[CHAT] ")
            if (marker == 0) next
            message = substr($0, marker + 7)
            sub(/\r$/, "", message)
            if (message == expected) count++
        }
        END { print count + 0 }
    ' "$1"
}

wait_for_translation() {
    local log="$1" expected="$2" before="$3" current=''
    for _ in $(seq 1 24); do
        sleep 0.5
        current="$(chat_count "$log" "$expected")"
        if (( current > before )); then
            return 0
        fi
    done
    fail "Client did not render translation '$expected' (count $current remained <= $before)"
}

run_locale() {
    local locale="$1" column="$2"
    local root="$qa_root/$locale"
    local client_directory="$root/client"
    local log="$root/client.log"
    mkdir -p "$client_directory"
    sed -e "s/^lang:.*/lang:$locale/" "$script_directory/visual/options.txt" \
        > "$client_directory/options.txt"
    grep -qx "lang:$locale" "$client_directory/options.txt" \
        || fail "Could not set lang:$locale in the client options"
    (
        cd "$repository_root"
        ./gradlew :neoforge:runVisualQaClient \
            "-Pgt6VisualQaRoot=$root" \
            "-Pgt6VisualQaServer=$server_address" \
            --no-daemon --console=plain
    ) > "$log" 2>&1 &
    client_pid=$!
    window_id=''
    for _ in $(seq 1 180); do
        window_id="$(xdotool search --onlyvisible --name 'Minecraft' 2>/dev/null | tail -1 || true)"
        [[ -z $window_id ]] || break
        kill -0 "$client_pid" 2>/dev/null || fail "Client exited before opening a window ($locale)"
        sleep 1
    done
    [[ -n $window_id ]] || fail "Minecraft window did not appear ($locale)"
    xdotool windowactivate --sync "$window_id"
    xdotool key --window "$window_id" alt+F10
    local players=''
    for _ in $(seq 1 180); do
        players="$(rcon 'list' 2>/dev/null || true)"
        [[ $players == *VisualQA* ]] && break
        kill -0 "$client_pid" 2>/dev/null || fail "Minecraft client exited before joining ($locale)"
        sleep 1
    done
    [[ $players == *VisualQA* ]] || fail "VisualQA did not join ($locale)"
    sleep 8

    local key en zh expected before
    while IFS=$'\t' read -r key en zh; do
        if [[ $column == en ]]; then expected="$en"; else expected="$zh"; fi
        before="$(chat_count "$log" "$expected")"
        rcon "tellraw VisualQA {\"translate\":\"$key\"}" >/dev/null
        wait_for_translation "$log" "$expected" "$before"
        printf 'locale=%s key=%s before_reload=passed resolved=%s\n' \
            "$locale" "$key" "$expected" >> "$summary"
    done < "$report_directory/expected.tsv"

    # Resource reload through the real client key binding (F3+T).
    local reloads_before reloads_after='' reloaded=0
    reloads_before="$(grep -c 'Reloading ResourceManager' "$log" || true)"
    xdotool windowactivate --sync "$window_id"
    xdotool keydown F3
    sleep 0.2
    xdotool key t
    sleep 0.2
    xdotool keyup F3
    for _ in $(seq 1 45); do
        sleep 1
        reloads_after="$(grep -c 'Reloading ResourceManager' "$log" || true)"
        if (( reloads_after > reloads_before )); then
            reloaded=1
            break
        fi
    done
    (( reloaded == 1 )) \
        || fail "F3+T did not start a client resource reload ($locale): before=$reloads_before after=$reloads_after"
    sleep 8
    if grep -Eqi \
        'missing (model|texture).*gt6modern[:/]|unable to load model.*gt6modern[:/]|using missing texture.*gt6modern[:/]' \
        "$log"
    then
        fail "Client resource reload reported a missing GT6 Modern model or texture ($locale)"
    fi

    while IFS=$'\t' read -r key en zh; do
        if [[ $column == en ]]; then expected="$en"; else expected="$zh"; fi
        before="$(chat_count "$log" "$expected")"
        rcon "tellraw VisualQA {\"translate\":\"$key\"}" >/dev/null
        wait_for_translation "$log" "$expected" "$before"
        printf 'locale=%s key=%s after_reload=passed resolved=%s\n' \
            "$locale" "$key" "$expected" >> "$summary"
    done < "$report_directory/expected.tsv"
    printf 'locale=%s resource_reload=passed reload_count=%s\n' \
        "$locale" "$reloads_after" >> "$summary"
    grep 'Reloading ResourceManager' "$log" | tail -2 >> "$reload_lines"
    stop_client
}

run_locale en_us en
run_locale zh_cn zh
printf 'status=passed\n' >> "$summary"
printf '[GT6 localization QA] PASS: %s\n' "$summary"
