#!/usr/bin/env bash

set -Eeuo pipefail

script_directory="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
repository_root="$(cd -- "$script_directory/.." && pwd)"
audit_root="$repository_root/neoforge/build/worldgen-audit"
report_root="$audit_root/report"
rcon_host='127.0.0.1'
rcon_port="${GT6_WORLDGEN_AUDIT_RCON_PORT:-25595}"
server_port="${GT6_WORLDGEN_AUDIT_SERVER_PORT:-25585}"
audit_seed="${GT6_WORLDGEN_AUDIT_SEED:-602214076000}"
maximum_total_ms="${GT6_WORLDGEN_AUDIT_MAX_TOTAL_MS:-180000}"
maximum_chunk_ms="${GT6_WORLDGEN_AUDIT_MAX_CHUNK_MS:-30000}"
audit_mode="${GT6_WORLDGEN_AUDIT_MODE:-vanilla_baseline}"
# T127G-W-I2 (D100): audit window dimension (minecraft:overworld|the_nether);
# T127G-W-END (D122): the End main-island window (minecraft:the_end).
audit_dimension="${GT6_WORLDGEN_AUDIT_DIMENSION:-minecraft:overworld}"
# T127G-END (D122): the End main-island audit uses the v1 window -6..6 by
# default (both modes); explicit override env values win for any dimension.
if [[ $audit_dimension == 'minecraft:the_end' ]]; then
    default_minimum_chunk=-6
    default_maximum_chunk=6
else
    default_minimum_chunk=64
    default_maximum_chunk=76
fi
minimum_chunk="${GT6_WORLDGEN_AUDIT_MIN_CHUNK:-$default_minimum_chunk}"
maximum_chunk="${GT6_WORLDGEN_AUDIT_MAX_CHUNK:-$default_maximum_chunk}"
case "$audit_dimension" in
    minecraft:overworld|minecraft:the_nether|minecraft:the_end) ;;
    *)
        printf '[GT6 worldgen audit] ERROR: Unsupported audit dimension: %s\n' "$audit_dimension" >&2
        exit 2
        ;;
esac
is_overworld_audit=0
[[ $audit_dimension == 'minecraft:overworld' ]] && is_overworld_audit=1
# Fixed v1 replacement audit schedule; appended to the replacement
# configuration text after catalog/grid_spacing so its digest covers the
# schedule the Java audit reports.
replacement_generation_schedule='features-halo1-xz-v1'
audit_catalog=''
grid_spacing="${GT6_WORLDGEN_AUDIT_GRID_SPACING:-3}"
run_prefix='baseline'
case "$audit_mode" in
    vanilla_baseline) ;;
    gt6_replacement)
        if [[ $audit_dimension == 'minecraft:the_end' ]]; then
            audit_catalog="${GT6_WORLDGEN_AUDIT_CATALOG:-gt6modern:end_large_veins}"
        else
            audit_catalog="${GT6_WORLDGEN_AUDIT_CATALOG:-gt6modern:starter_overworld}"
        fi
        run_prefix='replacement'
        ;;
    *)
        printf '[GT6 worldgen audit] ERROR: Unsupported audit mode: %s\n' "$audit_mode" >&2
        exit 2
        ;;
esac
rcon_password='gt6-worldgen-audit-local-only'
server_pid=''

log() {
    printf '[GT6 worldgen audit] %s\n' "$*"
}

fail() {
    printf '[GT6 worldgen audit] ERROR: %s\n' "$*" >&2
    return 1
}

rcon() {
    perl "$script_directory/rcon.pl" \
        "$rcon_host" "$rcon_port" "$rcon_password" "$1"
}

