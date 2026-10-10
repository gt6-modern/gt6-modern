#!/usr/bin/env bash

set -Eeuo pipefail

script_directory="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
repository_root="$(cd -- "$script_directory/.." && pwd)"
fixture_root="$script_directory/fixtures/worldgen-audit-driver"
temporary_root="$(mktemp -d "${TMPDIR:-/tmp}/gt6-worldgen-driver-contract.XXXXXX")"
keep_temporary=0
cleanup() {
    if ((keep_temporary)); then
        printf 'Preserved contract artifacts: %s\n' "$temporary_root" >&2
    else
        rm -rf -- "$temporary_root"
    fi
}
trap cleanup EXIT

failures=0

fail() {
    printf 'FAIL: %s\n' "$*" >&2
    failures=$((failures + 1))
}

configuration_text() {
    local mode="$1"
    local dimension="$2"
    local minimum_chunk="${3:-}"
    local maximum_chunk="${4:-}"
    local catalog_override="${5:-}"
    if [[ -z $minimum_chunk || -z $maximum_chunk ]]; then
        if [[ $dimension == 'minecraft:the_end' ]]; then
            minimum_chunk="${minimum_chunk:--6}"
            maximum_chunk="${maximum_chunk:-6}"
        else
            minimum_chunk="${minimum_chunk:-64}"
            maximum_chunk="${maximum_chunk:-76}"
        fi
    fi
    local text="minecraft=1.21.1;neoforge=21.1.230;gt6modern=0.0.1-dev;mode=$mode;seed=602214076000;chunks=$minimum_chunk..$maximum_chunk;y_band=32;structures=false;max_bg_threads=1"
    if [[ $dimension != 'minecraft:overworld' ]]; then
        text+=";dimension=$dimension"
    fi
    if [[ $mode == 'gt6_replacement' ]]; then
        local catalog="${catalog_override:-gt6modern:starter_overworld}"
        if [[ -z $catalog_override && $dimension == 'minecraft:the_end' ]]; then
            catalog='gt6modern:end_large_veins'
        fi
        text+=";catalog=$catalog;grid_spacing=3;generation_schedule=features-halo1-xz-v1"
    fi
    if [[ $mode == 'vanilla_baseline' && $dimension == 'minecraft:the_end' ]]; then
        text+=';baseline_isolation=end-ore-features-off-v1;baseline_pack_format=48;baseline_removed_features=gt6modern:end_large_veins,gt6modern:end_small_ores'
    fi
    printf '%s' "$text"
}

