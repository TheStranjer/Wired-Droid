#!/usr/bin/env bash
# scripts/check-modules.sh — the gate's Gradle checks for the modules you name,
# and nothing else: detekt, the unit and screenshot tests, Android Lint
# (Android modules) and the dependency analysis. It compiles each module's
# main and test sources on the way, so a Kotlin error or warning and a broken
# Hilt graph show up here in minutes instead of a CI round later.
#
# It is not the gate. It skips what only the whole build can tell (ktlint,
# file lengths, coverage and diff coverage, the release build, the modules
# that depend on the ones you name); scripts/ci.sh in CI still decides.
#
# Output follows scripts/ci.sh: nothing when every check passes, otherwise
# Gradle's errors with the boilerplate stripped, every failed test by name with
# why, and each lint issue.
#
# Usage:
#
#   scripts/check-modules.sh :feature:timeline :app
#
# Exit status: 0 when every check passed, 1 when one failed, 2 on bad usage.

set -uo pipefail

script_dir="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
repo_root="$(dirname -- "$script_dir")"
cd "$repo_root" || exit 2

if command -v mise >/dev/null 2>&1; then
  eval "$(mise env --shell bash)"
fi
if [[ -z "${ANDROID_HOME:-}" && -d "$HOME/Android/Sdk" ]]; then
  export ANDROID_HOME="$HOME/Android/Sdk"
fi

usage() {
  printf 'usage: scripts/check-modules.sh :module [:module ...]\n' >&2
  printf 'modules: %s\n' "$(sed -nE 's/^include\("(:[^"]+)"\)$/\1/p' settings.gradle.kts | tr '\n' ' ')" >&2
  exit 2
}

(($# > 0)) || usage

tasks=()
for module in "$@"; do
  grep -qxF "include(\"$module\")" settings.gradle.kts || {
    printf 'not a module: %s\n' "$module" >&2
    usage
  }
  build_file="${module#:}"
  build_file="${build_file//://}/build.gradle.kts"
  if grep -q 'wired\.kotlin\.library' -- "$build_file"; then
    tasks+=("$module:detektMain" "$module:detektTest" "$module:test" "$module:projectHealth")
  else
    tasks+=("$module:detektMain" "$module:detektTest" "$module:detektDebugUnitTest"
      "$module:testDebugUnitTest" "$module:lintDebug" "$module:projectHealth")
  fi
done

export NO_COLOR=1
log_dir="$(mktemp -d)"
trap 'rm -rf -- "$log_dir"' EXIT
log="$log_dir/gradle.log"
marker="$log_dir/started"
: >"$marker"

lint_reports() {
  find . -path '*/build/intermediates/lint_intermediate_text_report/debug/*' \
    -not -path './build-logic/*' -name 'lint-results*.txt' "$@"
}
lint_reports -delete

./gradlew --quiet --continue --console=plain "${tasks[@]}" >"$log" 2>&1
status=$?
((status == 0)) && exit 0

sed -E \
  -e 's/\x1b\[[0-9;?]*[[:alpha:]]//g' \
  -e "s|${repo_root}/||g" \
  -e 's|file://||g' \
  -e '/^\* Try:/,/^$/d' \
  -e '/^> Run with --/d' \
  -e '/^> Get more help at/d' \
  -e '/^BUILD FAILED in/d' \
  -e '/^[[:space:]]*$/d' \
  "$log"

python3 -I scripts/test-failures.py "$marker"

# Reports were deleted before the run, so every one found now is this run's
# (Gradle may restore one from its cache with an old timestamp).
mapfile -d '' reports < <(lint_reports -print0 | sort -z)
if ((${#reports[@]} > 0)); then
  awk '/^   Explanation for issues/ { skip = 1; next }
       skip && /^[^ ]/ { skip = 0 }
       skip || /^$/ || /^No issues found/ { next }
       /^[0-9]+ (error|warning)/ { next }
       /: (Error|Warning): / { keep = !($0 in seen); seen[$0] = 1 }
       keep { print }' "${reports[@]}"
fi

printf 'FAILED: scripts/check-modules.sh %s\n' "$*"
exit 1
