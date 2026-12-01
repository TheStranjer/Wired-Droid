#!/usr/bin/env bash
# scripts/ci.sh — the whole gate in one command: Gradle wrapper validation,
# file-length limits, ktlint, detekt (every rule, with type resolution),
# unit, architecture and screenshot tests with coverage (screenshots are
# re-recorded into each module's build/outputs/roborazzi/), the coverage
# thresholds, diff coverage (every changed production line must run in a
# test), Android Lint on the app and every Android library module (every
# check, warnings as errors), the dependency analysis and the minified
# release build.
# .github/workflows/ci.yml runs this same script, so a clean run here is a
# green pipeline there.
#
# Every check runs even after another has failed, so one pass reports
# everything that is broken. The output is terse, so an agent can read all of
# it: a passing check prints nothing; a failing one prints its own output with
# Gradle's boilerplate, colour codes and the repository path stripped. Failed
# tests are listed by name with their exception and the stack frames in this
# project, and a failed lint or dependency analysis prints its report. A fully
# green local run prints nothing; in CI (or with CI_TIMINGS=1) a table of each
# check's duration follows.
#
# The exit status is explicit: 0 when every check passed, 1 otherwise.
#
# Usage:
#
#   scripts/ci.sh                  # run the whole gate
#   CI_TIMINGS=1 scripts/ci.sh    # also print how long each check took

set -uo pipefail

script_dir="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
repo_root="$(dirname -- "$script_dir")"
cd "$repo_root" || exit 1

# Make the pinned toolchain (mise.toml: the JDK and ktlint) findable from
# non-login shells, which never source the profile that activates mise.
if command -v mise >/dev/null 2>&1; then
  eval "$(mise env --shell bash)"
fi
for tool in java ktlint python3 git; do
  command -v "$tool" >/dev/null 2>&1 || {
    printf '%s not found on PATH; install the toolchain pinned in mise.toml\n' "$tool" >&2
    exit 1
  }
done
if [[ -z "${ANDROID_HOME:-}" && -d "$HOME/Android/Sdk" ]]; then
  export ANDROID_HOME="$HOME/Android/Sdk"
fi
[[ -n "${ANDROID_HOME:-}" ]] || {
  printf 'ANDROID_HOME is not set and ~/Android/Sdk does not exist\n' >&2
  exit 1
}

export NO_COLOR=1
log_dir="$(mktemp -d)"
trap 'rm -rf -- "$log_dir"' EXIT
failed_checks=()
timings=()

# clean LOG — LOG without colour codes, the repository path, Gradle's advice
# block (* Try: ... to the end of that block) or blank lines.
clean() {
  sed -E \
    -e 's/\x1b\[[0-9;?]*[[:alpha:]]//g' \
    -e "s|${repo_root}/||g" \
    -e 's|file://||g' \
    -e '/^\* Try:/,/^$/d' \
    -e '/^> Run with --/d' \
    -e '/^> Get more help at/d' \
    -e '/^BUILD FAILED in/d' \
    -e '/^There were [0-9]+ compiler errors found during analysis/d' \
    -e '/^Run detekt CLI with --debug/d' \
    -e '/^Successfully generated [a-z]+ at /d' \
    -e '/^[[:space:]]*$/d' \
    "$1"
}

# step LABEL COMMAND... — run the command with its output captured; on
# failure print its cleaned output and remember the label. Either way, record
# how many seconds the command took.
step() {
  local label="$1" log status started=$SECONDS
  shift
  log="$log_dir/${label//[^[:alnum:]]/-}.log"
  "$@" >"$log" 2>&1
  status=$?
  timings+=("$label"$'\t'"$((SECONDS - started))")
  if ((status == 0)); then
    return 0
  fi
  failed_checks+=("$label")
  printf '== %s: FAILED\n' "$label"
  clean "$log"
  return 1
}

# gradle TASK... — the wrapper, quiet, carrying on past failures so one run
# reports every broken module.
gradle() {
  ./gradlew --quiet --continue --console=plain "$@"
}

# check_wrapper — the committed gradle-wrapper.jar is Gradle's own, byte for
# byte (the checksum Gradle publishes for the version the wrapper downloads).
check_wrapper() {
  local version expected actual
  version="$(sed -nE 's|^distributionUrl=.*gradle-([0-9.]+)-bin\.zip$|\1|p' gradle/wrapper/gradle-wrapper.properties)"
  expected="$(curl -fsSL "https://services.gradle.org/distributions/gradle-${version}-wrapper.jar.sha256")" || {
    printf 'could not fetch the wrapper checksum for Gradle %s\n' "$version"
    return 1
  }
  actual="$(sha256sum gradle/wrapper/gradle-wrapper.jar | cut -d' ' -f1)"
  [[ "$expected" == "$actual" ]] && return 0
  printf 'gradle/wrapper/gradle-wrapper.jar does not match Gradle %s (expected %s, got %s)\n' \
    "$version" "$expected" "$actual"
  return 1
}

