# Shared boilerplate for the qa lane scripts (ISSUE-188).
#
# Each lane script sets the GT6_LANE_* variables below and then defines its
# own thin log()/fail()/rcon()/stop_server() wrappers around these helpers,
# keeping every existing call site and log prefix unchanged.

# shellcheck shell=bash

gt6_lane_log() {
    printf '[GT6 %s] %s\n' "$GT6_LANE_LABEL" "$*"
}

gt6_lane_fail() {
    printf '[GT6 %s] ERROR: %s\n' "$GT6_LANE_LABEL" "$*" >&2
    return 1
}

# gt6_lane_rcon <host> <port> <password> <command>
gt6_lane_rcon() {
    perl "$GT6_LANE_SCRIPT_DIRECTORY/rcon.pl" "$1" "$2" "$3" "$4"
}

# Stops the lane server recorded in GT6_LANE_SERVER_PID:
# polite rcon stop first, then force kill after 60 seconds.
gt6_lane_stop_server() {
    if [[ -z ${GT6_LANE_SERVER_PID} ]]; then
        return 0
    fi
    rcon 'stop' >/dev/null 2>&1 || true
    for _ in $(seq 1 60); do
        if ! kill -0 "$GT6_LANE_SERVER_PID" 2>/dev/null; then
            wait "$GT6_LANE_SERVER_PID" 2>/dev/null || true
            GT6_LANE_SERVER_PID=''
            return 0
        fi
        sleep 1
    done
    kill "$GT6_LANE_SERVER_PID" 2>/dev/null || true
    wait "$GT6_LANE_SERVER_PID" 2>/dev/null || true
    GT6_LANE_SERVER_PID=''
}
