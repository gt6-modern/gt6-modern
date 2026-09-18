#!/usr/bin/env bash

set -Eeuo pipefail

script_directory="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
repository_root="$(cd -- "$script_directory/.." && pwd)"
source "$script_directory/client-log-policy.sh"
acceptance_root="$repository_root/neoforge/build/acceptance"
runtime_root="$acceptance_root/runtime"
server_directory="$runtime_root/server"
client_directory="$runtime_root/client"
report_directory="$acceptance_root/report"
rcon_host='127.0.0.1'
rcon_port="${GT6_ACCEPTANCE_RCON_PORT:-25585}"
rcon_password='gt6-acceptance-local-only'
server_port="${GT6_ACCEPTANCE_SERVER_PORT:-25575}"
client_seconds="${GT6_ACCEPTANCE_CLIENT_SECONDS:-55}"

current_step='initializing'
result_status='failed'
build_status='not_run'
datagen_status='not_run'
server_world_status='not_run'
client_status='not_run'
core_tests=0
neoforge_tests=0
saved_progress=0
artifact_sha256='not_available'
server_pid=''
started_at="$(date -u +'%Y-%m-%dT%H:%M:%SZ')"

log() {
    printf '[GT6 acceptance] %s\n' "$*"
}

fail() {
    printf '[GT6 acceptance] ERROR: %s\n' "$*" >&2
    return 1
}

assert_text() {
    local text="$1"
    local expected="$2"
    local message="$3"
    [[ $text == *"$expected"* ]] || fail "$message; missing: $expected; actual: $text"
}

assert_not_text() {
    local text="$1"
    local rejected="$2"
    local message="$3"
    [[ $text != *"$rejected"* ]] || fail "$message; unexpected: $rejected; actual: $text"
}

rcon() {
    perl "$script_directory/rcon.pl" \
        "$rcon_host" "$rcon_port" "$rcon_password" "$1"
}

wait_for_block_text() {
    local position="$1"
    local expected="$2"
    local timeout_seconds="$3"
    local state=''
    for _ in $(seq 1 "$timeout_seconds"); do
        state="$(rcon "data get block ${position} gt6modern_machine")"
        if [[ $state == *"$expected"* ]]; then
            return 0
        fi
        sleep 1
    done
    fail "Timed out waiting for $expected at $position; last state: $state"
}

write_server_configuration() {
    mkdir -p "$server_directory"
    cat > "$server_directory/eula.txt" <<'EOF'
eula=true
EOF
    cat > "$server_directory/server.properties" <<EOF
allow-command-block=true
difficulty=peaceful
enable-rcon=true
enable-status=false
gamemode=creative
generate-structures=false
level-name=world
max-players=1
motd=GT6 Modern automated acceptance
online-mode=false
query.port=$server_port
rcon.password=$rcon_password
rcon.port=$rcon_port
server-port=$server_port
spawn-protection=0
sync-chunk-writes=true
view-distance=4
simulation-distance=4
EOF
}

start_acceptance_server() {
    local log_file="$1"
    current_step='starting_dedicated_server'
    : > "$log_file"
    (
        cd "$repository_root"
        ./gradlew :neoforge:runAcceptanceServer \
            "-Pgt6AcceptanceRoot=$runtime_root" \
            --no-daemon --console=plain
    ) > "$log_file" 2>&1 &
    server_pid=$!

    # GT6_ACCEPTANCE_SERVER_SECONDS (default 180): the gradle
    # --no-daemon cold start plus first-world creation can exceed 180s on a
    # loaded box (two identical 180s timeouts observed 2026-08-25 after the
    # W-I3a implementation/branch update; the first run of the same commit passed the server
    # phases) — same rationale as GT6_ACCEPTANCE_CLIENT_SECONDS.
    server_wait_seconds="${GT6_ACCEPTANCE_SERVER_SECONDS:-180}"
    for _ in $(seq 1 "$server_wait_seconds"); do
        if grep -Fq 'Done (' "$log_file"; then
            log "Dedicated server ready (PID $server_pid)"
            return 0
        fi
        if ! kill -0 "$server_pid" 2>/dev/null; then
            tail -n 100 "$log_file" >&2 || true
            fail "Dedicated server exited before reaching Done"
        fi
        sleep 1
    done
    tail -n 100 "$log_file" >&2 || true
    fail "Dedicated server did not reach Done within ${server_wait_seconds} seconds"
}

