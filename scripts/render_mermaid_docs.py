#!/usr/bin/env python3
from __future__ import annotations

import argparse
import re
import shutil
import subprocess
import sys
import tempfile
from pathlib import Path


MERMAID_BLOCK_RE = re.compile(r"```mermaid\s*\n(.*?)\n```", re.DOTALL)
HEADING_RE = re.compile(r"^(#{1,6})\s+(.*)$")


def find_heading_title(text: str, block_start: int) -> str:
    heading = "Mermaid 图"
    for line in text[:block_start].splitlines():
        matched = HEADING_RE.match(line.strip())
        if matched:
            heading = matched.group(2).strip()
    return heading


def render_mermaid(mermaid_code: str, output_path: Path, cli: str) -> None:
    with tempfile.NamedTemporaryFile("w", suffix=".mmd", delete=False, encoding="utf-8") as tmp:
        tmp.write(mermaid_code)
        tmp_path = Path(tmp.name)
    try:
        subprocess.run(
            [
                cli,
                "--yes",
                "@mermaid-js/mermaid-cli",
                "-i",
                str(tmp_path),
                "-o",
                str(output_path),
                "-b",
                "transparent",
            ],
            check=True,
            stdout=subprocess.PIPE,
            stderr=subprocess.PIPE,
            text=True,
        )
    except subprocess.CalledProcessError as exc:
        sys.stderr.write(exc.stdout)
        sys.stderr.write(exc.stderr)
        raise
    finally:
        tmp_path.unlink(missing_ok=True)


def transform_markdown(markdown_path: Path, cli: str) -> int:
    original = markdown_path.read_text(encoding="utf-8")
    matches = list(MERMAID_BLOCK_RE.finditer(original))
    if not matches:
        return 0

    assets_dir = markdown_path.with_name(f"{markdown_path.stem}_assets")
    if assets_dir.exists():
        shutil.rmtree(assets_dir)
    assets_dir.mkdir(parents=True, exist_ok=True)

    pieces = []
    cursor = 0
    for index, match in enumerate(matches, start=1):
        mermaid_code = match.group(1).rstrip() + "\n"
        title = find_heading_title(original, match.start())
        image_name = f"diagram_{index:02d}.svg"
        image_path = assets_dir / image_name
        render_mermaid(mermaid_code, image_path, cli)

        relative_path = assets_dir.name + "/" + image_name
        replacement = f"![{title}]({relative_path})"

        pieces.append(original[cursor:match.start()])
        pieces.append(replacement)
        cursor = match.end()

    pieces.append(original[cursor:])
    markdown_path.write_text("".join(pieces), encoding="utf-8")
    return len(matches)


def main() -> int:
    parser = argparse.ArgumentParser(description="Render Mermaid fences in markdown files into SVG images.")
    parser.add_argument("target", type=Path, help="Directory containing markdown files")
    parser.add_argument("--cli", default="npx", help="Command used to invoke Mermaid CLI")
    args = parser.parse_args()

    markdown_files = sorted(args.target.rglob("*.md"))
    total = 0
    for markdown_path in markdown_files:
        count = transform_markdown(markdown_path, args.cli)
        if count:
            print(f"{markdown_path}: rendered {count} diagrams")
            total += count

    print(f"total diagrams rendered: {total}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
