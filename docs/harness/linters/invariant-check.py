#!/usr/bin/env python3
"""Report the availability of automated SmartInspect invariant checks."""
from pathlib import Path

ROOT = Path(__file__).resolve().parents[3]


def main() -> int:
    print(f"{ROOT.name}: 暂无可自动执行的检查规则，请按 docs/harness/index.md 人工核对。")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