stop_server() {
    if [[ -z $server_pid ]]; then
        return 0
    fi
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

on_exit() {
    local exit_code=$?
    set +e
    stop_server
    trap - EXIT
    exit "$exit_code"
}
trap on_exit EXIT

write_server_configuration() {
    local runtime_directory="$1"
    mkdir -p "$runtime_directory"
    cat > "$runtime_directory/eula.txt" <<'EOF'
eula=true
EOF
    cat > "$runtime_directory/server.properties" <<EOF
difficulty=peaceful
enable-rcon=true
enable-status=false
generate-structures=false
level-name=world
level-seed=$audit_seed
level-type=minecraft:normal
max-players=1
max-tick-time=300000
motd=GT6 Modern worldgen audit
online-mode=false
rcon.password=$rcon_password
rcon.port=$rcon_port
server-port=$server_port
spawn-protection=0
sync-chunk-writes=true
view-distance=2
simulation-distance=2
EOF
}

write_end_baseline_pack() {
    local runtime_directory="$1"
    if [[ $audit_mode != 'vanilla_baseline' || $audit_dimension != 'minecraft:the_end' ]]; then
        return 0
    fi
    local pack_root="$runtime_directory/world/datapacks/gt6-audit-end-baseline"
    mkdir -p "$pack_root/data/gt6modern/neoforge/biome_modifier"
    printf '%s\n' '{"pack":{"pack_format":48,"description":"GT6 Modern End target-ore baseline isolation v1"}}' > "$pack_root/pack.mcmeta"
    printf '%s\n' '{"type":"neoforge:remove_features","biomes":"#minecraft:is_end","features":["gt6modern:end_large_veins","gt6modern:end_small_ores"],"steps":["underground_ores","top_layer_modification"]}' > "$pack_root/data/gt6modern/neoforge/biome_modifier/audit_end_baseline_remove_ores.json"
}

run_audit() {
    local run_name="$1"
    local runtime_directory="$audit_root/runtime-$run_name"
    local output_directory="$report_root/$run_name"
    local log_file="$report_root/$run_name-server.log"
    local configuration_digest="$2"
    write_server_configuration "$runtime_directory"
    write_end_baseline_pack "$runtime_directory"
    mkdir -p "$output_directory"
    : > "$log_file"

    log "Generating $audit_mode world $run_name"
    (
        cd "$repository_root"
        GT6_WORLDGEN_AUDIT_MODE="$audit_mode" \
        GT6_WORLDGEN_AUDIT_DIMENSION="$audit_dimension" \
        GT6_WORLDGEN_AUDIT_OUTPUT="$output_directory" \
        GT6_WORLDGEN_AUDIT_CONFIG_DIGEST="$configuration_digest" \
        GT6_WORLDGEN_AUDIT_CATALOG="$audit_catalog" \
        GT6_WORLDGEN_AUDIT_GRID_SPACING="$grid_spacing" \
        GT6_WORLDGEN_AUDIT_MIN_CHUNK_X="$minimum_chunk" \
        GT6_WORLDGEN_AUDIT_MAX_CHUNK_X="$maximum_chunk" \
        GT6_WORLDGEN_AUDIT_MIN_CHUNK_Z="$minimum_chunk" \
        GT6_WORLDGEN_AUDIT_MAX_CHUNK_Z="$maximum_chunk" \
        GT6_WORLDGEN_AUDIT_Y_BAND_WIDTH='32' \
        JAVA_TOOL_OPTIONS="${JAVA_TOOL_OPTIONS:+$JAVA_TOOL_OPTIONS }-Dmax.bg.threads=1" \
        ./gradlew :neoforge:runWorldgenAuditServer \
            "-Pgt6WorldgenAuditRoot=$runtime_directory" \
            --no-daemon --console=plain
    ) > "$log_file" 2>&1 &
    server_pid=$!

    for _ in $(seq 1 360); do
        if [[ -f $output_directory/failure.txt ]]; then
            tail -n 120 "$log_file" >&2 || true
            sed -n '1,120p' "$output_directory/failure.txt" >&2 || true
            fail "Worldgen audit $run_name reported failure"
        fi
        if [[ -f $output_directory/summary.json ]]; then
            stop_server
            local world_digest
            world_digest="$(
                find "$runtime_directory/world" -type f -print0 \
                    | sort -z \
                    | xargs -0 sha256sum \
                    | sha256sum \
                    | awk '{print $1}'
            )"
            printf '%s\n' "$world_digest" > "$output_directory/world.sha256"
            return 0
        fi
        if ! kill -0 "$server_pid" 2>/dev/null; then
            tail -n 120 "$log_file" >&2 || true
            fail "Worldgen audit $run_name exited before producing a report"
        fi
        sleep 1
    done
    tail -n 120 "$log_file" >&2 || true
    fail "Worldgen audit $run_name timed out"
}