# check_file_lengths — no tracked or new file over its limit: production
# Kotlin 400 lines, test Kotlin 600, any other text file 1000. Binary files
# and recorded test fixtures (src/test/resources) are skipped. The fix is to
# split the file along a real seam, never to raise a limit.
check_file_lengths() {
  local path n limit
  local -a offenders=()
  while IFS= read -r -d '' path; do
    [[ -f "$path" ]] || continue
    [[ "$path" == */src/test/resources/* ]] && continue
    grep -Iq . -- "$path" || continue
    case "$path" in
      */src/test/*.kt) limit=600 ;;
      *.kt | *.kts) limit=400 ;;
      *) limit=1000 ;;
    esac
    n=$(wc -l <"$path")
    ((n > limit)) && offenders+=("$path: $n lines (limit $limit)")
  done < <(git ls-files -z --cached --others --exclude-standard)
  ((${#offenders[@]} == 0)) && return 0
  printf '%s\n' "${offenders[@]}"
  return 1
}

# check_ktlint — ktlint over every Kotlin file; the fix is `ktlint --format`.
check_ktlint() {
  ktlint --relative '**/*.kt' '**/*.kts' '!**/build/**' 2>&1 | grep -v 'WARN com.pinterest' | grep -v '^$'
  return "${PIPESTATUS[0]}"
}

# run_tests — the unit, architecture and screenshot tests with coverage. When
# any fail, name each one with why (scripts/test-failures.py reads the JUnit
# XML this run wrote), since the quiet console names none of them.
run_tests() {
  local marker="$log_dir/tests-started" status
  : >"$marker"
  gradle test recordRoborazziDebug koverXmlReport koverVerify
  status=$?
  ((status == 0)) && return 0
  python3 -I scripts/test-failures.py "$marker"
  return "$status"
}

# check_dependencies — the dependency analysis; when it fails, print its report,
# which is the only place the violations are spelled out.
check_dependencies() {
  local report='build/reports/dependency-analysis/build-health-report.txt' status
  gradle buildHealth
  status=$?
  ((status == 0)) && return 0
  [[ -f "$report" ]] && cat -- "$report" && printf '\n'
  return "$status"
}

# check_lint — Android Lint on the app and on every Android library module, so
# a dependency is checked by the change that adds it, not first by whichever
# later change wires its module into the app. The quiet console names only
# each module's first failure, so print every issue from the reports this run
# wrote, each once (the app's dependency check repeats its modules' issues),
# without lint's long explanations. Old reports are deleted first, so every
# report found afterwards belongs to this run (Gradle may restore one from its
# cache with an old timestamp). Gradle's own output is shown instead when no
# report has an issue, as when the code does not compile.
lint_reports() {
  find . -path '*/build/intermediates/lint_intermediate_text_report/debug/*' \
    -not -path './build-logic/*' -name 'lint-results*.txt' "$@"
}
check_lint() {
  local out="$log_dir/lint-gradle.log" status
  local -a reports=()
  lint_reports -delete
  gradle lintDebug >"$out" 2>&1
  status=$?
  ((status == 0)) && return 0
  mapfile -d '' reports < <(lint_reports -print0 | sort -z)
  if ((${#reports[@]} == 0)) || ! grep -qE ': (Error|Warning): ' -- "${reports[@]}"; then
    cat -- "$out"
    return "$status"
  fi
  awk '/^   Explanation for issues/ { skip = 1; next }
       skip && /^[^ ]/ { skip = 0 }
       skip || /^$/ || /^No issues found/ { next }
       /^[0-9]+ (error|warning)/ { next }
       /: (Error|Warning): / { keep = !($0 in seen); seen[$0] = 1; issues += keep }
       keep { print }
       END { printf "%d lint issue(s)\n", issues }' "${reports[@]}"
  return "$status"
}

# report_timings — in CI (CI=true) or with CI_TIMINGS=1, print how long each
# check took, in the order they ran, and append the same as a Markdown table to
# the GitHub step summary when there is one. Otherwise print nothing.
report_timings() {
  [[ "${CI:-}" == "true" || "${CI_TIMINGS:-}" == "1" ]] || return 0
  local entry label seconds total=0
  local summary="${GITHUB_STEP_SUMMARY:-}"
  printf '== timings\n'
  for entry in "${timings[@]}"; do
    label="${entry%%$'\t'*}"
    seconds="${entry#*$'\t'}"
    total=$((total + seconds))
    printf '%-40s %5ss\n' "$label" "$seconds"
  done
  printf '%-40s %5ss\n' 'total' "$total"
  [[ -n "$summary" ]] || return 0
  {
    printf '### Gate timings\n\n'
    printf '| Check | Seconds |\n'
    printf '|---|---:|\n'
    for entry in "${timings[@]}"; do
      printf '| %s | %s |\n' "${entry%%$'\t'*}" "${entry#*$'\t'}"
    done
    printf '| **total** | **%s** |\n' "$total"
  } >>"$summary"
}

step 'Gradle wrapper' check_wrapper
step 'file lengths' check_file_lengths
step 'ktlint' check_ktlint
step 'detekt' gradle detektMain detektTest detektDebugUnitTest
# Screenshot tests run in record mode: they must render, and any image that
# changed becomes part of the diff, where a person reviews it.
if step 'tests, screenshots and coverage' run_tests; then
  step 'diff coverage' python3 -I scripts/diff-coverage.py master
else
  failed_checks+=('diff coverage (skipped: tests failed)')
fi
step 'Android Lint' check_lint
step 'dependency analysis' check_dependencies
step 'release build' gradle :app:assembleRelease

report_timings
if ((${#failed_checks[@]} == 0)); then
  exit 0
fi
printf 'FAILED:'
printf ' [%s]' "${failed_checks[@]}"
printf '\n'
exit 1