prepare_scenario() {
    local directory="$1"
    local scenario="$2"
    local mode="$3"
    local dimension="$4"
    local expected_digest="$5"
    mkdir -p "$directory"
    cp "$fixture_root"/*.json "$directory/"
    perl -MJSON::PP - "$directory" "$scenario" "$mode" "$dimension" "$expected_digest" <<'PERL'
use strict;
use warnings;
use JSON::PP;

my ($directory, $scenario, $mode, $dimension, $expected_digest) = @ARGV;
sub load_json {
    my ($path) = @_;
    open my $input, '<:encoding(UTF-8)', $path or die "Cannot read $path: $!\n";
    local $/;
    return decode_json(<$input>);
}
sub save_json {
    my ($path, $value) = @_;
    open my $output, '>:encoding(UTF-8)', $path or die "Cannot write $path: $!\n";
    print {$output} JSON::PP->new->canonical->pretty->encode($value);
}

my $a = load_json("$directory/summary-a.json");
my $b = load_json("$directory/summary-b.json");
my $surface_a = load_json("$directory/surface-rocks-a.json");
my $surface_b = load_json("$directory/surface-rocks-b.json");
for my $report ($a, $b) {
    $report->{mode} = $mode;
    $report->{dimension} = $dimension;
    $report->{configuration_digest} = $expected_digest;
    $report->{generation_schedule} = 'features-halo1-xz-v1'
        if $mode eq 'gt6_replacement';
}
for my $surface ($surface_a, $surface_b) {
    $surface->{mode} = $mode;
    $surface->{dimension} = $dimension;
}

if ($mode eq 'vanilla_baseline') {
    my $empty_end = ($dimension // '') eq 'minecraft:the_end';
    for my $report ($a, $b) {
        $report->{deterministic_digest} = 'b' x 64;
        if ($empty_end) {
            $report->{counts} = [];
            $report->{block_totals} = [];
            $report->{observed_ore_blocks} = 0;
        } else {
            $report->{counts} = [
                { block => 'minecraft:iron_ore', minimum_y => 0,
                  maximum_y_exclusive => 32, biome => 'minecraft:plains', count => 100 }
            ];
            $report->{block_totals} = [ { block => 'minecraft:iron_ore', count => 100 } ];
            $report->{observed_ore_blocks} = 100;
        }
        $report->{veins} = [];
    }
    for my $surface ($surface_a, $surface_b) {
        $surface->{observed_surface_rocks} = 0;
        $surface->{deterministic_digest} = 'd' x 64;
        $surface->{rocks} = [];
    }
}

if ($scenario eq 'replacement-zero') {
    # Valid control: no mutation.
} elsif ($scenario =~ /^source-block-([a-z_]+)$/) {
    my $block = "minecraft:$1";
    for my $report ($a, $b) {
        push @{$report->{counts}}, {
            block => $block, minimum_y => 0, maximum_y_exclusive => 32,
            biome => 'minecraft:plains', count => 7
        };
        push @{$report->{block_totals}}, { block => $block, count => 7 };
        $report->{observed_ore_blocks} += 7;
    }

} elsif ($scenario eq 'repeated-wrong-config') {
    $a->{configuration_digest} = '0' x 64;
    $b->{configuration_digest} = '0' x 64;
} elsif ($scenario eq 'repeated-different-config') {
    $b->{configuration_digest} = '0' x 64;
} elsif ($scenario eq 'second-only-block') {
    push @{$b->{block_totals}}, { block => 'gt6modern:copper_ore', count => 1 };
    $b->{observed_ore_blocks} = 101;
} elsif ($scenario =~ /^baseline-bucket-(within|minimum-exact|minimum-over|relative-exact|relative-over)$/) {
    my %second = (
        within => 990,
        'minimum-exact' => 984,
        'minimum-over' => 983,
        'relative-exact' => 1683,
        'relative-over' => 1682,
    );
    my %first = (
        within => 1000,
        'minimum-exact' => 1000,
        'minimum-over' => 1000,
        'relative-exact' => 1701,
        'relative-over' => 1701,
    );
    $a->{counts}->[0]->{count} = $first{$1};
    $b->{counts}->[0]->{count} = $second{$1};
    $a->{block_totals}->[0]->{count} = $first{$1};
    $b->{block_totals}->[0]->{count} = $second{$1};
    $a->{observed_ore_blocks} = $first{$1};
    $b->{observed_ore_blocks} = $second{$1};
} elsif ($scenario eq 'empty-end-baseline') {
    # Valid no-op control for the End empty-first baseline.
} elsif ($scenario =~ /^baseline-zero-bucket-(16|17)$/) {
    my $second_total = 0 + $1;
    $b->{deterministic_digest} = 'e' x 64;
    $b->{counts} = [ {
        block => 'minecraft:iron_ore', minimum_y => 0,
        maximum_y_exclusive => 32, biome => 'minecraft:plains',
        count => $second_total
    } ];
    $b->{block_totals} = [ { block => 'minecraft:iron_ore', count => $second_total } ];
    $b->{observed_ore_blocks} = $second_total;
} elsif ($scenario =~ /^baseline-zero-total-(32|33)$/) {
    my $second_total = 0 + $1;
    my @b_counts = $second_total == 32 ? (11, 11, 10) : (11, 11, 11);
    my @bands = (0, 32, 64);
    $b->{deterministic_digest} = 'f' x 64;
    $b->{counts} = [];
    for my $index (0 .. 2) {
        push @{$b->{counts}}, {
            block => 'minecraft:iron_ore', minimum_y => $bands[$index],
            maximum_y_exclusive => $bands[$index] + 32,
            biome => 'minecraft:plains', count => $b_counts[$index]
        };
    }
    $b->{block_totals} = [ { block => 'minecraft:iron_ore', count => $second_total } ];
    $b->{observed_ore_blocks} = $second_total;
} elsif ($scenario =~ /^baseline-block-(within|minimum-exact|minimum-over|relative-exact|relative-over)$/) {
    my $kind = $1;
    my %second_total = (
        within => 995,
        'minimum-exact' => 968,
        'minimum-over' => 967,
        'relative-exact' => 6567,
        'relative-over' => 6566,
    );
    my %first_total = (
        within => 1000,
        'minimum-exact' => 1000,
        'minimum-over' => 1000,
        'relative-exact' => 6601,
        'relative-over' => 6601,
    );
    my @a_counts = $kind =~ /^(within|minimum-)/ ? (334, 333, 333)
        : (2201, 2200, 2200);
    my @b_counts = $kind eq 'within' ? (332, 332, 331)
        : $kind eq 'minimum-exact' ? (323, 323, 322)
        : $kind eq 'minimum-over' ? (322, 323, 322)
        : $kind eq 'relative-exact' ? (2190, 2189, 2188)
        : (2189, 2189, 2188);
    my @bands = (0, 32, 64);
    $a->{counts} = [];
    $b->{counts} = [];
    for my $index (0 .. 2) {
        push @{$a->{counts}}, {
            block => 'minecraft:iron_ore', minimum_y => $bands[$index],
            maximum_y_exclusive => $bands[$index] + 32,
            biome => 'minecraft:plains', count => $a_counts[$index]
        };
        push @{$b->{counts}}, {
            block => 'minecraft:iron_ore', minimum_y => $bands[$index],
            maximum_y_exclusive => $bands[$index] + 32,
            biome => 'minecraft:plains', count => $b_counts[$index]
        };
    }
    $a->{block_totals}->[0]->{count} = $first_total{$kind};
    $b->{block_totals}->[0]->{count} = $second_total{$kind};
    $a->{observed_ore_blocks} = $first_total{$kind};
    $b->{observed_ore_blocks} = $second_total{$kind};
} elsif ($scenario eq 'replacement-bucket-delta') {
    $b->{counts}->[0]->{count} = 99;
} elsif ($scenario eq 'replacement-block-delta') {
    $b->{block_totals}->[0]->{count} = 99;
} elsif ($scenario eq 'configuration') {
    # Valid report used to observe the production configuration text/digest.
} elsif ($scenario eq 'replacement-schedule-wrong') {
    for my $report ($a, $b) {
        $report->{generation_schedule} = 'full-xz-v1';
    }
} elsif ($scenario eq 'replacement-schedule-missing') {
    for my $report ($a, $b) {
        delete $report->{generation_schedule};
    }
} elsif ($scenario eq 'replacement-digest-mismatch') {
    $b->{deterministic_digest} = 'c' x 64;
} elsif ($scenario eq 'performance-over-chunk') {
    for my $report ($a, $b) {
        $report->{performance}->{maximum_chunk_elapsed_ms} = 30000.5;
    }
} elsif ($scenario eq 'performance-over-total') {
    for my $report ($a, $b) {
        $report->{performance}->{generation_elapsed_ms} = 180000.25;
        $report->{performance}->{scan_elapsed_ms} = 0;
        $report->{performance}->{maximum_chunk_elapsed_ms} = 1;
    }
} else {
    die "Unknown scenario $scenario\n";
}

save_json("$directory/summary-a.json", $a);
save_json("$directory/summary-b.json", $b);
save_json("$directory/surface-rocks-a.json", $surface_a);
save_json("$directory/surface-rocks-b.json", $surface_b);
PERL
}

# The generated Gradle boundary is deliberately written here rather than kept
# as a repository fixture: only the world/server generation boundary is faked;
# both production drivers still execute their own configuration and comparison.
write_fake_gradle() {
    local path="$1"
    cat > "$path" <<'FAKE_GRADLE'
#!/usr/bin/env bash
set -Eeuo pipefail
if [[ -z ${GT6_WORLDGEN_AUDIT_OUTPUT:-} ]]; then exit 0; fi
if [[ -n ${GT6_TEST_EXPECTED_MIN_CHUNK:-} && ${GT6_WORLDGEN_AUDIT_MIN_CHUNK_X:-} != "$GT6_TEST_EXPECTED_MIN_CHUNK" ]]; then printf "unexpected min chunk X: %s\n" "${GT6_WORLDGEN_AUDIT_MIN_CHUNK_X:-}" >&2; exit 7; fi
if [[ -n ${GT6_TEST_EXPECTED_MAX_CHUNK:-} && ${GT6_WORLDGEN_AUDIT_MAX_CHUNK_X:-} != "$GT6_TEST_EXPECTED_MAX_CHUNK" ]]; then printf "unexpected max chunk X: %s\n" "${GT6_WORLDGEN_AUDIT_MAX_CHUNK_X:-}" >&2; exit 7; fi
if [[ -n ${GT6_TEST_EXPECTED_MIN_CHUNK:-} && ${GT6_WORLDGEN_AUDIT_MIN_CHUNK_Z:-} != "$GT6_TEST_EXPECTED_MIN_CHUNK" ]]; then printf "unexpected min chunk Z: %s\n" "${GT6_WORLDGEN_AUDIT_MIN_CHUNK_Z:-}" >&2; exit 7; fi
if [[ -n ${GT6_TEST_EXPECTED_MAX_CHUNK:-} && ${GT6_WORLDGEN_AUDIT_MAX_CHUNK_Z:-} != "$GT6_TEST_EXPECTED_MAX_CHUNK" ]]; then printf "unexpected max chunk Z: %s\n" "${GT6_WORLDGEN_AUDIT_MAX_CHUNK_Z:-}" >&2; exit 7; fi
if [[ ${GT6_WORLDGEN_AUDIT_MODE:-} == "vanilla_baseline" && -n ${GT6_WORLDGEN_AUDIT_CATALOG:-} ]]; then printf "unexpected catalog for vanilla_baseline: %s\n" "${GT6_WORLDGEN_AUDIT_CATALOG:-}" >&2; exit 7; fi
if [[ -n ${GT6_TEST_EXPECTED_CATALOG:-} && ${GT6_WORLDGEN_AUDIT_CATALOG:-} != "$GT6_TEST_EXPECTED_CATALOG" ]]; then printf "unexpected catalog: %s\n" "${GT6_WORLDGEN_AUDIT_CATALOG:-}" >&2; exit 7; fi
runtime_root=
for argument in "$@"; do case "$argument" in -Pgt6WorldgenAuditRoot=*) runtime_root=${argument#*=};; esac; done
if [[ -z $runtime_root ]]; then printf "audit baseline pack contract error: missing -Pgt6WorldgenAuditRoot argument\n" >&2; exit 8; fi
if [[ -n $runtime_root ]]; then
    mkdir -p "$runtime_root/world"
    printf "fixture\n" > "$runtime_root/world/fixture.txt"
fi
pack_root="$runtime_root/world/datapacks/gt6-audit-end-baseline"
end_baseline=0
if [[ $GT6_WORLDGEN_AUDIT_MODE == 'vanilla_baseline' && $GT6_WORLDGEN_AUDIT_DIMENSION == 'minecraft:the_end' ]]; then end_baseline=1; fi
if [[ $end_baseline -eq 1 ]]; then
    if [[ ! -d $pack_root ]]; then printf "audit baseline pack contract error: pack directory missing: %s\n" "$pack_root" >&2; exit 8; fi
    mapfile -d '' -t pack_entries < <(find "$pack_root" -type f -print0 | sort -z)
    if [[ ${#pack_entries[@]} -ne 2 ]]; then printf "audit baseline pack contract error: expected exactly two regular files, found %s\n" "${#pack_entries[@]}" >&2; exit 8; fi
    expected_mcmeta="$pack_root/pack.mcmeta"
    expected_modifier="$pack_root/data/gt6modern/neoforge/biome_modifier/audit_end_baseline_remove_ores.json"
    if [[ ${pack_entries[0]} != "$expected_modifier" || ${pack_entries[1]} != "$expected_mcmeta" ]]; then printf "audit baseline pack contract error: unexpected file set: %s\n" "${pack_entries[*]}" >&2; exit 8; fi
    perl - "$pack_root" <<'PERL_PACK'
use strict;
use warnings;
use JSON::PP;
my $root = $ARGV[0];
my $mcmeta = "$root/pack.mcmeta";
my $modifier = "$root/data/gt6modern/neoforge/biome_modifier/audit_end_baseline_remove_ores.json";
for my $f ($mcmeta, $modifier) {
    open my $fh, '<:raw', $f or die "audit baseline pack contract error: cannot read $f: $!\n";
    local $/;
    my $bytes = <$fh>;
    close $fh;
    if (index($bytes, "\r") >= 0) { die "audit baseline pack contract error: CR byte in $f\n"; }
    if (substr($bytes, -1) ne "\n") { die "audit baseline pack contract error: missing final LF in $f\n"; }
    if (index($bytes, "\xef\xbb\xbf") == 0) { die "audit baseline pack contract error: BOM in $f\n"; }
    if (substr($bytes, -2) eq "\n\n") { die "audit baseline pack contract error: extra LF in $f\n"; }
}
my $expected_mcmeta = { pack => { pack_format => 48, description => 'GT6 Modern End target-ore baseline isolation v1' } };
my $expected_modifier = { type => 'neoforge:remove_features', biomes => '#minecraft:is_end', features => ['gt6modern:end_large_veins','gt6modern:end_small_ores'], steps => ['underground_ores','top_layer_modification'] };
sub slurp { my ($f) = @_; open my $fh, '<:raw', $f or die "audit baseline pack contract error: cannot read $f: $!\n"; local $/; my $b = <$fh>; close $fh; return $b; }
my $actual_mcmeta = eval { decode_json(slurp($mcmeta)) };
if ($@) { die "audit baseline pack contract error: pack.mcmeta JSON invalid: $@\n"; }
my $actual_modifier = eval { decode_json(slurp($modifier)) };
if ($@) { die "audit baseline pack contract error: modifier JSON invalid: $@\n"; }
my $canon = JSON::PP->new->canonical->utf8;
if ($canon->encode($actual_mcmeta) ne $canon->encode($expected_mcmeta)) { die "audit baseline pack contract error: pack.mcmeta mismatch\n"; }
if ($canon->encode($actual_modifier) ne $canon->encode($expected_modifier)) { die "audit baseline pack contract error: modifier mismatch\n"; }
my $bytes_mcmeta = slurp($mcmeta);
my $bytes_modifier = slurp($modifier);
my $exp_mcmeta = '{"pack":{"pack_format":48,"description":"GT6 Modern End target-ore baseline isolation v1"}}' . "\n";
my $exp_modifier = '{"type":"neoforge:remove_features","biomes":"#minecraft:is_end","features":["gt6modern:end_large_veins","gt6modern:end_small_ores"],"steps":["underground_ores","top_layer_modification"]}' . "\n";
if ($bytes_mcmeta ne $exp_mcmeta) { die "audit baseline pack contract error: pack.mcmeta bytes mismatch\n"; }
if ($bytes_modifier ne $exp_modifier) { die "audit baseline pack contract error: modifier bytes mismatch\n"; }
PERL_PACK
else
    if [[ -e $pack_root ]]; then printf "audit baseline pack contract error: baseline pack present for non-End/non-vanilla run\n" >&2; exit 8; fi
fi
run=a; [[ $GT6_WORLDGEN_AUDIT_OUTPUT == *-b ]] && run=b
mkdir -p "$GT6_WORLDGEN_AUDIT_OUTPUT"
cp "$GT6_TEST_FIXTURE_DIRECTORY/summary-$run.json" "$GT6_WORLDGEN_AUDIT_OUTPUT/summary.json"
cp "$GT6_TEST_FIXTURE_DIRECTORY/surface-rocks-$run.json" "$GT6_WORLDGEN_AUDIT_OUTPUT/surface-rocks.json"
printf "block,minimum_y,maximum_y_exclusive,biome,count\ngt6modern:iron_ore,0,32,minecraft:plains,100\n" > "$GT6_WORLDGEN_AUDIT_OUTPUT/counts.csv"
printf "chunk_x,chunk_z,generation_elapsed_ms,scan_elapsed_ms\n64,64,1,1\n" > "$GT6_WORLDGEN_AUDIT_OUTPUT/chunk-timings.csv"
FAKE_GRADLE
    chmod +x "$path"
}

run_driver() {
    local driver="$1"
    local scenario_directory="$2"
    local mode="$3"
    local dimension="$4"
    local minimum_chunk_override="${5:-}"
    local maximum_chunk_override="${6:-}"
    local expected_min_chunk="${7:-}"
    local expected_max_chunk="${8:-}"
    local catalog_override="${9:-}"
    local expected_catalog=""
    if [[ $mode == 'gt6_replacement' ]]; then
        expected_catalog="${catalog_override:-gt6modern:starter_overworld}"
        if [[ -z $catalog_override && $dimension == 'minecraft:the_end' ]]; then
            expected_catalog='gt6modern:end_large_veins'
        fi
    fi
    local sandbox="$temporary_root/$driver-$(basename "$scenario_directory")"
    # PowerShell resolves the exact audit root before its normal cleanup.
    mkdir -p "$sandbox/qa" "$sandbox/neoforge/build/worldgen-audit"
    cp "$repository_root/qa/run-worldgen-audit.sh" "$sandbox/qa/"
    cp "$repository_root/qa/run-worldgen-audit.ps1" "$sandbox/qa/"
    cp "$repository_root/qa/rcon.pl" "$sandbox/qa/"
    write_fake_gradle "$sandbox/gradlew"

    if [[ $driver == sh ]]; then
        (
            cd "$sandbox"
            local -a bash_env=(
                GT6_TEST_FIXTURE_DIRECTORY="$scenario_directory"
                GT6_WORLDGEN_AUDIT_MODE="$mode"
                GT6_WORLDGEN_AUDIT_DIMENSION="$dimension"
            )
            [[ -n $minimum_chunk_override ]] && bash_env+=(GT6_WORLDGEN_AUDIT_MIN_CHUNK="$minimum_chunk_override")
            [[ -n $maximum_chunk_override ]] && bash_env+=(GT6_WORLDGEN_AUDIT_MAX_CHUNK="$maximum_chunk_override")
            [[ -n $catalog_override ]] && bash_env+=(GT6_WORLDGEN_AUDIT_CATALOG="$catalog_override")
            [[ -n $expected_min_chunk ]] && bash_env+=(GT6_TEST_EXPECTED_MIN_CHUNK="$expected_min_chunk")
            [[ -n $expected_max_chunk ]] && bash_env+=(GT6_TEST_EXPECTED_MAX_CHUNK="$expected_max_chunk")
            [[ -n $expected_catalog ]] && bash_env+=(GT6_TEST_EXPECTED_CATALOG="$expected_catalog")
            env "${bash_env[@]}" bash qa/run-worldgen-audit.sh
        ) >"$sandbox/stdout.log" 2>"$sandbox/stderr.log"
    else
        (
            cd "$sandbox"
            local -a ps_flags=(
                -NoLogo -NoProfile -File qa/run-worldgen-audit.ps1
                -AuditMode "$mode"
                -AuditDimension "$dimension"
                -GradleCommand "$sandbox/gradlew"
            )
            [[ -n $minimum_chunk_override ]] && ps_flags+=(-MinimumChunk "$minimum_chunk_override")
            [[ -n $maximum_chunk_override ]] && ps_flags+=(-MaximumChunk "$maximum_chunk_override")
            [[ -n $catalog_override ]] && ps_flags+=(-AuditCatalog "$catalog_override")
            env \
                GT6_TEST_FIXTURE_DIRECTORY="$scenario_directory" \
                ${expected_min_chunk:+GT6_TEST_EXPECTED_MIN_CHUNK="$expected_min_chunk"} \
                ${expected_max_chunk:+GT6_TEST_EXPECTED_MAX_CHUNK="$expected_max_chunk"} \
                ${expected_catalog:+GT6_TEST_EXPECTED_CATALOG="$expected_catalog"} \
                pwsh "${ps_flags[@]}"
        ) >"$sandbox/stdout.log" 2>"$sandbox/stderr.log"
    fi
}

assert_rejected() {
    local scenario="$1"
    local mode="$2"
    local dimension="$3"
    local expected_error="$4"
    local text digest scenario_directory driver sandbox
    text="$(configuration_text "$mode" "$dimension")"
    digest="$(printf '%s' "$text" | sha256sum | awk '{print $1}')"
    scenario_directory="$temporary_root/fixture-$scenario"
    prepare_scenario "$scenario_directory" "$scenario" "$mode" "$dimension" "$digest"
    for driver in sh ps1; do
        sandbox="$temporary_root/$driver-$(basename "$scenario_directory")"
        if run_driver "$driver" "$scenario_directory" "$mode" "$dimension"; then
            fail "$driver $scenario expected rejection but exited 0"
            keep_temporary=1
        elif grep -Eiq "$expected_error" "$sandbox/stdout.log" "$sandbox/stderr.log"; then
            printf 'PASS: %s %s rejected for expected reason\n' "$driver" "$scenario"
        else
            fail "$driver $scenario rejected for an unrelated reason"
            keep_temporary=1
            printf '%s\n' "--- $driver $scenario stdout ---" >&2
            sed -n '1,120p' "$sandbox/stdout.log" >&2
            printf '%s\n' "--- $driver $scenario stderr ---" >&2
            sed -n '1,120p' "$sandbox/stderr.log" >&2
        fi
    done
}

assert_accepted_summary() {
    local scenario="$1"
    local scenario_directory="$2"
    local sandbox="$3"
    local report="$sandbox/neoforge/build/worldgen-audit/report"
    local summary="$report/summary.json"
    local summary_zh="$report/summary.zh_CN.md"
    local fixture_a="$scenario_directory/summary-a.json"
    local fixture_b="$scenario_directory/summary-b.json"
    local surface_a="$scenario_directory/surface-rocks-a.json"
    local surface_b="$scenario_directory/surface-rocks-b.json"

    perl -MJSON::PP -e '
        use strict;
        use warnings;
        use utf8;
        my ($scenario, $summary, $summary_zh, $fixture_a, $fixture_b, $surface_a, $surface_b) = @ARGV;
        sub read_json {
            my ($path) = @_;
            open my $fh, "<:raw", $path or die "open $path: $!";
            local $/;
            my $raw = <$fh>;
            close $fh;
            return JSON::PP->new->utf8->decode($raw);
        }
        sub read_text {
            my ($path) = @_;
            open my $fh, "<:encoding(UTF-8)", $path or die "open $path: $!";
            local $/;
            my $text = <$fh>;
            close $fh;
            return defined $text ? $text : q{};
        }
        sub token {
            my ($v) = @_;
            return JSON::PP->new->allow_nonref->encode($v);
        }
        sub is_num {
            my ($t) = @_;
            return 0 unless defined $t;
            return $t =~ /^-?(?:\d+\.?\d*|\.\d+)(?:[eE][+-]?\d+)?$/ ? 1 : 0;
        }
        sub near {
            my ($a, $b) = @_;
            return abs($a - $b) <= 1e-12 ? 1 : 0;
        }

        my $out = read_json($summary);
        my $md = read_text($summary_zh);
        my $a = read_json($fixture_a);
        my $b = read_json($fixture_b);

        die "summary missing total_delta" unless exists $out->{total_delta};
        die "summary missing total_relative_delta" unless exists $out->{total_relative_delta};
        die "summary missing maximum_bucket_delta" unless exists $out->{maximum_bucket_delta};
        my $dtok = token($out->{total_delta});
        my $rtok = token($out->{total_relative_delta});
        my $mtok = token($out->{maximum_bucket_delta});
        die "total_delta not numeric" unless is_num($dtok);
        die "maximum_bucket_delta not numeric" unless is_num($mtok);

        my ($first, $second) = ($a->{observed_ore_blocks}, $b->{observed_ore_blocks});
        die "fixture observed missing" unless defined $first && defined $second;
        my $exp_delta = abs($second - $first);
        die "total_delta mismatch" unless near($dtok, $exp_delta);

        if ($first > 0) {
            die "total_relative_delta not numeric" unless is_num($rtok);
            die "total_relative_delta mismatch" unless near($rtok, $exp_delta / $first);
            die "positive-first undefined marker present" if $md =~ /未定义（首轮总数为 0）/;
        } elsif ($second == 0) {
            die "empty ratio not numeric0" unless is_num($rtok) && near($rtok, 0);
            die "empty markdown ratio not0" unless $md =~ /比例 0）/;
        } else {
            die "zero-first ratio not null" unless $rtok eq q{null};
            die "undefined marker missing" unless $md =~ /未定义（首轮总数为 0）/;
        }

        if ($scenario eq "empty-end-baseline") {
            die "empty first observed not0" unless $first == 0;
            die "empty second observed not0" unless $second == 0;
            die "empty total_delta not0" unless near($dtok, 0);
            die "A counts not empty" unless ref($a->{counts}) eq q{ARRAY} && @{$a->{counts}} == 0;
            die "A block_totals not empty" unless ref($a->{block_totals}) eq q{ARRAY} && @{$a->{block_totals}} == 0;
            die "A veins not empty" unless ref($a->{veins}) eq q{ARRAY} && @{$a->{veins}} == 0;
            die "B counts not empty" unless ref($b->{counts}) eq q{ARRAY} && @{$b->{counts}} == 0;
            die "B block_totals not empty" unless ref($b->{block_totals}) eq q{ARRAY} && @{$b->{block_totals}} == 0;
            die "B veins not empty" unless ref($b->{veins}) eq q{ARRAY} && @{$b->{veins}} == 0;
            my $sa = read_json($surface_a);
            my $sb = read_json($surface_b);
            die "surface a rocks not empty" unless ref($sa->{rocks}) eq q{ARRAY} && @{$sa->{rocks}} == 0;
            die "surface b rocks not empty" unless ref($sb->{rocks}) eq q{ARRAY} && @{$sb->{rocks}} == 0;
            die "surface a observed not0" unless defined $sa->{observed_surface_rocks} && $sa->{observed_surface_rocks} == 0;
            die "surface b observed not0" unless defined $sb->{observed_surface_rocks} && $sb->{observed_surface_rocks} == 0;
            die "empty max not0" unless is_num($mtok) && near($mtok, 0);
        } elsif ($scenario eq "baseline-zero-bucket-16") {
            die "A counts not empty" unless ref($a->{counts}) eq q{ARRAY} && @{$a->{counts}} == 0;
            die "bucket16 first observed not0" unless $first == 0;
            die "bucket16 second observed not16" unless $second == 16;
            die "bucket16 total_delta not16" unless near($dtok, 16);
            die "A block_totals not empty" unless ref($a->{block_totals}) eq q{ARRAY} && @{$a->{block_totals}} == 0;
            die "A veins not empty" unless ref($a->{veins}) eq q{ARRAY} && @{$a->{veins}} == 0;
            my $sum = 0;
            $sum += $_->{count} for @{$b->{counts} || []};
            die "B counts sum not16" unless $sum == 16;
            my @bt = @{$b->{block_totals} || []};
            die "B iron total not16" unless @bt == 1 && $bt[0]{block} eq q{minecraft:iron_ore} && $bt[0]{count} == 16;
            die "bucket16 max not16" unless is_num($mtok) && $mtok == 16;
        } elsif ($scenario eq "baseline-zero-total-32") {
            die "A counts not empty" unless ref($a->{counts}) eq q{ARRAY} && @{$a->{counts}} == 0;
            die "total32 first observed not0" unless $first == 0;
            die "total32 second observed not32" unless $second == 32;
            die "total32 total_delta not32" unless near($dtok, 32);
            die "A block_totals not empty" unless ref($a->{block_totals}) eq q{ARRAY} && @{$a->{block_totals}} == 0;
            die "A veins not empty" unless ref($a->{veins}) eq q{ARRAY} && @{$a->{veins}} == 0;
            my $sum = 0;
            $sum += $_->{count} for @{$b->{counts} || []};
            die "B counts sum not32" unless $sum == 32;
            my @bt = @{$b->{block_totals} || []};
            die "B iron total not32" unless @bt == 1 && $bt[0]{block} eq q{minecraft:iron_ore} && $bt[0]{count} == 32;
            die "total32 max not11" unless is_num($mtok) && $mtok == 11;
        }
        exit 0;
    ' "$scenario" "$summary" "$summary_zh" "$fixture_a" "$fixture_b" "$surface_a" "$surface_b"
}

assert_accepted() {
    local scenario="$1"
    local mode="$2"
    local dimension="$3"
    local minimum_chunk_override="${4:-}"
    local maximum_chunk_override="${5:-}"
    local text digest scenario_directory driver sandbox
    if [[ -n $minimum_chunk_override || -n $maximum_chunk_override ]]; then
        text="$(configuration_text "$mode" "$dimension" "$minimum_chunk_override" "$maximum_chunk_override")"
    else
        text="$(configuration_text "$mode" "$dimension")"
    fi
    digest="$(printf '%s' "$text" | sha256sum | awk '{print $1}')"
    local expected_min_chunk expected_max_chunk
    if [[ -n $minimum_chunk_override || -n $maximum_chunk_override ]]; then
        expected_min_chunk="$minimum_chunk_override"
        expected_max_chunk="$maximum_chunk_override"
    else
        local expected_chunks="${text#*;chunks=}"
        expected_min_chunk="${expected_chunks%%..*}"
        local after_min="${expected_chunks#*..}"
        expected_max_chunk="${after_min%%;*}"
    fi
    scenario_directory="$temporary_root/fixture-$scenario"
    prepare_scenario "$scenario_directory" "$scenario" "$mode" "$dimension" "$digest"
    for driver in sh ps1; do
        sandbox="$temporary_root/$driver-$(basename "$scenario_directory")"
        if run_driver "$driver" "$scenario_directory" "$mode" "$dimension" "$minimum_chunk_override" "$maximum_chunk_override" "$expected_min_chunk" "$expected_max_chunk"; then
            if [[ $mode == vanilla_baseline ]]; then
                if assert_accepted_summary "$scenario" "$scenario_directory" "$sandbox"; then
                    :
                else
                    fail "$driver $scenario summary assertion failed"
                    keep_temporary=1
                    continue
                fi
            fi
            printf 'PASS: %s %s accepted\n' "$driver" "$scenario"
        else
            fail "$driver $scenario expected acceptance but exited nonzero"
            keep_temporary=1
            printf '%s\n' "--- $driver $scenario stdout ---" >&2
            sed -n '1,120p' "$sandbox/stdout.log" >&2
            printf '%s\n' "--- $driver $scenario stderr ---" >&2
            sed -n '1,120p' "$sandbox/stderr.log" >&2
        fi
    done
}

assert_accepted replacement-zero gt6_replacement minecraft:overworld
assert_rejected repeated-wrong-config gt6_replacement minecraft:overworld 'configuration digest'
assert_rejected second-only-block gt6_replacement minecraft:overworld 'block[- ]total'
assert_rejected repeated-different-config gt6_replacement minecraft:overworld 'configuration digest'

assert_accepted baseline-bucket-within vanilla_baseline minecraft:overworld
assert_accepted baseline-bucket-minimum-exact vanilla_baseline minecraft:overworld
assert_rejected baseline-bucket-minimum-over vanilla_baseline minecraft:overworld 'bucket drift'
assert_accepted baseline-bucket-relative-exact vanilla_baseline minecraft:overworld
assert_rejected baseline-bucket-relative-over vanilla_baseline minecraft:overworld 'bucket drift'
assert_accepted baseline-block-within vanilla_baseline minecraft:overworld
assert_accepted baseline-block-minimum-exact vanilla_baseline minecraft:overworld
assert_rejected baseline-block-minimum-over vanilla_baseline minecraft:overworld 'block[- ]total drift'
assert_accepted baseline-block-relative-exact vanilla_baseline minecraft:overworld
assert_rejected baseline-block-relative-over vanilla_baseline minecraft:overworld 'block[- ]total drift'
assert_rejected replacement-bucket-delta gt6_replacement minecraft:overworld 'replacement bucket differs'
assert_rejected replacement-block-delta gt6_replacement minecraft:overworld 'replacement block[- ]total drift'
assert_rejected replacement-schedule-wrong gt6_replacement minecraft:overworld 'generation_schedule'
assert_rejected replacement-schedule-missing gt6_replacement minecraft:overworld 'generation_schedule'
assert_rejected replacement-digest-mismatch gt6_replacement minecraft:overworld 'deterministic digests differ'
assert_rejected performance-over-chunk gt6_replacement minecraft:overworld 'maximum chunk time'
assert_rejected performance-over-total gt6_replacement minecraft:overworld 'total time'

# D139: only exact source-declared ordinary iron/gold among the tracked IDs
# may occur in the Overworld replacement. No copper, deep, or raw-metal waiver.
assert_accepted source-block-iron_ore gt6_replacement minecraft:overworld
assert_accepted source-block-gold_ore gt6_replacement minecraft:overworld
for block in copper_ore deepslate_copper_ore deepslate_iron_ore deepslate_gold_ore raw_copper_block raw_iron_block; do
    assert_rejected "source-block-$block" gt6_replacement minecraft:overworld 'still contains.*vanilla.*ore'
done
for dimension in minecraft:the_nether minecraft:the_end; do
    for block in iron_ore gold_ore; do
        assert_rejected "source-block-$block" gt6_replacement "$dimension" 'still contains.*vanilla.*ore'
    done
done


assert_configuration() {
    local mode="$1"
    local dimension="$2"
    local catalog_override="${3:-}"
    local text digest scenario_directory driver sandbox output
    if [[ -n $catalog_override ]]; then
        text="$(configuration_text "$mode" "$dimension" '' '' "$catalog_override")"
    else
        text="$(configuration_text "$mode" "$dimension")"
    fi
    digest="$(printf '%s' "$text" | sha256sum | awk '{print $1}')"
    scenario_directory="$temporary_root/fixture-configuration-${mode}-${dimension//:/_}"
    if [[ -n $catalog_override ]]; then
        scenario_directory="$scenario_directory-$(printf '%s' "$catalog_override" | sha256sum | awk '{print substr($1,1,8)}')"
    fi
    prepare_scenario "$scenario_directory" configuration "$mode" "$dimension" "$digest"
    for driver in sh ps1; do
        sandbox="$temporary_root/$driver-$(basename "$scenario_directory")"
        if ! run_driver "$driver" "$scenario_directory" "$mode" "$dimension" '' '' '' '' "$catalog_override"; then
            fail "$driver $mode $dimension configuration control exited nonzero"
            keep_temporary=1
            sed -n '1,120p' "$sandbox/stderr.log" >&2
            continue
        fi
        output="$sandbox/neoforge/build/worldgen-audit/report/summary.json"
        if perl -MJSON::PP - "$output" "$text" "$digest" <<'PERL'
use strict;
use warnings;
use JSON::PP;
my ($path, $text, $digest) = @ARGV;
open my $input, '<:encoding(UTF-8)', $path or die "Cannot read $path: $!\n";
local $/;
my $summary = decode_json(<$input>);
die "configuration_text mismatch\n" unless $summary->{configuration_text} eq $text;
die "configuration_digest mismatch\n" unless $summary->{configuration_digest} eq $digest;
PERL
        then
            printf 'PASS: %s %s %s configuration text/digest\n' "$driver" "$mode" "$dimension"
        else
            fail "$driver $mode $dimension configuration text/digest mismatch"
            keep_temporary=1
        fi
    done
}

assert_invalid_dimension() {
    local mode='gt6_replacement'
    local dimension='minecraft:the_moon'
    local text digest scenario_directory driver sandbox
    text="$(configuration_text "$mode" "$dimension")"
    digest="$(printf '%s' "$text" | sha256sum | awk '{print $1}')"
    scenario_directory="$temporary_root/fixture-invalid-dimension"
    prepare_scenario "$scenario_directory" configuration "$mode" "$dimension" "$digest"
    for driver in sh ps1; do
        sandbox="$temporary_root/$driver-$(basename "$scenario_directory")"
        if run_driver "$driver" "$scenario_directory" "$mode" "$dimension"; then
            fail "$driver invalid dimension expected rejection but exited 0"
            keep_temporary=1
        elif grep -Eiq 'Unsupported audit dimension|ValidateSet|valid set' "$sandbox/stdout.log" "$sandbox/stderr.log"; then
            printf 'PASS: %s invalid dimension rejected\n' "$driver"
        else
            fail "$driver invalid dimension rejected for an unrelated reason"
            keep_temporary=1
            sed -n '1,120p' "$sandbox/stderr.log" >&2
        fi
    done
}

# D100: Overworld is byte-identical to the original text; only non-default
# dimensions append dimension, and replacement appends catalog/grid spacing.
assert_configuration vanilla_baseline minecraft:overworld
assert_configuration vanilla_baseline minecraft:the_nether
assert_configuration vanilla_baseline minecraft:the_end
assert_configuration gt6_replacement minecraft:overworld
assert_configuration gt6_replacement minecraft:the_nether
assert_configuration gt6_replacement minecraft:the_end
assert_configuration gt6_replacement minecraft:the_end gt6modern:starter_overworld
assert_invalid_dimension

# B01: the End main-island audit declares its own central-island window
# (-6..6 by default, both modes); explicit bounds still win. Other
# dimensions keep the fixed 64..76 replacement window.
assert_accepted replacement-zero gt6_replacement minecraft:the_end
assert_accepted empty-end-baseline vanilla_baseline minecraft:the_end
assert_accepted empty-end-baseline vanilla_baseline minecraft:the_end 0 31
assert_accepted baseline-zero-bucket-16 vanilla_baseline minecraft:the_end
assert_rejected baseline-zero-bucket-17 vanilla_baseline minecraft:the_end 'bucket drift'
assert_accepted baseline-zero-total-32 vanilla_baseline minecraft:the_end
assert_rejected baseline-zero-total-33 vanilla_baseline minecraft:the_end 'block[- ]total drift'
assert_accepted replacement-zero gt6_replacement minecraft:the_end 0 31
assert_accepted replacement-zero gt6_replacement minecraft:overworld
assert_accepted replacement-zero vanilla_baseline minecraft:overworld
assert_accepted replacement-zero gt6_replacement minecraft:the_nether

if ((failures > 0)); then
    printf '%d contract assertion(s) failed\n' "$failures" >&2
    exit 1
fi
printf 'All worldgen audit driver contract assertions passed\n'