case "$audit_root" in
    "$repository_root"/neoforge/build/worldgen-audit) ;;
    *) fail "Unsafe worldgen audit directory: $audit_root" ;;
esac
rm -rf -- "$audit_root"
mkdir -p "$report_root"

configuration_text="minecraft=1.21.1;neoforge=21.1.230;gt6modern=0.0.1-dev;mode=$audit_mode;seed=$audit_seed;chunks=$minimum_chunk..$maximum_chunk;y_band=32;structures=false;max_bg_threads=1"
# D100: the Overworld configuration text (and therefore its digest) stays
# byte-identical to the pre-W-I2 baseline; only non-default dimensions are
# named in the text.
if [[ $is_overworld_audit -eq 0 ]]; then
    configuration_text+=";dimension=$audit_dimension"
fi
if [[ $audit_mode == 'gt6_replacement' ]]; then
    configuration_text+=";catalog=$audit_catalog;grid_spacing=$grid_spacing;generation_schedule=$replacement_generation_schedule"
fi
if [[ $audit_mode == 'vanilla_baseline' && $audit_dimension == 'minecraft:the_end' ]]; then
    configuration_text+=';baseline_isolation=end-ore-features-off-v1;baseline_pack_format=48;baseline_removed_features=gt6modern:end_large_veins,gt6modern:end_small_ores'
fi
configuration_digest="$(printf '%s' "$configuration_text" | sha256sum | awk '{print $1}')"

log 'Compiling the isolated audit server'
(
    cd "$repository_root"
    ./gradlew :neoforge:classes --no-daemon --console=plain
) > "$report_root/compile.log" 2>&1

run_audit "$run_prefix-a" "$configuration_digest"
run_audit "$run_prefix-b" "$configuration_digest"

perl -MJSON::PP - \
    "$report_root/$run_prefix-a/summary.json" \
    "$report_root/$run_prefix-b/summary.json" \
    "$report_root/summary.json" \
    "$report_root/summary.zh_CN.md" \
    "$maximum_total_ms" \
    "$maximum_chunk_ms" \
    "$audit_mode" \
    "$audit_dimension" \
    "$configuration_text" \
    "$configuration_digest" \
    "$replacement_generation_schedule" <<'PERL'
use strict;
use warnings;
use utf8;
use JSON::PP;

sub read_json {
    my ($path) = @_;
    open my $handle, '<:encoding(UTF-8)', $path
        or die "Cannot read $path: $!\n";
    local $/;
    return decode_json(<$handle>);
}

my ($first_path, $second_path, $output_path, $markdown_path,
    $maximum_total_ms, $maximum_chunk_ms, $expected_mode, $audit_dimension,
    $configuration_text, $expected_configuration_digest,
    $replacement_generation_schedule) = @ARGV;
