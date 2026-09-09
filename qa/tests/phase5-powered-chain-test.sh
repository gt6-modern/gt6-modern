#!/usr/bin/env bash

set -Eeuo pipefail

script_directory="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
source "$script_directory/../scenarios/phase5_powered_chain.sh"

fixture_directory="$(mktemp -d)"
trap 'rm -rf -- "$fixture_directory"' EXIT
query_counter="$fixture_directory/query-counter"
restored_state=''
final_state=''
direct_state=''
direct_rcon_status=0
saved_progress=0
report_directory="$fixture_directory"
server_world_status='not_run'

fail() { printf '%s\n' "$*" >&2; return 1; }
log() { :; }
assert_text() {
    local text="$1" expected="$2" message="$3"
    [[ $text == *"$expected"* ]] || fail "$message; missing: $expected; actual: $text"
}
assert_not_text() {
    local text="$1" rejected="$2" message="$3"
    [[ $text != *"$rejected"* ]] || fail "$message; unexpected: $rejected; actual: $text"
}
sleep() { :; }
start_acceptance_server() { :; }
stop_acceptance_server() { :; }
wait_for_block_text() { :; }

rcon() {
    local command="$1"
    [[ $command == 'data get block 3001 100 3000 gt6modern_machine' ]] || return 0
    if (( direct_rcon_status != 0 )); then
        return "$direct_rcon_status"
    fi
    if [[ -n $direct_state ]]; then
        printf '%s\n' "$direct_state"
        return 0
    fi
    local query_index
    query_index="$(<"$query_counter")"
    printf '%s\n' "$((query_index + 1))" > "$query_counter"
    case "$query_index" in
        0) printf '%s\n' '3001, 100, 3000 has the following block data: {schema_version: 3, inventory: {Size: 2, Items: [{count: 1, Slot: 0, id: "gt6modern:copper_ore"}]}, processing: {phase: "IDLE"}, kinetic_energy: {stored_units: 0L}}' ;;
        1) printf '%s\n' '3001, 100, 3000 has the following block data: {schema_version: 3, inventory: {Size: 2, Items: [{count: 2, Slot: 1, id: "gt6modern:copper_crushed"}]}, processing: {phase: "IDLE"}, kinetic_energy: {stored_units: 0L}}' ;;
        2) printf '%s\n' '3001, 100, 3000 has the following block data: {schema_version: 3, inventory: {Size: 2, Items: []}, processing: {phase: "PROCESSING", duration: 128L, outputs: [{material: "gt6modern:copper", form: "gt6modern:crushed", count: 2L}], recipe: "gt6modern:crusher/copper_ore", progress: 40L}, kinetic_energy: {stored_units: 0L}}' ;;
        3) printf '%s\n' "$restored_state" ;;
        4)
            if [[ -n $final_state ]]; then
                printf '%s\n' "$final_state"
            else
                printf '%s\n' '3001, 100, 3000 has the following block data: {schema_version: 3, awaiting_pull: 0b, processing: {phase: "IDLE"}, kinetic_energy: {schema_version: 1, stored_units: 45L, last_phase: "pull", energy_type: "gt6modern:kinetic_push"}, inventory: {Size: 2, Items: [{count: 2, Slot: 1, id: "gt6modern:copper_crushed"}]}}'
            fi
            ;;
        *) fail "Unexpected Crusher state query index: $query_index" ;;
    esac
}

assert_current_scenario_rejects() {
    local name="$1"
    restored_state="$2"
    final_state=''
    direct_state=''
    direct_rcon_status=0
    printf '0\n' > "$query_counter"
    saved_progress=0
    server_world_status='not_run'
    if run_phase5_powered_chain; then
        printf 'Expected current scenario to reject fixture: %s\n' "$name" >&2
        return 1
    fi
}

assert_current_scenario_rejects_final_running() {
    restored_state='3001, 100, 3000 has the following block data: {schema_version: 3, processing: {phase: "PROCESSING", outputs: [{material: "gt6modern:copper", form: "gt6modern:crushed", count: 2L}], progress: 64L, duration: 128L}, kinetic_energy: {stored_units: 32L}, inventory: {Size: 2, Items: []}}'
    final_state='3001, 100, 3000 has the following block data: {schema_version: 3, processing: {phase: "PROCESSING", outputs: [{material: "gt6modern:copper", form: "gt6modern:crushed", count: 2L}], progress: 96L, duration: 128L}, kinetic_energy: {stored_units: 16L}, inventory: {Size: 2, Items: [{count: 2, Slot: 1, id: "gt6modern:copper_crushed"}]}}'
    printf '0\n' > "$query_counter"
    saved_progress=0
    server_world_status='not_run'
    if run_phase5_powered_chain; then
        printf 'Expected current scenario to reject final active phase\n' >&2
        return 1
    fi
}

assert_restart_passes() {
    local name="$1" saved="$2"
    direct_state="$3"
    direct_rcon_status=0
    if ! verify_phase5_restart_state '3001 100 3000' "$saved"; then
        printf 'Expected restart fixture to pass: %s\n' "$name" >&2
        exit 1
    fi
}

assert_restart_fails() {
    local name="$1" saved="$2"
    direct_state="$3"
    direct_rcon_status="${4:-0}"
    if verify_phase5_restart_state '3001 100 3000' "$saved"; then
        printf 'Expected restart fixture to fail: %s\n' "$name" >&2
        exit 1
    fi
}

