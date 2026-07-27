from pathlib import Path

import pdfplumber
from docx import Document


ROOT = Path(__file__).resolve().parents[1]


def extract_docx(path: Path) -> str:
    doc = Document(path)
    lines = [p.text.strip() for p in doc.paragraphs if p.text.strip()]
    for table in doc.tables:
        for row in table.rows:
            values = [cell.text.strip().replace("\n", " / ") for cell in row.cells]
            if any(values):
                lines.append(" | ".join(values))
    return "\n".join(lines)


def extract_pdf(path: Path) -> str:
    pages = []
    with pdfplumber.open(path) as pdf:
        for index, page in enumerate(pdf.pages, start=1):
            pages.append(f"\n--- 第 {index} 页 ---\n{page.extract_text() or ''}")
    return "".join(pages)


def main() -> None:
    requirements = ROOT / "软件设计实践_2026的考核要求.docx"
    topic_candidates = sorted(ROOT.glob("*选题.pdf"))
    if not topic_candidates:
        raise FileNotFoundError("未找到选题 PDF")
    print("=== 考核要求 ===")
    print(extract_docx(requirements))
    print("\n=== 选题文件 ===")
    print(extract_pdf(topic_candidates[0]))


if __name__ == "__main__":
    main()