stop_acceptance_server() {
    if [[ -z $server_pid ]]; then
        return 0
    fi
    current_step='stopping_dedicated_server'
    rcon 'stop' >/dev/null 2>&1 || true
    for _ in $(seq 1 60); do
        if ! kill -0 "$server_pid" 2>/dev/null; then
            wait "$server_pid" 2>/dev/null || true
            server_pid=''
            return 0
        fi
        sleep 1
    done
    kill "$server_pid" 2>/dev/null || true
    wait "$server_pid" 2>/dev/null || true
    server_pid=''
}

count_tests() {
    local results_directory="$1"
    perl -ne '$total += $1 if /tests="(\d+)"/; END { print $total || 0 }' \
        "$results_directory"/*.xml
}

status_label_zh() {
    case "$1" in
        passed) printf '通过' ;;
        failed) printf '失败' ;;
        running) printf '运行中' ;;
        not_run) printf '未运行' ;;
        *) printf '%s' "$1" ;;
    esac
}

write_report() {
    local exit_code="$1"
    local ended_at
    local result_label
    local build_label
    local datagen_label
    local server_label
    local client_label
    local step_label="$current_step"
    ended_at="$(date -u +'%Y-%m-%dT%H:%M:%SZ')"
    result_label="$(status_label_zh "$result_status")"
    build_label="$(status_label_zh "$build_status")"
    datagen_label="$(status_label_zh "$datagen_status")"
    server_label="$(status_label_zh "$server_world_status")"
    client_label="$(status_label_zh "$client_status")"
    [[ $current_step != 'completed' ]] || step_label='已完成'
    mkdir -p "$report_directory"
    cat > "$report_directory/summary.json" <<EOF
{
  "status": "$result_status",
  "failed_step": "$current_step",
  "started_at": "$started_at",
  "ended_at": "$ended_at",
  "exit_code": $exit_code,
  "build": "$build_status",
  "datagen": "$datagen_status",
  "server_world": "$server_world_status",
  "client_smoke": "$client_status",
  "core_tests": $core_tests,
  "neoforge_tests": $neoforge_tests,
  "saved_progress_before_restart": $saved_progress,
  "artifact_sha256": "$artifact_sha256"
}
EOF
    cat > "$report_directory/summary.md" <<EOF
# GT6 Modern 自动验收结果

- 总结果：$result_label
- 构建与单元测试：$build_label
- 数据生成一致性：$datagen_label
- 专用服务器真实世界测试：$server_label
- 无界面客户端资源加载：$client_label
- Core 测试数：$core_tests
- NeoForge 测试数：$neoforge_tests
- 保存前铜矿进度：$saved_progress / 128
- JAR SHA-256：$artifact_sha256
- 开始：$started_at
- 结束：$ended_at
- 最后步骤：$step_label
EOF
}

on_exit() {
    local exit_code=$?
    set +e
    if [[ -n $server_pid ]] && kill -0 "$server_pid" 2>/dev/null; then
        rcon 'stop' >/dev/null 2>&1 || true
        sleep 2
        kill "$server_pid" 2>/dev/null || true
        wait "$server_pid" 2>/dev/null || true
    fi
    [[ $build_status != 'running' ]] || build_status='failed'
    [[ $datagen_status != 'running' ]] || datagen_status='failed'
    [[ $server_world_status != 'running' ]] || server_world_status='failed'
    [[ $client_status != 'running' ]] || client_status='failed'
    write_report "$exit_code"
    log "Result: $result_status"
    log "Report: $report_directory/summary.md"
    trap - EXIT
    exit "$exit_code"
}
trap on_exit EXIT

cd "$repository_root"
bash "$script_directory/tests/client-log-policy-test.sh"
bash "$script_directory/tests/phase5-powered-chain-test.sh"
case "$acceptance_root" in
    "$repository_root"/neoforge/build/acceptance) ;;
    *) fail "Unsafe acceptance directory: $acceptance_root" ;;
esac
rm -rf -- "$acceptance_root"
mkdir -p "$report_directory" "$client_directory"

current_step='gradle_test_build'
build_status='running'
log 'Running complete Gradle test/build suite'
./gradlew test build --no-daemon --console=plain \
    > "$report_directory/gradle-build.log" 2>&1
core_tests="$(count_tests "$repository_root/core/build/test-results/test")"
neoforge_tests="$(count_tests "$repository_root/neoforge/build/test-results/test")"
artifact_sha256="$(sha256sum "$repository_root/neoforge/build/libs/gt6modern-neoforge-0.0.1-dev.jar" | awk '{print $1}')"
build_status='passed'

current_step='datagen_consistency'
datagen_status='running'
log 'Running datagen and checking committed generated resources'
generated_snapshot="$acceptance_root/generated-before"
cp -a "$repository_root/neoforge/src/generated/resources" "$generated_snapshot"
./gradlew :neoforge:runData --no-daemon --console=plain \
    > "$report_directory/datagen.log" 2>&1
diff -ru --exclude='.cache' \
    "$generated_snapshot" \
    "$repository_root/neoforge/src/generated/resources" \
    > "$report_directory/datagen-diff.log"
datagen_status='passed'

current_step='prepare_dedicated_server'
server_world_status='running'
write_server_configuration
start_acceptance_server "$report_directory/server-first.log"
grep -Fq 'Loaded 124 GT6 Modern fluid processing recipes' \
    "$report_directory/server-first.log" \
    || fail 'Dedicated server did not load exactly 124 fluid processing recipes'
# T127F batch D2 and successors: four starter Crusher recipes plus the reviewed
# generalized recipes (batch-004+ and later fluid batches, 31 processing total)
# load through the processing listener.
grep -Fq 'Loaded 31 GT6 Modern processing recipes' \
    "$report_directory/server-first.log" \
    || fail 'Dedicated server did not load exactly 31 processing recipes'
source "$script_directory/scenarios/phase6_fluids.sh"
source "$script_directory/scenarios/phase8_transport.sh"
source "$script_directory/scenarios/phase9_redstone_cover.sh"
source "$script_directory/scenarios/phase9_resource_filters.sh"
source "$script_directory/scenarios/phase9_cover_control.sh"
source "$script_directory/scenarios/phase5_powered_chain.sh"
prepare_phase6_fluid_lifecycle
prepare_phase8_transport
prepare_phase9_redstone_cover
prepare_phase9_resource_filters
prepare_phase9_cover_control
run_phase5_powered_chain
verify_phase6_fluid_lifecycle
verify_phase8_transport
verify_phase9_redstone_cover
verify_phase9_resource_filters
verify_phase9_cover_control
stop_acceptance_server

current_step='headless_client_smoke'
client_status='running'
log "Running headless client smoke for ${client_seconds}s"
set +e
timeout --kill-after=10s "${client_seconds}s" xvfb-run -a \
    ./gradlew :neoforge:runAcceptanceClient \
    "-Pgt6AcceptanceRoot=$runtime_root" \
    --no-daemon --console=plain \
    > "$report_directory/client.log" 2>&1
client_exit=$?
set -e
if [[ $client_exit -ne 0 && $client_exit -ne 124 ]]; then
    fail "Headless client exited unexpectedly: $client_exit"
fi
grep -Fq 'GT6 Modern' "$report_directory/client.log" \
    || fail 'Client log did not list GT6 Modern'
grep -Fq 'mod/gt6modern' "$report_directory/client.log" \
    || fail 'Client did not load the GT6 Modern resource pack'
grep -Fq 'minecraft:textures/atlas/blocks.png-atlas' "$report_directory/client.log" \
    || fail 'Client did not create the block texture atlas'
# T127G-W-I2 fixer R1: retain generic GT6 exception detection and remove only
# the reviewed WARN/BlockStateModelLoader false-positive shape.
if gt6_client_log_has_failure "$report_directory/client.log" \
    > "$report_directory/client-log-failures.log"; then
    fail 'Client log contains a GT6 Modern loading exception'
fi
client_status='passed'

current_step='completed'
result_status='passed'