running_prefix='3001, 100, 3000 has the following block data: {schema_version: 3, inventory: {Size: 2, Items: []}, processing: '
running_suffix=', duration: 128L, outputs: [{material: "gt6modern:copper", form: "gt6modern:crushed", count: 2L}]}, kinetic_energy: {stored_units: 0L}}'

# Execute the production scenario end-to-end; the pre-fix scenario accepted both invalid snapshots.
assert_current_scenario_rejects missing \
    "${running_prefix}{phase: \"PROCESSING\", recipe: \"gt6modern:crusher/copper_ore\"${running_suffix}"
assert_current_scenario_rejects malformed \
    "${running_prefix}{phase: \"PROCESSING\", recipe: \"gt6modern:crusher/copper_ore\", progress: 64${running_suffix}"
assert_current_scenario_rejects_final_running

# Rollback and every valid ProcessingStateSnapshot phase.
assert_restart_fails rollback 64 \
    "${running_prefix}{phase: \"PROCESSING\", recipe: \"gt6modern:crusher/copper_ore\", progress: 63L${running_suffix}"
# Captured from the disposable dedicated server: outputs precedes progress and contains a nested compound.
assert_restart_passes actual-server-running 39 \
    '3001, 100, 3000 has the following block data: {schema_version: 3, awaiting_pull: 0b, processing: {phase: "PROCESSING", duration: 1152L, outputs: [{material: "gt6modern:hematite", form: "gt6modern:crushed", count: 6L}], recipe: "gt6modern:crusher/iron_ore", progress: 39L}, kinetic_energy: {schema_version: 1, stored_units: 44L, last_phase: "push", energy_type: "gt6modern:kinetic_push"}, inventory: {Size: 2, Items: []}}'
for phase in PROCESSING AWAITING_COMPLETION OUTPUT_BLOCKED; do
    progress=96
    [[ $phase == PROCESSING ]] || progress=128
    assert_restart_passes "valid-running-$phase" 64 \
        "${running_prefix}{phase: \"$phase\", recipe: \"gt6modern:crusher/copper_ore\", progress: ${progress}L${running_suffix}"
done

# Legitimate completed-before-read state: IDLE deliberately has no progress.
idle_prefix='3001, 100, 3000 has the following block data: {schema_version: 3, inventory: {Size: 2, Items: '
assert_restart_passes valid-already-completed 64 \
    '3001, 100, 3000 has the following block data: {schema_version: 3, awaiting_pull: 0b, processing: {phase: "IDLE"}, kinetic_energy: {schema_version: 1, stored_units: 45L, last_phase: "pull", energy_type: "gt6modern:kinetic_push"}, inventory: {Size: 2, Items: [{count: 2, Slot: 1, id: "gt6modern:copper_crushed"}]}}'
assert_restart_passes valid-output-slot-last 64 \
    "${idle_prefix}[{count: 2, id: \"gt6modern:copper_crushed\", Slot: 1}]}, processing: {phase: \"IDLE\"}, kinetic_energy: {stored_units: 0L}}"
assert_restart_passes valid-output-slot-first 64 \
    "${idle_prefix}[{Slot: 1, count: 2, id: \"gt6modern:copper_crushed\"}]}, processing: {phase: \"IDLE\"}, kinetic_energy: {stored_units: 0L}}"

# The exact output-slot stack matters; lookalike counts and leftover input are rejected.
assert_restart_fails output-count-20 64 \
    "${idle_prefix}[{count: 20, Slot: 1, id: \"gt6modern:copper_crushed\"}]}, processing: {phase: \"IDLE\"}, kinetic_energy: {stored_units: 0L}}"
assert_restart_fails unrelated-count-2 64 \
    "${idle_prefix}[{count: 2, Slot: 1, id: \"minecraft:cobblestone\"}, {count: 2, Slot: 0, id: \"minecraft:stick\"}]}, processing: {phase: \"IDLE\"}, kinetic_energy: {stored_units: 0L}}"
assert_restart_fails wrong-output-slot 64 \
    "${idle_prefix}[{count: 2, Slot: 0, id: \"gt6modern:copper_crushed\"}]}, processing: {phase: \"IDLE\"}, kinetic_energy: {stored_units: 0L}}"
assert_restart_fails missing-output 64 \
    "${idle_prefix}[]}, processing: {phase: \"IDLE\"}, kinetic_energy: {stored_units: 0L}}"
assert_restart_fails leftover-input 64 \
    "${idle_prefix}[{count: 1, id: \"gt6modern:copper_ore\", Slot: 0}, {count: 2, Slot: 1, id: \"gt6modern:copper_crushed\"}]}, processing: {phase: \"IDLE\"}, kinetic_energy: {stored_units: 0L}}"
assert_restart_fails output-first-input-slot-last 64 \
    "${idle_prefix}[{count: 2, Slot: 1, id: \"gt6modern:copper_crushed\"}, {count: 1, id: \"gt6modern:copper_ore\", Slot: 0}]}, processing: {phase: \"IDLE\"}, kinetic_energy: {stored_units: 0L}}"
assert_restart_fails unknown-phase 64 \
    "${running_prefix}{phase: \"RESTARTING\", recipe: \"gt6modern:crusher/copper_ore\", progress: 64L${running_suffix}"
assert_restart_fails failed-rcon 64 '' 1

printf 'phase5 powered-chain restart fixtures passed\n'