my $is_overworld_audit = ($audit_dimension // 'minecraft:overworld') eq 'minecraft:overworld' ? 1 : 0;
my $first = read_json($first_path);
my $second = read_json($second_path);
my $first_surface_path = $first_path;
my $second_surface_path = $second_path;
$first_surface_path =~ s/summary\.json$/surface-rocks.json/;
$second_surface_path =~ s/summary\.json$/surface-rocks.json/;
my $first_surface = read_json($first_surface_path);
my $second_surface = read_json($second_surface_path);

for my $entry (['run-a', $first], ['run-b', $second]) {
    my ($label, $report) = @$entry;
    die "$label invariant status is not passed\n"
        unless $report->{status} eq 'passed';
    die "$label has wrong mode\n"
        unless $report->{mode} eq $expected_mode;
    if ($expected_mode eq 'gt6_replacement') {
        die "$label replacement generation_schedule is missing\n"
            unless defined $report->{generation_schedule};
        die "$label replacement generation_schedule is not the v1 schedule\n"
            unless $report->{generation_schedule} eq $replacement_generation_schedule;
    }
    my $performance = $report->{performance};
    my $total_ms = $performance->{generation_elapsed_ms}
        + $performance->{scan_elapsed_ms};
    die "$label total time $total_ms ms exceeds $maximum_total_ms ms\n"
        if $total_ms > $maximum_total_ms;
    die "$label maximum chunk time $performance->{maximum_chunk_elapsed_ms} ms "
        . "exceeds $maximum_chunk_ms ms\n"
        if $performance->{maximum_chunk_elapsed_ms} > $maximum_chunk_ms;
}

die "Repeated worldgen configuration digests differ\n"
    unless $first->{configuration_digest} eq $second->{configuration_digest};
die "run-a worldgen configuration digest does not match the driver configuration\n"
    unless $first->{configuration_digest} eq $expected_configuration_digest;
die "run-b worldgen configuration digest does not match the driver configuration\n"
    unless $second->{configuration_digest} eq $expected_configuration_digest;

my $exact_digest_match =
    $first->{deterministic_digest} eq $second->{deterministic_digest};
my %first_buckets = map {
    join('|', $_->{block}, $_->{minimum_y}, $_->{maximum_y_exclusive}, $_->{biome})
        => $_->{count}
} @{$first->{counts}};
my %second_buckets = map {
    join('|', $_->{block}, $_->{minimum_y}, $_->{maximum_y_exclusive}, $_->{biome})
        => $_->{count}
} @{$second->{counts}};
my %bucket_keys = map { $_ => 1 } (keys %first_buckets, keys %second_buckets);
my $maximum_bucket_delta = 0;
for my $key (keys %bucket_keys) {
    my $first_count = $first_buckets{$key} // 0;
    my $second_count = $second_buckets{$key} // 0;
    my $delta = abs($first_count - $second_count);
    $maximum_bucket_delta = $delta if $delta > $maximum_bucket_delta;
    my $largest = $first_count > $second_count ? $first_count : $second_count;
    my $relative_allowance = int($largest * 0.01 + 0.999999);
    my $allowance = $relative_allowance > 16 ? $relative_allowance : 16;
    if ($expected_mode eq 'vanilla_baseline') {
        die "Vanilla baseline bucket drift $delta exceeds $allowance for $key\n"
            if $delta > $allowance;
    } elsif ($delta != 0) {
        die "GT6 replacement bucket differs by $delta for $key\n";
    }
}

my %totals = map { $_->{block} => $_->{count} } @{$first->{block_totals}};
my @vanilla_ids = (
    'minecraft:copper_ore',
    'minecraft:deepslate_copper_ore',
    'minecraft:iron_ore',
    'minecraft:deepslate_iron_ore',
    'minecraft:gold_ore',
    'minecraft:deepslate_gold_ore',
    'minecraft:raw_copper_block',
    'minecraft:raw_iron_block',
);
my $vanilla = 0;
$vanilla += $totals{$_} // 0 for @vanilla_ids;
# D139, pinned Loader_Worldgen L163-L173: these exact source targets may
# occur in GT6 stone layers, not through restored vanilla placed features.
# Only their intersection with the existing tracked IDs is subtracted.
my %source_vanilla_targets = map { $_ => 1 } (
    'minecraft:emerald_ore', 'minecraft:diamond_ore', 'minecraft:lapis_ore',
    'minecraft:redstone_ore', 'minecraft:gold_ore', 'minecraft:iron_ore',
    'minecraft:coal_ore', 'minecraft:infested_stone',
);
my $allowed_source_tracked = 0;
if ($expected_mode eq 'gt6_replacement' && $is_overworld_audit) {
    $allowed_source_tracked += $totals{$_} // 0
        for grep { $source_vanilla_targets{$_} } @vanilla_ids;
}
my $forbidden_tracked = $vanilla - $allowed_source_tracked;
my @spring_fluid_ids = (
    'gt6modern:liquid_extra_heavy_oil', 'gt6modern:liquid_heavy_oil',
    'gt6modern:liquid_medium_oil', 'gt6modern:liquid_light_oil',
    'gt6modern:gas_natural_gas', 'gt6modern:watergeothermal',
);
my %spring_fluid = map { $_ => 1 } @spring_fluid_ids;
# T127G task 10 + W-I3a/W-I3b (D097/D101/D102): decoration blocks
# (water/prismarine/sands/peat/logs/leaves/plants/red clay/Nether racks)
# are tracked for digest coverage but are not ore.
my @decor_ids = (
    'gt6modern:sea_water', 'gt6modern:riverwater', 'gt6modern:water_dirty',
    'gt6modern:prismarine_dark', 'gt6modern:prismarine_light',
    'gt6modern:sand_magnetite', 'gt6modern:sand_basaltic_mineral',
    'gt6modern:sand_granitic_mineral', 'gt6modern:peat',
    'gt6modern:log_dry', 'gt6modern:log_rotten', 'gt6modern:log_mossy',
    'gt6modern:log_frozen',
    'gt6modern:rubber_log', 'gt6modern:rubber_leaves',
    'gt6modern:maple_log', 'gt6modern:maple_leaves',
    'gt6modern:willow_log', 'gt6modern:willow_leaves',
    'gt6modern:bluemahoe_log', 'gt6modern:bluemahoe_leaves',
    'gt6modern:hazel_log', 'gt6modern:hazel_leaves',
    'gt6modern:cinnamon_log', 'gt6modern:cinnamon_leaves',
    'gt6modern:coconut_log', 'gt6modern:coconut_leaves',
    'gt6modern:rainbowood_log', 'gt6modern:rainbowood_leaves',
    'gt6modern:bluespruce_log', 'gt6modern:bluespruce_leaves',
    'gt6modern:sticks', 'gt6modern:glowtus', 'gt6modern:bush',
    'gt6modern:red_clay', 'gt6modern:nether_rock_indicator',
    'gt6modern:nether_crystal_arsenopyrite', 'gt6modern:nether_crystal_chalcopyrite',
    'gt6modern:nether_crystal_cinnabar', 'gt6modern:nether_crystal_cobaltite',
    'gt6modern:nether_crystal_galena', 'gt6modern:nether_crystal_kesterite',
    'gt6modern:nether_crystal_molybdenite', 'gt6modern:nether_crystal_pyrite',
    'gt6modern:nether_crystal_sphalerite', 'gt6modern:nether_crystal_stannite',
    'gt6modern:nether_crystal_stibnite', 'gt6modern:nether_crystal_tetrahedrite',
);
my %decor_block = map { $_ => 1 } @decor_ids;
my $gt6 = 0;
$gt6 += $totals{$_} for grep { /^gt6modern:/ && !$spring_fluid{$_} && !$decor_block{$_} } keys %totals;
# T127G task 9 (D096): spring body blocks are tracked for digest coverage
# but are not ore; counted separately.
my $spring_fluid_bodies = 0;
$spring_fluid_bodies += $totals{$_} for grep { $spring_fluid{$_} } keys %totals;
my $decor_blocks = 0;
$decor_blocks += $totals{$_} for grep { $decor_block{$_} } keys %totals;
if ($expected_mode eq 'vanilla_baseline') {
    die "Vanilla baseline contains no tracked Overworld ore\n"
        unless !$is_overworld_audit || $vanilla > 0;
    die "Vanilla baseline unexpectedly contains GT6 ore\n" unless $gt6 == 0;
} else {
    die "GT6 replacement still contains forbidden vanilla Overworld ore\n"
        unless $forbidden_tracked == 0;
    die "GT6 replacement contains no GT6 ore\n" unless $gt6 > 0;
    die "GT6 replacement contains no vein identities\n"
        unless !$is_overworld_audit || @{$first->{veins}};
    die "GT6 replacement deterministic digests differ\n" unless $exact_digest_match;
    my $json = JSON::PP->new->canonical;
    die "GT6 replacement vein identities differ\n"
        unless $json->encode($first->{veins}) eq $json->encode($second->{veins});
    die "GT6 replacement contains no surface rocks\n"
        unless !$is_overworld_audit
        || $first_surface->{observed_surface_rocks} > 0;
    die "GT6 replacement surface-rock counts differ\n"
        unless $first_surface->{observed_surface_rocks}
            == $second_surface->{observed_surface_rocks};
    die "GT6 replacement surface-rock digests differ\n"
        unless $first_surface->{deterministic_digest}
            eq $second_surface->{deterministic_digest};
    die "GT6 replacement surface-rock observations differ\n"
        unless $json->encode($first_surface->{rocks})
            eq $json->encode($second_surface->{rocks});
}
my %second_totals = map { $_->{block} => $_->{count} } @{$second->{block_totals}};
my %total_keys = map { $_ => 1 } (keys %totals, keys %second_totals);
for my $block (keys %total_keys) {
    my $first_count = $totals{$block} // 0;
    my $second_count = $second_totals{$block} // 0;
    my $delta = abs($first_count - $second_count);
    my $largest = $first_count > $second_count ? $first_count : $second_count;
    my $relative_allowance = int($largest * 0.005 + 0.999999);
    my $allowance = $relative_allowance > 32 ? $relative_allowance : 32;
    if ($expected_mode eq 'vanilla_baseline') {
        die "Vanilla baseline block-total drift $delta exceeds $allowance for $block\n"
            if $delta > $allowance;
    } elsif ($delta != 0) {
        die "GT6 replacement block-total drift $delta for $block\n";
    }
}
my $total_delta = abs(
    $first->{observed_ore_blocks} - $second->{observed_ore_blocks}
);
# Display only: avoid divide-by-zero; native undef emits null in JSON.
my $total_relative_delta;
if ($first->{observed_ore_blocks} > 0) {
    $total_relative_delta =
        $total_delta / $first->{observed_ore_blocks};
} elsif ($total_delta == 0) {
    $total_relative_delta = 0;
} else {
    $total_relative_delta = undef;
}

my $combined = {
    status => 'passed',
    seed => $first->{seed},
    configuration_text => $configuration_text,
    configuration_digest => $first->{configuration_digest},
    first_deterministic_digest => $first->{deterministic_digest},
    second_deterministic_digest => $second->{deterministic_digest},
    exact_digest_match => $exact_digest_match
        ? JSON::PP::true
        : JSON::PP::false,
    total_delta => $total_delta,
    total_relative_delta => $total_relative_delta,
    maximum_bucket_delta => $maximum_bucket_delta,
    chunk_count => $first->{bounds}->{chunk_count},
    vanilla_tracked_ore_blocks => $vanilla,
    allowed_source_tracked_ore_blocks => $allowed_source_tracked,
    forbidden_tracked_ore_blocks => $forbidden_tracked,
    gt6_ore_blocks => $gt6,
    spring_fluid_body_blocks => $spring_fluid_bodies,
    decor_blocks => $decor_blocks,
    surface_rock_count => $first_surface->{observed_surface_rocks},
    first_surface_rock_digest => $first_surface->{deterministic_digest},
    second_surface_rock_digest => $second_surface->{deterministic_digest},
    first_performance => $first->{performance},
    second_performance => $second->{performance},
    mode => $expected_mode,
    dimension => $audit_dimension,
    generation_schedule => $expected_mode eq 'gt6_replacement'
        ? $replacement_generation_schedule
        : $first->{generation_schedule},
};
open my $output, '>:encoding(UTF-8)', $output_path
    or die "Cannot write $output_path: $!\n";
print {$output} JSON::PP->new->canonical->pretty->encode($combined);
close $output;

open my $markdown, '>:encoding(UTF-8)', $markdown_path
    or die "Cannot write $markdown_path: $!\n";
print {$markdown} $expected_mode eq 'vanilla_baseline'
    ? "# GT6 Modern T102 原版世界生成审计\n\n"
    : "# GT6 Modern T103 替代世界生成审计\n\n";
print {$markdown} "- 结果：通过\n";
print {$markdown} "- 固定种子：$first->{seed}\n";
print {$markdown} "- audit dimension: $audit_dimension\n";
print {$markdown} "- 两次生成区块数：各 $first->{bounds}->{chunk_count}\n";
print {$markdown} "- 第一次摘要：`$first->{deterministic_digest}`\n";
print {$markdown} "- 第二次摘要：`$second->{deterministic_digest}`\n";
print {$markdown} "- 两次逐块摘要完全一致："
    . ($exact_digest_match ? "是" : "否（仅原版基线允许受控边界噪声）") . "\n";
my $total_relative_display = defined $total_relative_delta
    ? $total_relative_delta
    : '未定义（首轮总数为 0）';
print {$markdown} "- 两次目标矿石总数差：$total_delta（比例 $total_relative_display）\n";
print {$markdown} "- 最大 block/Y/biome 桶差：$maximum_bucket_delta\n";
print {$markdown} "- 原版目标矿石/噪声矿脉粗金属方块数：$vanilla\n";
print {$markdown} "- D139 源明确允许的已跟踪方块数：$allowed_source_tracked\n";
print {$markdown} "- 禁止的已跟踪原版方块数：$forbidden_tracked\n";
print {$markdown} "- GT6 自有矿石方块数：$gt6\n";
print {$markdown} "- 流体泉体方块数（task 9 D096，单独计）：$spring_fluid_bodies\n";
print {$markdown} "- 装饰方块数（task 10 D097，单独计）：$decor_blocks\n";
if ($expected_mode eq 'gt6_replacement') {
    print {$markdown} "- 地表岩石数：$first_surface->{observed_surface_rocks}\n";
    print {$markdown} "- 地表岩石坐标+载荷摘要：`$first_surface->{deterministic_digest}`\n";
    print {$markdown} "- 两次地表岩石摘要完全一致：是\n";
    print {$markdown} "- 替代生成调度（v1）：`$first->{generation_schedule}`\n";
}
print {$markdown} $expected_mode eq 'vanilla_baseline'
    ? "- 替代模式禁止原版矿石门：此为原版基线，不适用\n"
    : "- 替代模式硬门：禁止的已跟踪原版方块为零、GT6 矿石非空、适用维度矿脉检查及两次精确一致，全部通过\n";
print {$markdown} "- Amulet：未执行；只读图形检查仍需兼容且已授权的版本\n";
close $markdown;
PERL

cp "$report_root/$run_prefix-a/counts.csv" "$report_root/$run_prefix-counts.csv"
cp "$report_root/$run_prefix-a/chunk-timings.csv" "$report_root/$run_prefix-chunk-timings.csv"
cp "$report_root/$run_prefix-a/surface-rocks.json" "$report_root/$run_prefix-surface-rocks.json"
log "Audit passed: $report_root/summary.zh_CN.md"
