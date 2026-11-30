"""Failed tests: name every test that failed, with why, from Gradle's JUnit XML.

The gate runs Gradle quietly, so a failing test task only prints how many tests
failed and where the HTML report is. This reads the JUnit XML results that the
run just wrote (files newer than MARKER) and prints each failed test as
`module: Class > test`, its exception and message, and the stack frames that
point into this project's code, so the failure can be fixed from the log alone.

A test that used FailureDiagnostics (core/testing), as every Compose test does
through WiredComposeRule, also wrote a report when it failed: the trace the
code under test logged, what was on the screen, the live coroutines and the
threads. Each report is printed under its test, within a budget so that one
broken change cannot flood the log: a report that matches one already printed
(but for times, counts and ids) only names that test, a long report is cut,
and none is printed past a total size.

Usage: python3 -I scripts/test-failures.py MARKER
Exit status: always 0; the test task's own status is what fails the gate.
"""

import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

PROJECT_FRAME = "at zone.thewired."
MAX_FAILURES = 40
MAX_MESSAGE_LINES = 6
MAX_LINE = 300
MAX_PROJECT_FRAMES = 6
MAX_CAUSES = 3

REPORT = re.compile(r"^==== diagnostics:.*?^==== end of diagnostics$", re.MULTILINE | re.DOTALL)
MAX_REPORT_LINES = 150
REPORT_BUDGET = 20_000
# Times, counts, ids and addresses differ between two reports of the same problem.
VARYING = re.compile(r"[0-9a-f]{6,}|\d+")


def result_files(since: float) -> list[Path]:
    found = []
    for path in Path(".").glob("**/build/test-results/*/TEST-*.xml"):
        if "build-logic" in path.parts:
            continue
        if path.stat().st_mtime >= since:
            found.append(path)
    return sorted(found)


def module_of(path: Path) -> str:
    parts = path.parts
    return "/".join(parts[: parts.index("build")]) or "."


def clip(line: str) -> str:
    line = line.rstrip()
    return line if len(line) <= MAX_LINE else line[: MAX_LINE - 1] + "…"


def describe(problem: ET.Element) -> list[str]:
    lines = (problem.text or problem.get("message") or "").splitlines()
    header = []
    for line in lines:
        if line.lstrip().startswith("at "):
            break
        if line.strip():
            header.append(clip(line))
    out = header[:MAX_MESSAGE_LINES]
    if len(header) > MAX_MESSAGE_LINES:
        out.append(f"  … {len(header) - MAX_MESSAGE_LINES} more message lines")
    frames = [clip("    " + line.strip()) for line in lines if line.strip().startswith(PROJECT_FRAME)]
    out.extend(frames[:MAX_PROJECT_FRAMES])
    causes = [clip(line.strip()) for line in lines if line.strip().startswith("Caused by:")]
    out.extend(causes[:MAX_CAUSES])
    return out


def report_of(case: ET.Element) -> str | None:
    """The diagnostics report the test wrote to its own output, if it wrote one."""
    for stream in ("system-err", "system-out"):
        found = REPORT.search(case.findtext(stream) or "")
        if found:
            return found.group(0)
    return None


def failures(path: Path) -> list[tuple[str, list[str], str | None]]:
    try:
        root = ET.parse(path).getroot()
    except ET.ParseError as error:
        return [(f"{module_of(path)}: {path.name}", [f"unreadable test results: {error}"], None)]
    found = []
    for case in root.iter("testcase"):
        problem = case.find("failure")
        if problem is None:
            problem = case.find("error")
        if problem is None:
            continue
        name = f"{module_of(path)}: {case.get('classname', '?').rsplit('.', 1)[-1]} > {case.get('name', '?')}"
        found.append((name, describe(problem), report_of(case)))
    return found


class Reports:
    """Decides which diagnostics reports are printed, and how much of each."""

    def __init__(self) -> None:
        self.size = 0
        self.seen: dict[str, str] = {}

    def lines(self, name: str, report: str) -> list[str]:
        shape = VARYING.sub("#", report.split("\n", 1)[-1])
        if shape in self.seen:
            return [f"(diagnostics as for {self.seen[shape]})"]
        self.seen[shape] = name
        if self.size >= REPORT_BUDGET:
            return ["(diagnostics left out: the log already carries enough of them)"]
        lines = [clip(line) for line in report.splitlines()]
        if len(lines) > MAX_REPORT_LINES:
            lines = lines[: MAX_REPORT_LINES - 1] + [f"… {len(lines) - MAX_REPORT_LINES + 1} more lines"]
        self.size += sum(len(line) + 1 for line in lines)
        return lines


def main() -> int:
    if len(sys.argv) != 2:
        print(__doc__.strip().splitlines()[-2])
        return 0
    since = Path(sys.argv[1]).stat().st_mtime
    found = [failure for path in result_files(since) for failure in failures(path)]
    if not found:
        return 0
    reports = Reports()
    print(f"== failed tests ({len(found)})")
    for name, details, report in found[:MAX_FAILURES]:
        print(f"{name} FAILED")
        for line in details:
            print(f"  {line}")
        for line in reports.lines(name, report) if report else []:
            print(f"  | {line}")
    if len(found) > MAX_FAILURES:
        print(f"… {len(found) - MAX_FAILURES} more failed tests not shown")
    return 0


if __name__ == "__main__":
    sys.exit(main())
