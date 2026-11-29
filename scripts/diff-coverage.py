"""Diff coverage: every changed line of production Kotlin must run in a test.

Reads the merged Kover report (build/reports/kover/report.xml, JaCoCo XML)
and the lines changed since the merge base with the base branch (committed,
staged, unstaged and untracked alike). A changed line that compiles to code
but never ran in any test fails the gate. A line counts as run when any of its
instructions ran; branches the Kotlin compiler adds on its own are left to the
whole-project branch threshold in build.gradle.kts.

Usage: python3 -I scripts/diff-coverage.py [BASE]   (BASE defaults to master)
Exit status: 0 when every changed line ran, 1 otherwise.
"""

import re
import subprocess
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

REPORT = Path("build/reports/kover/report.xml")
SOURCE = re.compile(r"^(?:.+/)?src/main/kotlin/(?P<package>.+)/(?P<file>[^/]+\.kt)$")
HUNK = re.compile(r"^@@ -\d+(?:,\d+)? \+(?P<start>\d+)(?:,(?P<count>\d+))? @@")


def git(*args: str) -> str:
    return subprocess.run(["git", *args], check=True, capture_output=True, text=True).stdout


def merge_base(base: str) -> str | None:
    for ref in (f"origin/{base}", base):
        found = subprocess.run(["git", "merge-base", "HEAD", ref], capture_output=True, text=True)
        if found.returncode == 0:
            return found.stdout.strip()
    return None


def changed_lines(base_commit: str) -> dict[str, set[int]]:
    changed: dict[str, set[int]] = {}
    for path in git("diff", "--name-only", "--diff-filter=AMR", base_commit, "--", "*.kt").split():
        lines: set[int] = set()
        for row in git("diff", "--unified=0", base_commit, "--", path).splitlines():
            hunk = HUNK.match(row)
            if hunk:
                start, count = int(hunk["start"]), int(hunk["count"] or 1)
                lines.update(range(start, start + count))
        changed[path] = lines
    for path in git("ls-files", "--others", "--exclude-standard", "--", "*.kt").split():
        changed[path] = set(range(1, len(Path(path).read_text().splitlines()) + 1))
    return changed


def never_run(report: Path) -> dict[str, set[int]]:
    result: dict[str, set[int]] = {}
    for package in ET.parse(report).getroot().iter("package"):
        for source in package.findall("sourcefile"):
            key = f"{package.get('name')}/{source.get('name')}"
            result.setdefault(key, set()).update(
                int(line.get("nr")) for line in source.findall("line") if int(line.get("ci")) == 0
            )
    return result


def main() -> int:
    base = sys.argv[1] if len(sys.argv) > 1 else "master"
    base_commit = merge_base(base)
    if base_commit is None:
        print(f"diff coverage: no '{base}' branch to compare against; skipped")
        return 0
    if not REPORT.exists():
        print(f"diff coverage: {REPORT} is missing; run the tests with coverage first")
        return 1
    unrun = never_run(REPORT)
    failures = []
    for path, lines in sorted(changed_lines(base_commit).items()):
        source = SOURCE.match(path)
        if not source:
            continue
        missed = sorted(lines & unrun.get(f"{source['package']}/{source['file']}", set()))
        failures.extend(f"{path}:{line}: changed, but never ran in a test" for line in missed)
    print("\n".join(failures))
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())
