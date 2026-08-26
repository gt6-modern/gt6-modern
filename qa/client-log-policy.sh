#!/usr/bin/env bash

# Fail closed for GT6 Modern client-load exceptions while allowing the one
# reviewed vanilla model-loader warning emitted for code-owned fluid blocks.
gt6_client_log_has_failure() {
    local log_file="$1"
    awk '
        function benign_blockstate_warning(line) {
            return line ~ /\/WARN\] \[minecraft\/BlockStateModelLoader\]: Exception loading blockstate definition: [\047\042]?gt6modern:[a-z0-9_.\/-]+[\047\042]?([ :]|$)/
        }
        {
            lower = tolower($0)
            if (benign_blockstate_warning($0)) {
                next
            }
            if (lower ~ /fatal|modloadingexception|failed to load mod/ ||
                    (lower ~ /exception/ && lower ~ /gt6modern/)) {
                print $0
                found = 1
            }
        }
        END { exit found ? 0 : 1 }
    ' "$log_file"
}
