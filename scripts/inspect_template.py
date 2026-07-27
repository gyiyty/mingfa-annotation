from __future__ import annotations

import json
import sys
from pathlib import Path

from docx import Document


def length_value(value, unit: str):
    return getattr(value, unit) if value is not None else None


document = Document(Path(sys.argv[1]))
style_names = ["毕设章标题", "毕设一级节标题", "毕设二级节标题", "毕设_正文", "毕设_图注", "毕设_表题", "参考文献"]
styles = []
for name in style_names:
    style = document.styles[name]
    paragraph = style.paragraph_format
    styles.append(
        {
            "name": name,
            "styleId": style.style_id,
            "font": style.font.name,
            "sizePt": length_value(style.font.size, "pt"),
            "bold": style.font.bold,
            "alignment": str(paragraph.alignment),
            "firstLineCm": length_value(paragraph.first_line_indent, "cm"),
            "spaceAfterPt": length_value(paragraph.space_after, "pt"),
        }
    )

print(
    json.dumps(
        {
            "paragraphs": len(document.paragraphs),
            "tables": len(document.tables),
            "sections": len(document.sections),
            "styles": styles,
        },
        ensure_ascii=False,
        indent=2,
    )
)
