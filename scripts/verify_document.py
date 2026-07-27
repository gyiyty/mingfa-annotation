import json
import re
import zipfile
from pathlib import Path

import pdfplumber
from docx import Document
from PIL import Image, ImageChops, ImageOps, ImageStat

from build_document import TOC_ENTRIES


ROOT = Path(__file__).resolve().parents[1]
DOCX = ROOT / "docs" / "法律条文标注系统设计与实现.docx"
PDF = ROOT / "docs" / "qa" / "final-verified" / "法律条文标注系统设计与实现.pdf"
PAGES = ROOT / "docs" / "qa" / "final-verified"
TOC_MAP = ROOT / "docs" / "qa" / "toc-pages.json"


def normalize(value: str) -> str:
    return re.sub(r"\s+", "", value or "")


def contact_sheets(page_paths):
    thumb_width, thumb_height = 300, 424
    for sheet_index in range(0, len(page_paths), 12):
        subset = page_paths[sheet_index:sheet_index + 12]
        sheet = Image.new("RGB", (thumb_width * 4, (thumb_height + 28) * 3), "#D7DDE2")
        for index, path in enumerate(subset):
            image = Image.open(path).convert("RGB")
            image.thumbnail((thumb_width - 12, thumb_height - 12))
            x = (index % 4) * thumb_width + (thumb_width - image.width) // 2
            y = (index // 4) * (thumb_height + 28) + 8
            sheet.paste(image, (x, y))
            label_y = (index // 4) * (thumb_height + 28) + thumb_height
            label = Image.new("RGB", (thumb_width, 25), "#FFFFFF")
            # Use an ASCII label so this script is independent from local fonts.
            from PIL import ImageDraw
            ImageDraw.Draw(label).text((8, 5), f"page {sheet_index + index + 1:02d}", fill="#17212B")
            sheet.paste(label, ((index % 4) * thumb_width, label_y))
        sheet.save(PAGES / f"contact-sheet-{sheet_index // 12 + 1}.png", optimize=True)


def main():
    assert DOCX.exists() and PDF.exists()
    doc = Document(DOCX)
    paragraph_text = [p.text for p in doc.paragraphs]
    table_text = [cell.text for table in doc.tables for row in table.rows for cell in row.cells]
    all_text = "\n".join(paragraph_text + table_text)
    forbidden = ["Error! Reference source not found", "Error! No table of contents", "错误！未找到引用源", "[[TOC]]"]
    assert not any(value in all_text for value in forbidden), "存在失效域或占位标记"
    assert all_text.count("【待填写】") == 3, "封面占位符数量异常"

    headings = [p.text.strip() for p in doc.paragraphs if p.style and p.style.name in {"Heading 1", "Heading 2"}]
    expected = [title for _, title in TOC_ENTRIES]
    assert headings == expected, f"标题序列异常：{len(headings)} != {len(expected)}"
    assert len(doc.inline_shapes) == 10, f"内嵌图片数量异常：{len(doc.inline_shapes)}"
    assert len(doc.tables) >= 24, f"表格数量过少：{len(doc.tables)}"

    with zipfile.ZipFile(DOCX) as archive:
        document_xml = archive.read("word/document.xml").decode("utf-8")
        footer_xml = "".join(
            archive.read(name).decode("utf-8") for name in archive.namelist() if name.startswith("word/footer") and name.endswith(".xml")
        )
    assert "PAGEREF" not in document_xml and "Error!" not in document_xml
    assert "PAGE" in footer_xml, "页码域缺失"

    page_paths = sorted(PAGES.glob("page-*.png"))
    with pdfplumber.open(PDF) as pdf:
        assert len(pdf.pages) == len(page_paths) == 46, "PDF/PNG 页数不一致"
        page_texts = [normalize(page.extract_text() or "") for page in pdf.pages]
        for page in pdf.pages:
            assert abs(float(page.width) - 595.304) < 1 and abs(float(page.height) - 841.89) < 1, "非 A4 页面"

    toc = json.loads(TOC_MAP.read_text(encoding="utf-8"))
    for _, title in TOC_ENTRIES:
        actual = next((index + 1 for index, text in enumerate(page_texts) if index + 1 >= 6 and normalize(title) in text), None)
        assert actual == toc[title], f"目录页码变化：{title} expected={toc[title]} actual={actual}"

    ink_ratios = []
    for page_path in page_paths:
        image = Image.open(page_path).convert("L")
        # Count pixels meaningfully darker than white; headers/footers alone are not enough for a valid page.
        histogram = image.histogram()
        dark = sum(histogram[:245])
        ratio = dark / (image.width * image.height)
        ink_ratios.append(ratio)
    assert min(ink_ratios) > 0.006, f"疑似空白页：{ink_ratios.index(min(ink_ratios)) + 1}, ratio={min(ink_ratios):.4f}"

    contact_sheets(page_paths)
    result = {
        "pages": len(page_paths),
        "headings": len(headings),
        "tables": len(doc.tables),
        "images": len(doc.inline_shapes),
        "minInkRatio": round(min(ink_ratios), 4),
        "placeholders": all_text.count("【待填写】"),
        "tocEntriesVerified": len(TOC_ENTRIES),
        "status": "PASS",
    }
    (PAGES / "verification.json").write_text(json.dumps(result, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    print(json.dumps(result, ensure_ascii=False, indent=2))


if __name__ == "__main__":
    main()
