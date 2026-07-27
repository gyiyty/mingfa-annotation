import json
import re
from pathlib import Path

import pdfplumber

from build_document import TOC_ENTRIES


ROOT = Path(__file__).resolve().parents[1]
PDF = ROOT / "docs" / "qa" / "toc-source" / "法律条文标注系统设计与实现.pdf"
OUTPUT = ROOT / "docs" / "qa" / "toc-pages.json"


def normalize(value: str) -> str:
    return re.sub(r"\s+", "", value or "")


def main() -> None:
    with pdfplumber.open(PDF) as pdf:
        pages = [(index + 1, normalize(page.extract_text() or "")) for index, page in enumerate(pdf.pages)]
    result = {}
    missing = []
    for _, title in TOC_ENTRIES:
        needle = normalize(title)
        found = next((number for number, text in pages if number >= 6 and needle in text), None)
        if found is None:
            missing.append(title)
        else:
            result[title] = found
    if missing:
        raise RuntimeError(f"以下目录项未定位：{missing}")
    OUTPUT.parent.mkdir(parents=True, exist_ok=True)
    OUTPUT.write_text(json.dumps(result, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    print(json.dumps(result, ensure_ascii=False, indent=2))


if __name__ == "__main__":
    main()
