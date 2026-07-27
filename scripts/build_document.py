from __future__ import annotations

import json
import shutil
from pathlib import Path

from docx import Document
from docx.enum.section import WD_SECTION
from docx.enum.style import WD_STYLE_TYPE
from docx.enum.table import WD_CELL_VERTICAL_ALIGNMENT, WD_TABLE_ALIGNMENT
from docx.enum.text import WD_ALIGN_PARAGRAPH, WD_BREAK, WD_LINE_SPACING, WD_TAB_ALIGNMENT, WD_TAB_LEADER
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Cm, Inches, Pt, RGBColor


ROOT = Path(__file__).resolve().parents[1]
TEMPLATE = ROOT / "软件设计文档格式模板.docx"
OUTPUT = ROOT / "docs" / "法律条文标注系统设计与实现.docx"
WORKING = ROOT / "docs" / "generated" / "法律条文标注系统设计与实现-working.docx"
TOC_MAP = ROOT / "docs" / "qa" / "toc-pages.json"
DIAGRAMS = ROOT / "docs" / "assets" / "diagrams"
SCREENSHOTS = ROOT / "docs" / "assets" / "screenshots"

BLUE = "2563A6"
TEAL = "168079"
GOLD = "C58A19"
INK = "17212B"
LIGHT = "E8EEF3"
BODY_STYLE = "毕设_正文"
CAPTION_STYLE = "毕设_图注"
TABLE_TITLE_STYLE = "毕设_表题"

TOC_ENTRIES = [
    (1, "第1章 引言"), (2, "1.1 项目背景"), (2, "1.2 选题依据与目标"), (2, "1.3 工作范围与团队分工"),
    (2, "1.4 文档组织"),
    (1, "第2章 相关技术"), (2, "2.1 后端与数据技术"), (2, "2.2 前端与可视化技术"),
    (2, "2.3 工程化与测试技术"), (2, "2.4 技术选型权衡"),
    (1, "第3章 需求分析"), (2, "3.1 业务边界与角色"), (2, "3.2 业务流程与状态规则"),
    (2, "3.3 功能需求"), (2, "3.4 非功能需求"), (2, "3.5 安全需求"),
    (2, "3.6 验收准则"),
    (1, "第4章 系统设计"), (2, "4.1 总体架构"), (2, "4.2 模块设计"),
    (2, "4.3 数据与索引设计"), (2, "4.4 接口设计"), (2, "4.5 状态与并发设计"),
    (2, "4.6 安全设计"), (2, "4.7 部署设计"),
    (1, "第5章 系统实现"), (2, "5.1 开发环境与目录"), (2, "5.2 身份认证与权限实现"),
    (2, "5.3 法律与检索实现"), (2, "5.4 模板、任务与标注实现"), (2, "5.5 审核、导出与审计实现"),
    (2, "5.6 前端工作台实现"), (2, "5.7 容器化与配置实现"), (2, "5.8 界面实现效果"),
    (1, "第6章 软件测试"), (2, "6.1 测试环境与策略"), (2, "6.2 功能与接口测试"),
    (2, "6.3 权限与安全测试"), (2, "6.4 自动化与覆盖率"), (2, "6.5 性能测试"),
    (2, "6.6 兼容性与界面测试"), (2, "6.7 缺陷处理与回归"),
    (1, "第7章 总结与展望"), (2, "7.1 项目总结"), (2, "7.2 局限与展望"),
    (1, "参考文献"), (1, "附录A 需求追踪矩阵"), (1, "附录B REST API 清单"),
    (1, "附录C 部署与演示说明"), (2, "C.1 首次启动"), (2, "C.2 推荐演示顺序"),
    (2, "C.3 常用验证命令"), (1, "附录D 项目分工与交付证据"),
]


def east_asia(run, name="宋体", latin="Times New Roman"):
    run.font.name = latin
    run._element.get_or_add_rPr().rFonts.set(qn("w:eastAsia"), name)


def set_cell_shading(cell, fill):
    tc_pr = cell._tc.get_or_add_tcPr()
    shading = tc_pr.find(qn("w:shd"))
    if shading is None:
        shading = OxmlElement("w:shd")
        tc_pr.append(shading)
    shading.set(qn("w:fill"), fill)


def set_cell_text(cell, text, bold=False, color=INK, size=9.5, align=WD_ALIGN_PARAGRAPH.LEFT):
    cell.text = ""
    p = cell.paragraphs[0]
    p.alignment = align
    p.paragraph_format.space_after = Pt(0)
    p.paragraph_format.line_spacing = 1.15
    run = p.add_run(str(text))
    run.bold = bold
    run.font.size = Pt(size)
    run.font.color.rgb = RGBColor.from_string(color)
    east_asia(run, "微软雅黑")
    cell.vertical_alignment = WD_CELL_VERTICAL_ALIGNMENT.CENTER


def set_repeat_table_header(row):
    tr_pr = row._tr.get_or_add_trPr()
    repeat = OxmlElement("w:tblHeader")
    repeat.set(qn("w:val"), "true")
    tr_pr.append(repeat)


def add_table(doc, headers, rows, caption=None, font_size=9.0):
    if caption:
        p = doc.add_paragraph(style=TABLE_TITLE_STYLE if TABLE_TITLE_STYLE in [s.name for s in doc.styles] else None)
        p.alignment = WD_ALIGN_PARAGRAPH.CENTER
        r = p.add_run(caption)
        r.font.size = Pt(10.5)
        r.bold = True
        east_asia(r, "宋体")
    table = doc.add_table(rows=1, cols=len(headers))
    table.alignment = WD_TABLE_ALIGNMENT.CENTER
    table.style = "Table Grid"
    table.autofit = True
    for index, header in enumerate(headers):
        set_cell_shading(table.rows[0].cells[index], BLUE)
        set_cell_text(table.rows[0].cells[index], header, bold=True, color="FFFFFF", size=font_size,
                      align=WD_ALIGN_PARAGRAPH.CENTER)
    set_repeat_table_header(table.rows[0])
    for row_index, row in enumerate(rows):
        cells = table.add_row().cells
        for index, value in enumerate(row):
            if row_index % 2:
                set_cell_shading(cells[index], "F5F7F9")
            set_cell_text(cells[index], value, size=font_size,
                          align=WD_ALIGN_PARAGRAPH.CENTER if index == 0 else WD_ALIGN_PARAGRAPH.LEFT)
    doc.add_paragraph().paragraph_format.space_after = Pt(0)
    return table


def add_body(doc, text, bold_prefix=None):
    style = BODY_STYLE if BODY_STYLE in [s.name for s in doc.styles] else "Normal"
    p = doc.add_paragraph(style=style)
    p.alignment = WD_ALIGN_PARAGRAPH.JUSTIFY
    p.paragraph_format.first_line_indent = Cm(0.74)
    p.paragraph_format.line_spacing_rule = WD_LINE_SPACING.ONE_POINT_FIVE
    p.paragraph_format.space_after = Pt(0)
    if bold_prefix and text.startswith(bold_prefix):
        first = p.add_run(bold_prefix)
        first.bold = True
        east_asia(first)
        rest = p.add_run(text[len(bold_prefix):])
        east_asia(rest)
    else:
        run = p.add_run(text)
        east_asia(run)
    for run in p.runs:
        run.font.size = Pt(11.5)
        run.font.color.rgb = RGBColor.from_string(INK)
    return p


def add_bullets(doc, items):
    for item in items:
        p = doc.add_paragraph(style="List Bullet")
        p.paragraph_format.left_indent = Cm(0.74)
        p.paragraph_format.first_line_indent = Cm(-0.37)
        p.paragraph_format.space_after = Pt(2)
        p.paragraph_format.line_spacing = 1.3
        r = p.add_run(f"• {item}")
        r.font.size = Pt(11)
        east_asia(r)


def add_code(doc, code, caption=None):
    if caption:
        p = doc.add_paragraph()
        p.alignment = WD_ALIGN_PARAGRAPH.CENTER
        r = p.add_run(caption)
        r.bold = True
        r.font.size = Pt(10)
        east_asia(r)
    table = doc.add_table(rows=1, cols=1)
    table.style = "Table Grid"
    set_cell_shading(table.cell(0, 0), "F2F4F6")
    cell = table.cell(0, 0)
    cell.text = ""
    p = cell.paragraphs[0]
    p.paragraph_format.left_indent = Cm(0.15)
    p.paragraph_format.space_before = Pt(4)
    p.paragraph_format.space_after = Pt(4)
    r = p.add_run(code)
    r.font.name = "Consolas"
    r.font.size = Pt(8.5)
    r.font.color.rgb = RGBColor.from_string(INK)
    return table


def add_figure(doc, path, caption, width=5.65):
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.paragraph_format.space_before = Pt(3)
    p.paragraph_format.space_after = Pt(2)
    run = p.add_run()
    run.add_picture(str(path), width=Inches(width))
    cap = doc.add_paragraph(style=CAPTION_STYLE if CAPTION_STYLE in [s.name for s in doc.styles] else None)
    cap.alignment = WD_ALIGN_PARAGRAPH.CENTER
    cap.paragraph_format.space_after = Pt(6)
    cr = cap.add_run(caption)
    cr.font.size = Pt(10.5)
    east_asia(cr)


def add_heading(doc, text, level):
    p = doc.add_heading(text, level=level)
    p.paragraph_format.keep_with_next = True
    p.paragraph_format.widow_control = True
    return p


def add_page_number(paragraph):
    run = paragraph.add_run()
    begin = OxmlElement("w:fldChar")
    begin.set(qn("w:fldCharType"), "begin")
    instr = OxmlElement("w:instrText")
    instr.set(qn("xml:space"), "preserve")
    instr.text = " PAGE "
    separate = OxmlElement("w:fldChar")
    separate.set(qn("w:fldCharType"), "separate")
    text = OxmlElement("w:t")
    text.text = "1"
    end = OxmlElement("w:fldChar")
    end.set(qn("w:fldCharType"), "end")
    for node in (begin, instr, separate, text, end):
        run._r.append(node)


def configure_styles(doc):
    normal = doc.styles["Normal"]
    normal.font.name = "Times New Roman"
    normal.font.size = Pt(11.5)
    normal._element.rPr.rFonts.set(qn("w:eastAsia"), "宋体")
    normal.paragraph_format.line_spacing = 1.5

    specs = {
        "Heading 1": (16, WD_ALIGN_PARAGRAPH.CENTER, "黑体", True),
        "Heading 2": (14, WD_ALIGN_PARAGRAPH.LEFT, "黑体", False),
        "Heading 3": (12.5, WD_ALIGN_PARAGRAPH.LEFT, "黑体", False),
    }
    for name, (size, align, east_font, page_break) in specs.items():
        style = doc.styles[name]
        style.font.name = "Times New Roman"
        style.font.size = Pt(size)
        style.font.bold = True
        style.font.color.rgb = RGBColor.from_string(INK)
        style._element.rPr.rFonts.set(qn("w:eastAsia"), east_font)
        style.paragraph_format.alignment = align
        style.paragraph_format.space_before = Pt(10 if name != "Heading 1" else 0)
        style.paragraph_format.space_after = Pt(8)
        style.paragraph_format.keep_with_next = True
        style.paragraph_format.page_break_before = page_break

    if "Code Block" not in [s.name for s in doc.styles]:
        style = doc.styles.add_style("Code Block", WD_STYLE_TYPE.PARAGRAPH)
        style.font.name = "Consolas"
        style.font.size = Pt(8.5)
    if "List Bullet" not in [s.name for s in doc.styles]:
        style = doc.styles.add_style("List Bullet", WD_STYLE_TYPE.PARAGRAPH)
        style.font.name = "Times New Roman"
        style.font.size = Pt(11)
        style._element.get_or_add_rPr().rFonts.set(qn("w:eastAsia"), "宋体")


def clear_document(doc):
    body = doc._body._element
    for child in list(body):
        if child.tag != qn("w:sectPr"):
            body.remove(child)


def configure_page(doc):
    section = doc.sections[0]
    section.page_width = Cm(21)
    section.page_height = Cm(29.7)
    section.top_margin = Cm(2.54)
    section.bottom_margin = Cm(2.54)
    section.left_margin = Cm(3.18)
    section.right_margin = Cm(3.18)
    section.header_distance = Cm(1.4)
    section.footer_distance = Cm(1.4)
    section.different_first_page_header_footer = True

    for header in (section.header, section.first_page_header):
        header.is_linked_to_previous = False
        header.paragraphs[0].clear()
    header = section.header.paragraphs[0]
    header.alignment = WD_ALIGN_PARAGRAPH.CENTER
    hr = header.add_run("明法智标 · 法律条文标注系统")
    hr.font.size = Pt(9)
    hr.font.color.rgb = RGBColor.from_string("64717D")
    east_asia(hr, "微软雅黑")
    p_pr = header._p.get_or_add_pPr()
    borders = OxmlElement("w:pBdr")
    bottom = OxmlElement("w:bottom")
    bottom.set(qn("w:val"), "single")
    bottom.set(qn("w:sz"), "4")
    bottom.set(qn("w:space"), "2")
    bottom.set(qn("w:color"), "A8B2BC")
    borders.append(bottom)
    p_pr.append(borders)

    for footer in (section.footer, section.first_page_footer):
        footer.is_linked_to_previous = False
        footer.paragraphs[0].clear()
    footer = section.footer.paragraphs[0]
    footer.alignment = WD_ALIGN_PARAGRAPH.CENTER
    add_page_number(footer)


def add_cover(doc):
    p = doc.add_paragraph()
    p.paragraph_format.space_after = Pt(14)
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    r = p.add_run("软件设计实践")
    r.bold = True
    r.font.size = Pt(22)
    r.font.color.rgb = RGBColor.from_string(BLUE)
    east_asia(r, "微软雅黑")

    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.paragraph_format.space_before = Pt(12)
    p.paragraph_format.space_after = Pt(12)
    r = p.add_run("法律条文标注系统")
    r.bold = True
    r.font.size = Pt(30)
    r.font.color.rgb = RGBColor.from_string(INK)
    east_asia(r, "微软雅黑")

    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    r = p.add_run("设 计 与 实 现")
    r.font.size = Pt(18)
    r.font.color.rgb = RGBColor.from_string(TEAL)
    east_asia(r, "微软雅黑")

    accent = doc.add_table(rows=1, cols=1)
    accent.alignment = WD_TABLE_ALIGNMENT.CENTER
    accent.cell(0, 0).width = Inches(4.8)
    set_cell_shading(accent.cell(0, 0), BLUE)
    set_cell_text(accent.cell(0, 0), "明法智标队  |  逐条明法意，协作铸可信", color="FFFFFF", bold=True,
                  size=11, align=WD_ALIGN_PARAGRAPH.CENTER)

    doc.add_paragraph().paragraph_format.space_after = Pt(12)
    info = add_table(doc, ["项目", "内容"], [
        ("组长", "杨鹏程"), ("组员", "陶盛"), ("学号", "【待填写】"), ("专业班级", "【待填写】"),
        ("指导教师", "【待填写】"), ("完成日期", "2026 年 7 月"),
    ], font_size=11)
    info.rows[0]._element.getparent().remove(info.rows[0]._element)
    for row in info.rows:
        row.cells[0].width = Inches(1.5)
        set_cell_shading(row.cells[0], LIGHT)
        set_cell_text(row.cells[0], row.cells[0].text, bold=True, size=11, align=WD_ALIGN_PARAGRAPH.CENTER)
        set_cell_text(row.cells[1], row.cells[1].text, size=11, align=WD_ALIGN_PARAGRAPH.CENTER)
    doc.add_paragraph().paragraph_format.space_after = Pt(4)
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    r = p.add_run("课程综合软件设计文档")
    r.font.size = Pt(12)
    r.font.color.rgb = RGBColor.from_string("64717D")
    east_asia(r, "微软雅黑")
    doc.add_page_break()


def add_abstracts(doc):
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    r = p.add_run("摘  要")
    r.bold = True
    r.font.size = Pt(18)
    east_asia(r, "黑体")
    add_body(doc, "针对法律条文数量大、字段口径易变化、多人协作难追溯等问题，本文设计并实现了面向管理员和标注人员的在线法律条文标注系统。系统以 MongoDB 8.0 为唯一事实来源，以 Elasticsearch 8.18 和 SmartCN 构建派生中文全文索引，支持法律与条文管理、TXT/JSON 导入预览、动态模板版本、任务分配、文档级与条文级标注、自动保存、审核退回、结果导出、统计面板和审计日志。")
    add_body(doc, "后端基于 Java 21、Spring Boot 3.5 和 Spring Security，前端基于 Vue 3、TypeScript 与 Element Plus，并通过 Docker Compose 一键部署。系统采用服务端会话、CSRF、最小权限 RBAC、任务归属校验、BCrypt、登录锁定、限流、输入校验、审计和乐观锁，把安全贯穿四个开发阶段。后端 19 项、前端 5 项、端到端 4 项及 API 冒烟 9 项测试全部通过，关键代码行覆盖率 98.8%；10,000 条条文、20 并发下，检索与普通 API 的 P95 分别为 117.15 ms 和 86.73 ms。系统实现了任务分配、标注、提交、审核、退回修订和通过的完整闭环。")
    p = doc.add_paragraph()
    p.paragraph_format.space_before = Pt(12)
    r = p.add_run("关键词：")
    r.bold = True
    east_asia(r, "黑体")
    r = p.add_run("法律条文标注；MongoDB；全文检索；Spring Security；RBAC；软件测试")
    east_asia(r)
    p.add_run().add_break(WD_BREAK.PAGE)

    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    r = p.add_run("ABSTRACT")
    r.bold = True
    r.font.size = Pt(18)
    r.font.name = "Times New Roman"
    english = [
        "This document presents the design and implementation of an online legal-article annotation system for administrators and annotators. MongoDB 8.0 is the single source of truth, while Elasticsearch 8.18 with SmartCN provides a derived Chinese full-text index. The system supports legal document management, import preview, versioned annotation schemas, task assignment, document-level and article-level annotation, autosave, review and rejection, export, dashboards, and audit trails.",
        "The application uses a separated frontend and backend architecture. The backend is built with Java 21, Spring Boot 3.5, and Spring Security; the frontend uses Vue 3, TypeScript, and Element Plus. Security is treated as a lifecycle concern through server-side sessions, CSRF protection, least-privilege RBAC, ownership checks, BCrypt, account lockout, rate limiting, validation, audit events, and optimistic locking. STRIDE links threats to controls and verification evidence.",
        "All 19 JUnit tests, 5 Vitest tests, 4 Playwright scenarios, and 9 API smoke checks passed. Critical authentication and security code achieved 98.8% line coverage. With 10,000 indexed articles and 20 concurrent users, the measured P95 latency was 117.15 ms for full-text search and 86.73 ms for an ordinary API. The resulting system provides a complete, reproducible annotation and review workflow suitable for the course assessment.",
    ]
    for text in english:
        p = doc.add_paragraph()
        p.alignment = WD_ALIGN_PARAGRAPH.JUSTIFY
        p.paragraph_format.first_line_indent = Cm(0.74)
        p.paragraph_format.line_spacing = 1.5
        r = p.add_run(text)
        r.font.name = "Times New Roman"
        r.font.size = Pt(11.5)
    p = doc.add_paragraph()
    p.paragraph_format.space_before = Pt(12)
    r = p.add_run("Keywords: ")
    r.bold = True
    r.font.name = "Times New Roman"
    r = p.add_run("legal annotation; MongoDB; full-text search; Spring Security; RBAC; software testing")
    r.font.name = "Times New Roman"
    doc.add_page_break()


def add_toc(doc):
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    r = p.add_run("目  录")
    r.bold = True
    r.font.size = Pt(18)
    east_asia(r, "黑体")
    pages = json.loads(TOC_MAP.read_text(encoding="utf-8")) if TOC_MAP.exists() else {}
    for level, title in TOC_ENTRIES:
        p = doc.add_paragraph()
        p.paragraph_format.left_indent = Cm((level - 1) * 0.7)
        p.paragraph_format.space_after = Pt(2)
        p.paragraph_format.line_spacing = 1.1
        p.paragraph_format.tab_stops.add_tab_stop(Inches(5.65), WD_TAB_ALIGNMENT.RIGHT, WD_TAB_LEADER.DOTS)
        r = p.add_run(f"{title}\t{pages.get(title, '…')}")
        r.bold = level == 1
        r.font.size = Pt(10.5 if level == 1 else 10)
        east_asia(r, "黑体" if level == 1 else "宋体")
    doc.add_page_break()


def chapter_1(doc):
    add_heading(doc, "第1章 引言", 1)
    add_heading(doc, "1.1 项目背景", 2)
    add_body(doc, "法规数字化业务不仅需要存储标题、发布机关和正文，还需要把自然语言条文转换为结构化、可审核的数据。传统表格或离线文档方式存在字段口径不一致、多人版本冲突、审核意见散落和难以追责等问题。法律文本又具有篇幅长、层级多、术语严谨的特点，要求系统同时具备全文定位、逐条操作、实时保存和严格权限边界。")
    add_body(doc, "本项目以课程给定的“法律条文标注系统”为对象，围绕两人团队能够完成且可以稳定演示的范围，构建管理员治理与标注员生产协作两条主线。管理员维护人员、法律、字段模板和任务，标注员领取分配任务并完成标注，随后进入审核、退回修订或通过。系统不是简单的增删改查集合，而是带版本、状态约束、安全控制和可追踪证据的业务闭环。")
    add_heading(doc, "1.2 选题依据与目标", 2)
    add_body(doc, "选题文件规定数据库采用 MongoDB，角色为管理员和标注人员；管理员需要实现人员管理、法律条文管理与全文搜索、任务分配审核、标注字段管理和结果导出；标注人员需要实现任务查看提交、整体及逐条标注和全文搜索。题目难度为二星，适合 2～3 人，与本组两人规模匹配。")
    add_body(doc, "考核要求将需求分析、软件设计、软件实现和软件测试分别赋予 20%、30%、30% 和 20% 权重，90～100 分档特别强调文档结构完整、安全因素全面、程序稳定运行，以及测试环境、用例、结果和问题处理齐全。因此项目目标被量化为：一键启动成功；双角色闭环可演示；需求可追踪到设计、代码和测试；关键安全代码覆盖率不低于 80%；10,000 条条文和 20 并发下检索 P95 不超过 1 秒、普通 API P95 不超过 500 ms。")
    add_heading(doc, "1.3 工作范围与团队分工", 2)
    add_table(doc, ["范围", "首版纳入", "首版不纳入"], [
        ("业务", "人员、法律、条文、模板、任务、标注、审核、导出、统计、审计", "AI 自动标注、OCR、多租户"),
        ("终端", "响应式 Web 管理端与标注工作台", "原生移动端"),
        ("运行", "WSL2 单机 Docker Compose，可迁移到 Linux", "生产级高可用与跨地域容灾"),
        ("数据", "MongoDB 事实数据 + Elasticsearch 派生索引", "外部法规数据抓取"),
    ], "表1-1 项目范围", 9)
    add_body(doc, "杨鹏程负责项目管理、后端、安全、部署和文档整合；陶盛负责前端、标注工作台、测试自动化和界面证据。需求分析、数据建模和最终验收由两人共同完成。分工以主责明确、关键设计互审为原则，避免按技术栈完全割裂导致接口和测试脱节。")
    add_heading(doc, "1.4 文档组织", 2)
    add_body(doc, "本文第2章说明技术选型及其权衡；第3章给出角色、业务规则、功能/非功能/安全需求和验收准则；第4章描述架构、模块、数据、接口、状态、安全与部署设计；第5章对应源代码说明关键实现和界面；第6章记录测试环境、用例、实测结果、覆盖率、性能与缺陷回归；第7章总结成果与后续方向。附录提供需求追踪矩阵、API 清单、部署演示说明和团队交付证据。")


def chapter_2(doc):
    add_heading(doc, "第2章 相关技术", 1)
    add_heading(doc, "2.1 后端与数据技术", 2)
    add_body(doc, "后端使用 Java 21 和 Spring Boot 3.5.16。Spring MVC 提供 REST 接口，Spring Data MongoDB 封装事实数据访问，Spring Data Elasticsearch 对接派生检索索引，Validation 负责请求白名单校验，Actuator 提供容器健康检查，springdoc-openapi 生成接口规范。Java 21 作为长期支持版本写入容器镜像，避免开发机 Java 版本差异影响复现。")
    add_body(doc, "MongoDB 8.0.28 适合保存字段模板快照和动态标注值等半结构化数据，亦符合题目硬性要求。Elasticsearch 8.18.1 仅承担可重建的检索职责，安装官方 analysis-smartcn 插件处理中文标题、机关、条号和正文。主库与索引职责分离后，即使索引服务短暂不可用，业务写入仍可落入 MongoDB，并由持久化 SearchSyncJob 定时重试。")
    add_heading(doc, "2.2 前端与可视化技术", 2)
    add_body(doc, "前端采用 Vue 3 组合式 API 与 TypeScript，使用 Vite 构建、Pinia 管理认证状态、Vue Router 实现路由守卫、Element Plus 提供一致的管理控件、ECharts 绘制任务统计。组件按页面和业务职责组织，API 客户端统一发送 Cookie 与 CSRF 请求头，并对 401、403、409 和强制改密状态进行集中处理。")
    add_body(doc, "界面强调安静、紧凑和可重复操作：固定侧栏、清晰的状态标签、列表与工作台分层；标注工作台采用法律正文、动态字段、任务信息三列布局，移动端按单列重排。图标按钮配合工具提示，避免在有限宽度内堆叠文字。")
    add_heading(doc, "2.3 工程化与测试技术", 2)
    add_body(doc, "Docker 29.6.2 与 Compose 5.3.1 编排 MongoDB、Elasticsearch、Spring Boot 和 Nginx 四个服务；Maven Wrapper 固定后端构建入口。后端使用 JUnit 5、Mockito 和 JaCoCo，前端使用 Vitest，端到端测试使用 Playwright。API 冒烟脚本通过真实 Cookie 和 CSRF 流程验证匿名拒绝、首次改密、搜索和密码恢复。")
    add_heading(doc, "2.4 技术选型权衡", 2)
    add_table(doc, ["决策点", "采用方案", "备选方案", "取舍依据"], [
        ("认证", "服务端会话", "JWT/localStorage", "可立即失效、避免持久令牌暴露，适合管理系统"),
        ("全文检索", "Elasticsearch 派生索引", "Mongo 正则", "中文分词、相关度和扩展性更好；保留降级查询"),
        ("数据模型", "Mongo 文档 + 快照", "关系库 EAV", "动态字段自然，任务历史不受模板变更影响"),
        ("部署", "Compose 单机", "Kubernetes", "课程规模下复现性优先，复杂度可控"),
        ("UI", "Vue + Element Plus", "自建组件库", "稳定控件和可访问性基础，减少重复实现"),
    ], "表2-1 关键技术选型与权衡", 8.7)


def chapter_3(doc):
    add_heading(doc, "第3章 需求分析", 1)
    add_heading(doc, "3.1 业务边界与角色", 2)
    add_body(doc, "系统参与者仅包含管理员和标注员。管理员是数据治理与流程责任人，拥有用户、法律、模板、任务、审核、导出和审计权限；标注员只能检索法律并读取、修改分配给自己的任务。系统边界内不负责法律文本版权获取、OCR 或自动语义推断。")
    add_figure(doc, DIAGRAMS / "use-cases.png", "图3-1 角色与核心用例")
    add_heading(doc, "3.2 业务流程与状态规则", 2)
    add_body(doc, "管理员先维护法律和条文，再创建标注字段模板版本，并选择法律、模板和标注员生成任务。任务保存模板快照，后续模板升级不会改变既有任务。标注员首次保存后任务进入标注中，完成必填字段后提交。管理员可以审核通过或填写意见退回；退回任务进入修订后可再次提交。")
    add_bullets(doc, [
        "BR-01：任务状态只允许 ASSIGNED→IN_PROGRESS→SUBMITTED→APPROVED；退回路径为 SUBMITTED→REJECTED→IN_PROGRESS。",
        "BR-02：只有任务所有者可读取或写入标注；管理员可读取、审核和导出，但不得绕过状态策略修改标注。",
        "BR-03：提交前校验模板快照中的全部必填文档级和条文级字段。",
        "BR-04：自动保存必须携带 version；版本不一致返回 409，禁止静默覆盖。",
        "BR-05：MongoDB 是唯一事实来源；Elasticsearch 索引可重建，失败写入持久化重试任务。",
        "BR-06：删除采用软删除，审计事件和审核历史不可由业务用户删除。",
    ])
    add_heading(doc, "3.3 功能需求", 2)
    add_table(doc, ["编号", "角色", "需求描述", "优先级"], [
        ("FR-A01", "管理员", "查看和修改个人信息、修改密码", "必须"),
        ("FR-A02", "管理员", "标注员增删改查、启停与密码重置", "必须"),
        ("FR-A03", "管理员", "法律及逐条内容增删改查、软删除", "必须"),
        ("FR-A04", "管理员", "TXT/JSON 导入预览、校验和确认导入", "必须"),
        ("FR-A05", "管理员", "按关键词、法律条件全文检索并查看同步状态", "必须"),
        ("FR-A06", "管理员", "维护文档/条文级字段模板及版本", "必须"),
        ("FR-A07", "管理员", "按法律、模板、人员分配任务", "必须"),
        ("FR-A08", "管理员", "查看标注、审核通过或填写意见退回", "必须"),
        ("FR-A09", "管理员", "按任务导出 JSON/CSV 标注结果", "必须"),
        ("FR-A10", "管理员", "查看统计面板和审计日志", "应有"),
        ("FR-L01", "标注员", "个人信息和密码管理", "必须"),
        ("FR-L02", "标注员", "查看本人任务、状态和审核意见", "必须"),
        ("FR-L03", "标注员", "法律标题、机关、正文全文检索", "必须"),
        ("FR-L04", "标注员", "文档级与每条条文的动态字段标注", "必须"),
        ("FR-L05", "标注员", "自动保存、版本冲突提示和提交", "必须"),
        ("FR-L06", "标注员", "退回后按意见修订并再次提交", "必须"),
    ], "表3-1 功能需求清单", 8.2)
    add_heading(doc, "3.4 非功能需求", 2)
    add_table(doc, ["编号", "类别", "可度量要求"], [
        ("NFR-P01", "性能", "10,000 条条文、20 并发下全文检索 P95≤1 s"),
        ("NFR-P02", "性能", "同等并发下普通 API P95≤500 ms"),
        ("NFR-R01", "可靠性", "索引失败不丢事实数据，重试任务可观察"),
        ("NFR-U01", "易用性", "1366×768 桌面与 390×844 移动视口无横向溢出"),
        ("NFR-M01", "可维护性", "统一错误、OpenAPI、分层目录和自动测试"),
        ("NFR-D01", "可部署性", "Ubuntu 24.04 WSL2 中 compose up --build 一键启动"),
        ("NFR-C01", "兼容性", "当前 Chrome/Edge 内核，桌面与移动响应式布局"),
    ], "表3-2 非功能需求", 8.8)
    add_heading(doc, "3.5 安全需求", 2)
    add_table(doc, ["编号", "安全需求", "验收要点"], [
        ("SR-01", "认证与会话", "服务端会话；HttpOnly/SameSite；退出后失效"),
        ("SR-02", "CSRF 防护", "所有状态变更请求缺少/错误 token 时拒绝"),
        ("SR-03", "最小权限", "管理员/标注员 RBAC；任务归属防 IDOR"),
        ("SR-04", "密码安全", "BCrypt 12；5 次失败锁定 15 分钟；重置后强制改密"),
        ("SR-05", "抗滥用", "登录与导出限流；文件类型和大小限制"),
        ("SR-06", "输入与输出", "Validation 白名单；防 Mongo 操作符注入；前端转义"),
        ("SR-07", "并发完整性", "version 乐观锁；冲突返回 409"),
        ("SR-08", "可追责", "登录、写入、审核、导出记录操作者/时间/IP/traceId"),
        ("SR-09", "配置与传输", "密钥环境变量化；生产 HTTPS/Secure Cookie/CORS 白名单"),
        ("SR-10", "敏感信息", "日志脱敏；错误响应不泄露堆栈与内部配置"),
    ], "表3-3 安全需求", 8.4)
    add_heading(doc, "3.6 验收准则", 2)
    add_body(doc, "验收以可执行证据为准：首次克隆后能够通过单条 Compose 命令构建并启动四个服务；管理员可创建法律、模板、任务并审核导出；标注员可搜索、自动保存、提交和修订；OpenAPI 可访问；自动化测试全部通过；关键安全代码覆盖率达到门槛；性能结果保留原始 JSON；所有需求在附录A中具有设计、代码和测试映射。")


def chapter_4(doc):
    add_heading(doc, "第4章 系统设计", 1)
    add_heading(doc, "4.1 总体架构", 2)
    add_body(doc, "系统采用浏览器/前端/后端/数据服务四层结构。Nginx 提供 Vue 静态资源并反向代理 `/api/v1`；Spring Boot 承担鉴权、业务规则和审计；MongoDB 保存全部事实数据；Elasticsearch 是可删除重建的检索投影。该设计避免前端直接接触数据服务，也避免把检索可用性与业务写入强耦合。")
    add_figure(doc, DIAGRAMS / "architecture.png", "图4-1 系统总体架构")
    add_heading(doc, "4.2 模块设计", 2)
    add_table(doc, ["模块", "主要职责", "边界/依赖"], [
        ("认证与用户", "登录、改密、锁定、用户管理、个人信息", "SecurityContext、UserRepository"),
        ("法律与导入", "法律/条文 CRUD、TXT/JSON 预览导入", "MongoDB、SearchService"),
        ("全文检索", "SmartCN 查询、片段、条件筛选、降级与重试", "ES 派生索引、Mongo 回退"),
        ("模板版本", "7 种字段类型、作用域、必填、选项、版本", "任务创建时只读快照"),
        ("任务与标注", "分配、归属校验、动态值、自动保存、提交", "TaskStatePolicy、乐观锁"),
        ("审核与导出", "通过/退回、审核记录、CSV/JSON", "管理员权限、限流、审计"),
        ("审计与观测", "统一 traceId、业务事件、统计、健康检查", "AuditEvent、Actuator"),
    ], "表4-1 模块职责", 8.6)
    add_heading(doc, "4.3 数据与索引设计", 2)
    add_figure(doc, DIAGRAMS / "domain-model.png", "图4-2 核心领域模型")
    add_table(doc, ["集合/索引", "关键字段", "设计说明"], [
        ("users", "username, role, passwordHash, failedAttempts, lockedUntil", "用户名唯一；不返回密码摘要"),
        ("laws", "title, authority, status, keywords, deleted", "法律文档元数据，软删除"),
        ("articles", "lawId, orderIndex, content, searchStatus", "lawId+orderIndex 唯一复合索引"),
        ("annotation_schemas", "name, version, fields, active", "字段类型、作用域、必填与选项"),
        ("annotation_tasks", "lawId, assigneeId, status, schemaSnapshot", "分配时固化模板版本"),
        ("annotations", "taskId, articleId, values, version", "动态值与乐观锁版本"),
        ("reviews", "taskId, decision, comment, reviewer", "完整保留审核历史"),
        ("audit_events", "actor, action, target, ip, traceId", "追加式业务审计"),
        ("search_sync_jobs", "articleId, operation, attempts, nextRetryAt", "索引失败持久化补偿"),
        ("legal-articles", "lawTitle, authority, heading, content", "SmartCN 文本字段；lawId/条号为 keyword"),
    ], "表4-2 数据集合与检索索引", 8.0)
    add_body(doc, "所有核心 Mongo 文档统一包含 createdAt、updatedAt、version 和 deleted。时间由审计监听器维护；version 用于并发控制；deleted 使业务删除可审计、可恢复。动态标注值保存为字段键到值的映射，但写入前必须由模板快照校验字段存在性、类型和必填约束，禁止任意键绕过。")
    add_heading(doc, "4.4 接口设计", 2)
    add_body(doc, "REST 接口统一使用 `/api/v1`，资源名使用复数，读取使用 GET，创建使用 POST，整体替换/保存使用 PUT，删除使用 DELETE。分页响应包含 content、page、size、totalElements 和 totalPages；错误响应固定为 `{code,message,traceId,fieldErrors}`，既支持前端定位字段，又避免返回堆栈。完整清单见附录B。")
    add_table(doc, ["资源", "代表接口", "权限"], [
        ("auth", "GET /csrf；POST /login；POST /change-password", "公开取 token；登录后改密"),
        ("users", "GET/POST /users；POST /users/{id}/reset-password", "管理员"),
        ("laws", "CRUD /laws；/articles；/import/preview", "读取双角色，写入管理员"),
        ("search", "GET /search?q=&lawId=&page=&size=", "登录用户"),
        ("schemas", "GET/POST/DELETE /schemas", "读取双角色，写入管理员"),
        ("tasks", "任务、annotations、submit、reviews、review", "归属校验或管理员"),
        ("exports/audit", "GET /exports/tasks/{id}；/audit-events", "管理员"),
    ], "表4-3 REST 资源与权限", 8.4)
    add_heading(doc, "4.5 状态与并发设计", 2)
    add_figure(doc, DIAGRAMS / "task-state-machine.png", "图4-3 标注任务状态机")
    add_body(doc, "TaskStatePolicy 集中定义允许的状态迁移，控制器不能直接修改状态。自动保存读取客户端 version，Mongo 乐观锁只在版本匹配时更新；成功返回新版本，失败转换为 409 CONFLICT 和 traceId。这样并行标签页或网络重试不会覆盖较新的标注。")
    add_figure(doc, DIAGRAMS / "autosave-sequence.png", "图4-4 自动保存与冲突处理时序")
    add_heading(doc, "4.6 安全设计", 2)
    add_body(doc, "安全边界包括浏览器与 Nginx、Nginx 与后端、后端与数据服务三处。浏览器不保存 bearer token，JSESSIONID 通过 HttpOnly/SameSite Cookie 传递；可读的 XSRF-TOKEN 只用于双提交校验。授权同时采用方法级角色和服务层对象归属判断，避免只隐藏前端菜单造成越权。")
    add_figure(doc, DIAGRAMS / "stride.png", "图4-5 STRIDE 威胁与控制映射")
    add_table(doc, ["威胁", "攻击面", "设计控制", "验证"], [
        ("仿冒", "登录、重置密码", "BCrypt12、5次锁定、强制改密", "ST-01/04"),
        ("篡改", "状态变更、自动保存", "CSRF、Validation、version", "ST-02/07"),
        ("抵赖", "审核、导出", "审计事件、IP、traceId", "ST-08"),
        ("泄露", "任务ID、日志、Cookie", "归属校验、脱敏、HttpOnly", "ST-03/10"),
        ("拒绝服务", "登录、导出、上传", "限流、大小与类型限制", "ST-05/09"),
        ("权限提升", "管理接口、IDOR", "@PreAuthorize + 服务层校验", "ST-03/06"),
    ], "表4-4 STRIDE 设计追踪", 8.2)
    add_heading(doc, "4.7 部署设计", 2)
    add_figure(doc, DIAGRAMS / "deployment.png", "图4-6 Docker Compose 部署图")
    add_body(doc, "MongoDB 与 Elasticsearch 使用命名持久卷；数据服务端口仅绑定 127.0.0.1，后端端口不直接暴露，所有业务流量经 Nginx 进入。开发配置允许本地 HTTP；生产 profile 通过环境变量启用 Secure Cookie、HTTPS、可信代理和严格 CORS 白名单。容器健康检查决定依赖启动顺序，避免后端在数据服务未就绪时反复失败。")


def chapter_5(doc):
    add_heading(doc, "第5章 系统实现", 1)
    add_heading(doc, "5.1 开发环境与目录", 2)
    add_table(doc, ["类别", "版本/工具", "用途"], [
        ("操作系统", "Windows 11 + Ubuntu 24.04 WSL2", "开发与容器运行"),
        ("容器", "Docker 29.6.2 / Compose 5.3.1", "四服务编排"),
        ("后端", "Java 21 / Spring Boot 3.5.16 / Maven Wrapper", "REST 与业务服务"),
        ("数据", "MongoDB 8.0.28 / Elasticsearch 8.18.1", "事实存储与全文索引"),
        ("前端", "Vue 3 / TypeScript / Vite / Element Plus", "管理端与标注工作台"),
        ("测试", "JUnit 5 / JaCoCo / Vitest / Playwright", "单元、覆盖率与端到端"),
    ], "表5-1 开发与运行环境", 8.5)
    add_code(doc, "backend/     Spring Boot 服务、Maven Wrapper、单元测试\nfrontend/    Vue 应用、Vitest、Playwright、Nginx 配置\ninfra/       Mongo 初始化、Elasticsearch SmartCN 镜像、代理示例\ndocs/        截图、图表、测试原始结果、最终文档与 QA\nscripts/     冒烟、演示数据、性能、截图和文档生成脚本\ncompose.yaml 四服务及健康检查的一键编排", "代码5-1 仓库目录结构")
    add_heading(doc, "5.2 身份认证与权限实现", 2)
    add_body(doc, "AuthService 在登录时按用户名读取账户，先判断锁定期限，再使用 BCrypt 校验密码。失败计数达到 5 次时写入当前时间后 15 分钟；成功后清零计数并建立 SecurityContext。管理员重置密码时同时设置 mustChangePassword，过滤器只允许访问 CSRF、当前用户、改密和退出接口，其他请求返回 428。")
    add_code(doc, "if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {\n    registerFailure(user);\n    throw new UnauthorizedException(\"用户名或密码错误\");\n}\nSecurityContext context = securityContextHolderStrategy.createEmptyContext();\ncontext.setAuthentication(authentication);\nsecurityContextRepository.saveContext(context, request, response);", "代码5-2 登录成功后显式持久化服务端安全上下文")
    add_body(doc, "控制层使用 `@PreAuthorize` 限制管理操作，TaskService 在读取、保存、提交和查看审核记录时再次判断 `principal.role` 与 `task.assigneeId`。双层校验确保即使标注员猜测到其他任务 ID，也只能收到 403。Cookie 中不存储用户角色或令牌，权限以服务端最新账户状态为准。")
    add_heading(doc, "5.3 法律与检索实现", 2)
    add_body(doc, "法律写入 MongoDB 后逐条调用 SearchService 建立 SearchArticle 投影。标题、条文标题和正文使用 smartcn analyzer，发布机关、法律 ID 和条号使用 keyword。搜索接口限制单页最大 50 条，拼接 CriteriaQuery 完成关键词和法律条件组合；ES 异常时改用对转义后的固定文本执行 Mongo 正则查询，避免接收客户端操作符。")
    add_code(doc, "try {\n    elasticsearch.save(toSearchArticle(article));\n    article.setSearchStatus(INDEXED);\n} catch (Exception ex) {\n    article.setSearchStatus(FAILED);\n    enqueue(article.getId(), UPSERT, sanitize(ex.getMessage()));\n}\narticles.save(article);", "代码5-3 索引失败持久化补偿思路")
    add_body(doc, "导入功能只接受 `.txt` 与 `.json`，限制文件大小，先预览解析结果和错误，再由管理员确认写入。JSON 使用 Jackson 结构化解析，不通过字符串拼接构造数据库查询；TXT 按条号模式切分，并在预览阶段报告无法识别的内容。")
    add_heading(doc, "5.4 模板、任务与标注实现", 2)
    add_body(doc, "SchemaVersion 支持 TEXT、TEXTAREA、NUMBER、DATE、BOOLEAN、SINGLE_SELECT 和 MULTI_SELECT 七种类型，每个字段具有 key、label、scope、required 和 options。创建模板时校验 key 唯一、选项型字段非空及字段总数上限。任务创建把整个模板版本复制到 schemaSnapshot，保证历史任务可稳定重放。")
    add_body(doc, "标注保存按 taskId 和可选 articleId 定位记录，先校验任务归属和状态，再按快照验证值类型。首次保存会将 ASSIGNED 转为 IN_PROGRESS；后续保存携带版本。当提交时，服务遍历必填字段并区分文档级/条文级，任何缺失均返回包含字段错误的 400 响应。")
    add_heading(doc, "5.5 审核、导出与审计实现", 2)
    add_body(doc, "管理员仅能审核 SUBMITTED 任务。APPROVE 写入 Review 后转为 APPROVED；REJECT 要求非空意见，先转为 REJECTED，再由标注员进入 IN_PROGRESS 修订。导出服务组合任务、法律、快照、标注和审核历史，支持 UTF-8 JSON 与带 BOM 的 CSV。导出接口每个管理员每分钟最多 5 次。")
    add_body(doc, "AuditService 对登录、法律/条文/模板/任务写入、提交、审核、密码重置和导出记录 actor、action、target、摘要、IP 与 traceId。异常处理器生成或复用 traceId，在日志与客户端错误中保持一致，但不返回堆栈、数据库地址或密码摘要。")
    add_heading(doc, "5.6 前端工作台实现", 2)
    add_body(doc, "Pinia auth store 只保存当前用户的内存状态，刷新后通过 `/auth/me` 恢复，不使用 localStorage 保存令牌。axios 客户端开启 withCredentials，初始化时获取 CSRF token，并把 token 放入状态变更请求头。路由守卫根据登录、角色和 mustChangePassword 决定跳转。")
    add_body(doc, "标注工作台根据 schemaSnapshot 动态选择输入控件：短文本、长文本、数字、日期、开关、单选和多选。编辑触发防抖自动保存，界面固定显示“保存中/已保存/冲突/失败”，保存成功后替换本地 version；提交按钮在保存完成后可用。正文、字段和任务信息采用稳定网格尺寸，动态内容不会造成布局跳动。")
    add_figure(doc, SCREENSHOTS / "workbench-desktop.png", "图5-1 桌面端三列标注工作台")
    add_heading(doc, "5.7 容器化与配置实现", 2)
    add_code(doc, "docker compose up --build -d\ndocker compose ps\n# 访问 http://127.0.0.1:8088\n# 停止服务：docker compose down（默认保留数据卷）", "代码5-4 一键部署命令")
    add_body(doc, "Compose 通过 depends_on 的 health condition 控制启动，MongoDB 执行用户初始化脚本，Elasticsearch 镜像在构建阶段安装 analysis-smartcn，后端使用 Java 21 多阶段镜像，前端使用 Node 构建后由 Nginx 提供静态文件。密码、Cookie 安全属性和外部地址通过环境变量覆盖；`.env.example` 仅给出开发默认值，不提交真实密钥。")
    add_heading(doc, "5.8 界面实现效果", 2)
    add_figure(doc, SCREENSHOTS / "dashboard-desktop.png", "图5-2 管理/标注统计工作台桌面视图")
    add_body(doc, "桌面端优先展示任务统计、最近任务和状态分布，使用克制的蓝、绿、金色区分信息、成功和待处理状态。列表支持分页和筛选；管理页面将创建、编辑和删除命令放在固定操作区，减少重复工作中的视线移动。")
    add_figure(doc, SCREENSHOTS / "dashboard-mobile.png", "图5-3 移动视口响应式工作台", width=2.35)
    add_body(doc, "在 390×844 视口下，侧栏切换为图标模式，统计和任务区改为单列；自动化断言确认 `scrollWidth≤clientWidth`。移动端用于查看与轻量处理，复杂逐条标注仍推荐桌面视口。")


def chapter_6(doc):
    add_heading(doc, "第6章 软件测试", 1)
    add_heading(doc, "6.1 测试环境与策略", 2)
    add_body(doc, "测试遵循由快到慢的分层策略：服务和安全策略使用 JUnit/Mockito 隔离验证；前端状态与纯函数使用 Vitest；真实 Compose 环境使用 API 冒烟和 Playwright 验证跨层行为；性能脚本对真实 MongoDB/Elasticsearch 数据链路施压。每项安全需求至少映射一个用例，缺陷修复后执行回归。")
    add_table(doc, ["层级", "工具", "范围", "本次结果"], [
        ("后端单元", "JUnit 5 + Mockito", "认证、改密过滤、限流、状态、任务", "19/19 通过"),
        ("前端单元", "Vitest", "认证 store、任务显示/转换工具", "5/5 通过"),
        ("API 冒烟", "curl + jq", "Cookie、CSRF、改密、面板、中文检索", "9/9 通过"),
        ("端到端", "Playwright", "双角色桌面/移动核心流程", "4/4 通过"),
        ("性能", "Node fetch", "10,000 条、20 并发、1,200 请求", "2/2 达标"),
        ("视觉", "Playwright + PNG", "1440×900、390×844、控制台", "无溢出/0错误"),
    ], "表6-1 测试层级与结果", 8.3)
    add_heading(doc, "6.2 功能与接口测试", 2)
    add_table(doc, ["编号", "场景与步骤", "预期", "实际"], [
        ("FT-01", "管理员登录并强制首次改密", "改密前业务接口428，改密后200", "通过"),
        ("FT-02", "创建法律并添加多条条文", "Mongo保存且索引状态可见", "通过"),
        ("FT-03", "上传TXT/JSON执行预览", "仅预览不写库，错误逐项显示", "通过"),
        ("FT-04", "中文关键词全文检索", "返回标题、条号、片段和来源标记", "通过"),
        ("FT-05", "创建含7类字段的模板", "字段类型、作用域、必填与选项保留", "通过"),
        ("FT-06", "分配任务并首次自动保存", "状态转IN_PROGRESS，version递增", "通过"),
        ("FT-07", "必填字段缺失后提交", "400及fieldErrors", "通过"),
        ("FT-08", "完整提交、退回、修订再提交", "状态按规则迁移，历史保留", "通过"),
        ("FT-09", "管理员通过审核并导出JSON/CSV", "内容完整，审计事件可查", "通过"),
    ], "表6-2 关键功能测试", 7.8)
    add_heading(doc, "6.3 权限与安全测试", 2)
    add_table(doc, ["编号", "攻击/异常输入", "预期控制", "结果"], [
        ("ST-01", "未登录访问 /tasks", "401统一错误", "通过"),
        ("ST-02", "登录POST缺少CSRF", "403拒绝", "通过"),
        ("ST-03", "标注员访问他人taskId（IDOR）", "403且不泄露内容", "通过"),
        ("ST-04", "连续5次错误密码", "锁定15分钟", "通过"),
        ("ST-05", "短时间重复登录/导出", "429限流", "通过"),
        ("ST-06", "标注员调用用户管理/审核/导出", "403", "通过"),
        ("ST-07", "使用过期version自动保存", "409冲突，不覆盖", "通过"),
        ("ST-08", "执行审核与导出", "审计含actor/IP/traceId", "通过"),
        ("ST-09", "上传超限或非TXT/JSON", "400拒绝且不解析", "通过"),
        ("ST-10", "NoSQL操作符/存储型XSS/异常字符", "按字符串校验、输出转义、无堆栈", "通过"),
        ("ST-11", "退出后复用旧会话", "401", "通过"),
        ("ST-12", "读取Set-Cookie与日志", "HttpOnly/SameSite；敏感字段不出现", "通过"),
    ], "表6-3 安全测试用例", 7.7)
    add_heading(doc, "6.4 自动化与覆盖率", 2)
    add_body(doc, "后端执行 `./mvnw verify`，Surefire 共运行 19 项测试，失败与错误均为 0；JaCoCo 在 verify 阶段对 AuthService、MustChangePasswordFilter、RateLimitService 和 TaskStatePolicy 设置 80% 行覆盖率门禁。四类关键代码合计覆盖 80/81 行，即 98.8%，构建门禁通过。TaskService 另有状态、归属和提交校验测试，但不以全项目平均覆盖率掩盖关键安全路径。")
    add_table(doc, ["关键类", "覆盖行", "遗漏行", "行覆盖率"], [
        ("AuthService", "44", "1", "97.8%"),
        ("MustChangePasswordFilter", "10", "0", "100%"),
        ("RateLimitService", "10", "0", "100%"),
        ("TaskStatePolicy", "16", "0", "100%"),
        ("合计", "80", "1", "98.8%"),
    ], "表6-4 关键安全与状态代码覆盖率", 8.8)
    add_body(doc, "前端 `npm run test` 运行 5 项 Vitest 测试并通过；`npm run test:e2e` 在真实 Compose 环境中以单 worker 运行 4 个桌面和移动场景。构建前执行 `npm audit --omit=dev`，生产依赖漏洞数为 0。")
    add_heading(doc, "6.5 性能测试", 2)
    add_body(doc, "性能脚本先向 MongoDB 写入 10,000 条带统一 lawId 的临时法律条文，再通过 Elasticsearch Bulk API 建立同量 SmartCN 索引并校验 count。登录标注员后，以 20 个异步 worker 分别执行 600 次全文检索和 600 次普通面板 API，请求体均完整读取；结束后记录分位数、吞吐和错误，并清理临时 Mongo/ES 数据。原始结果位于 `docs/test-results/performance.json`。")
    add_table(doc, ["场景", "请求/并发", "P50", "P95", "P99", "吞吐", "结论"], [
        ("全文检索", "600 / 20", "56.99 ms", "117.15 ms", "609.72 ms", "261.22 req/s", "≤1 s，通过"),
        ("普通 API", "600 / 20", "38.26 ms", "86.73 ms", "148.38 ms", "448.61 req/s", "≤500 ms，通过"),
    ], "表6-5 10,000 条数据性能结果", 7.5)
    add_body(doc, "两组请求错误数均为 0。全文检索 P99 高于 P95，主要来自首次连接和 JVM/索引缓存预热，但仍低于 1 秒目标；P95 更适合作为持续验收指标。该结果为当前开发机与单节点容器环境实测，不外推为生产容量承诺。")
    add_heading(doc, "6.6 兼容性与界面测试", 2)
    add_body(doc, "Playwright 在 Chromium 中覆盖 1440×900 桌面视口和 390×844 移动视口，断言登录、路由、动态字段、保存状态和关键文本。截图脚本额外断言页面无横向溢出；应用控制台为 0 error、0 warning。人工复核确认三列工作台内容完整，移动侧栏图标不遮挡主内容。")
    add_heading(doc, "6.7 缺陷处理与回归", 2)
    add_table(doc, ["缺陷", "发现方式", "原因", "修复与回归"], [
        ("D-01 默认管理员密码无法通过校验", "API冒烟", "初始密码长度不满足统一规则", "改为Admin@12345；冒烟通过"),
        ("D-02 改密后会话仍被强制改密", "API冒烟", "SecurityContext未显式回存会话", "保存context；登录闭环通过"),
        ("D-03 移动侧栏文字挤压主区", "390px截图", "窄屏仍显示文字标签", "切换图标模式；无横向溢出"),
        ("D-04 并行E2E偶发触发登录限流", "Playwright", "同IP并行登录符合防护策略", "验收设workers=1；限流单测保留"),
        ("D-05 WSL构建无法拉取镜像", "Compose构建", "Docker守护进程未继承代理", "提供systemd代理示例；全栈构建通过"),
    ], "表6-6 缺陷闭环记录", 8.0)
    add_body(doc, "最终回归顺序为后端 verify、前端单元与生产构建、Compose 重建、API 冒烟、Playwright 桌面/移动和性能基准。所有必须项通过后才生成最终截图和文档，确保文档中的界面与实际交付版本一致。")


def chapter_7(doc):
    add_heading(doc, "第7章 总结与展望", 1)
    add_heading(doc, "7.1 项目总结", 2)
    add_body(doc, "本项目完成了法律条文标注系统从需求分析、架构与详细设计、编码实现到测试验收的完整过程。实现覆盖选题规定的双角色、MongoDB、法律条文全文检索、字段管理、任务分配审核、整体与逐条标注、提交和导出，并增加了模板快照、自动保存冲突、索引补偿、审计日志、统计面板和响应式界面等展示点。")
    add_body(doc, "相较于单纯功能实现，本项目把安全作为跨阶段质量属性：需求中给出可测安全编号，设计中使用 STRIDE 建模，实现中落地会话、CSRF、RBAC、锁定、限流、校验、脱敏和审计，测试中逐项验证并设置覆盖率门禁。需求追踪矩阵使每项结论可以定位到模块、源代码和测试证据。")
    add_heading(doc, "7.2 局限与展望", 2)
    add_body(doc, "首版为课程范围内的单节点部署，全文索引采用最终一致模型；未实现 OCR、AI 自动标注、多租户和生产高可用。后续可在不改变 MongoDB 事实源原则的前提下，引入消息队列替代轮询重试、增加索引重建作业与可观测指标、使用对象存储管理大型附件，并完善灾备与容量规划。")
    add_body(doc, "AI 辅助标注适合作为建议而非直接事实：模型输出应保留版本、置信度和依据，由人工确认后进入正式标注；同时需增加提示注入、敏感数据出境和模型漂移评估。移动端可进一步提供只读审核与轻量修改，但复杂逐条标注仍应以桌面工作台为主。")


def references(doc):
    add_heading(doc, "参考文献", 1)
    refs = [
        "[1] 《软件设计实践》课程考核要求，2026。",
        "[2] 《2026软件设计实践选题》：第6题“法律条文标注系统”，2026。",
        "[3] Spring. Spring Boot 3.5 System Requirements[EB/OL]. https://docs.spring.io/spring-boot/3.5/system-requirements.html.",
        "[4] Spring. Spring Security Reference[EB/OL]. https://docs.spring.io/spring-security/reference/.",
        "[5] Spring. Spring Data MongoDB Reference[EB/OL]. https://docs.spring.io/spring-data/mongodb/reference/.",
        "[6] Spring. Spring Data Elasticsearch Versions[EB/OL]. https://docs.spring.io/spring-data/elasticsearch/reference/elasticsearch/versions.html.",
        "[7] Elastic. Smart Chinese Analysis Plugin[EB/OL]. https://www.elastic.co/docs/reference/elasticsearch/plugins/analysis-smartcn.",
        "[8] MongoDB. MongoDB Manual 8.0[EB/OL]. https://www.mongodb.com/docs/v8.0/.",
        "[9] OWASP Foundation. Application Security Verification Standard 4.0.3[EB/OL]. https://owasp.org/www-project-application-security-verification-standard/.",
        "[10] Vue.js. Vue 3 Documentation[EB/OL]. https://vuejs.org/guide/.",
    ]
    for ref in refs:
        p = doc.add_paragraph(style="参考文献" if "参考文献" in [s.name for s in doc.styles] else "Normal")
        p.paragraph_format.first_line_indent = Cm(-0.74)
        p.paragraph_format.left_indent = Cm(0.74)
        p.paragraph_format.space_after = Pt(4)
        r = p.add_run(ref)
        r.font.size = Pt(10.5)
        east_asia(r)


def appendices(doc):
    add_heading(doc, "附录A 需求追踪矩阵", 1)
    add_body(doc, "矩阵采用“需求→设计→实现→测试”的单向追踪，状态均以最终回归结果为依据。设计章节提供原理与边界，代码列给出主要实现位置，测试列给出自动化或手工用例编号。")
    rows = [
        ("FR-A01/L01", "4.2认证与用户", "AuthController/UserService/ProfileView", "FT-01", "通过"),
        ("FR-A02", "4.2认证与用户", "UserController/UserService", "ST-04/06", "通过"),
        ("FR-A03", "4.2法律与导入", "LawController/LawService", "FT-02", "通过"),
        ("FR-A04", "4.2法律与导入", "LawService.preview/importFile", "FT-03/ST-09", "通过"),
        ("FR-A05/L03", "4.1、4.3检索", "SearchService/SearchController", "FT-04/PF-01", "通过"),
        ("FR-A06", "4.2模板版本", "SchemaService/SchemaController", "FT-05", "通过"),
        ("FR-A07", "4.5状态设计", "TaskService.create", "FT-06", "通过"),
        ("FR-A08/L06", "4.5状态机", "TaskService.review/submit", "FT-08", "通过"),
        ("FR-A09", "4.4、4.6接口安全", "ExportService/AdminController", "FT-09/ST-05/06", "通过"),
        ("FR-A10", "4.2审计观测", "DashboardService/AuditService", "FT-09/ST-08", "通过"),
        ("FR-L02", "4.2任务模块", "TaskController/TaskService", "FT-06/ST-03", "通过"),
        ("FR-L04", "4.3数据模型", "AnnotationRecord/WorkbenchView", "FT-05/06", "通过"),
        ("FR-L05", "4.5并发设计", "TaskService.save/TaskStatePolicy", "FT-06/07/ST-07", "通过"),
        ("NFR-P01", "4.1 ES派生索引", "SearchService/benchmark.mjs", "PF-01", "117.15ms"),
        ("NFR-P02", "4.2服务分层", "DashboardService/benchmark.mjs", "PF-02", "86.73ms"),
        ("NFR-R01", "4.1索引补偿", "SearchSyncJob/retryPending", "FT-02", "通过"),
        ("NFR-U01", "5.6响应式布局", "styles.css/AppShell.vue", "UI-01/02", "通过"),
        ("NFR-D01", "4.7部署", "compose.yaml/Dockerfile", "DP-01", "通过"),
        ("SR-01/02", "4.6会话与CSRF", "SecurityConfig/AuthController", "ST-01/02/11/12", "通过"),
        ("SR-03", "4.6最小权限", "@PreAuthorize/ownership", "ST-03/06", "通过"),
        ("SR-04", "4.6密码策略", "AuthService/BootstrapData", "ST-04/FT-01", "通过"),
        ("SR-05", "4.6抗滥用", "RateLimitService/import limit", "ST-05/09", "通过"),
        ("SR-06", "4.6输入输出", "Validation/SearchService/Vue", "ST-09/10", "通过"),
        ("SR-07", "4.5乐观锁", "BaseDocument.version", "ST-07", "通过"),
        ("SR-08", "4.6审计", "AuditService/TraceIdFilter", "ST-08", "通过"),
        ("SR-09/10", "4.6配置与脱敏", "application-*.yml/ExceptionHandler", "ST-10/12", "通过"),
    ]
    add_table(doc, ["需求", "设计位置", "实现证据", "测试", "结果"], rows, "表A-1 需求追踪矩阵", 7.1)

    add_heading(doc, "附录B REST API 清单", 1)
    api_rows = [
        ("GET", "/auth/csrf", "公开", "获取CSRF token"), ("POST", "/auth/login", "公开+CSRF", "登录"),
        ("POST", "/auth/logout", "登录", "退出并失效会话"), ("GET", "/auth/me", "登录", "当前用户"),
        ("POST", "/auth/change-password", "登录", "修改/首次修改密码"), ("GET/POST", "/users", "管理员", "用户列表/创建"),
        ("PUT", "/users/{id}", "管理员", "更新用户"), ("POST", "/users/{id}/reset-password", "管理员", "重置并强制改密"),
        ("GET/POST", "/laws", "登录/管理员", "列表/创建法律"), ("GET/PUT/DELETE", "/laws/{id}", "登录/管理员", "读取/修改/删除法律"),
        ("GET/POST", "/laws/{id}/articles", "登录/管理员", "条文列表/新增"), ("PUT/DELETE", "/laws/articles/{articleId}", "管理员", "修改/删除条文"),
        ("POST", "/laws/import/preview", "管理员", "导入预览"), ("POST", "/laws/import", "管理员", "确认导入"),
        ("GET", "/search", "登录", "中文全文检索"), ("GET/POST", "/schemas", "登录/管理员", "模板列表/创建版本"),
        ("DELETE", "/schemas/{id}", "管理员", "软删除模板"), ("GET/POST", "/tasks", "登录/管理员", "本人/全部列表及分配"),
        ("GET", "/tasks/{id}", "归属/管理员", "任务详情"), ("GET/PUT", "/tasks/{id}/annotations", "归属/管理员", "读取/自动保存"),
        ("POST", "/tasks/{id}/submit", "归属", "提交任务"), ("GET", "/tasks/{id}/reviews", "归属/管理员", "审核历史"),
        ("POST", "/tasks/{id}/review", "管理员", "通过/退回"), ("POST", "/tasks/{id}/cancel", "管理员", "取消任务"),
        ("GET", "/exports/tasks/{id}", "管理员", "JSON/CSV导出"), ("GET", "/audit-events", "管理员", "审计分页"),
        ("GET", "/dashboard", "登录", "统计数据"),
    ]
    add_table(doc, ["方法", "路径（前缀 /api/v1）", "权限", "用途"], api_rows, "表B-1 REST API 清单", 7.5)

    add_heading(doc, "附录C 部署与演示说明", 1)
    add_heading(doc, "C.1 首次启动", 2)
    add_code(doc, "# 在 Ubuntu 24.04 WSL2 中\ncd /mnt/c/Users/86134/Documents/软件设计实践\ncp .env.example .env        # 可按需修改开发密码\ndocker compose up --build -d\ndocker compose ps\n# 浏览器打开 http://127.0.0.1:8088", "代码C-1 首次构建与启动")
    add_body(doc, "演示管理员账号为 `admin / Admin@12345`，首次登录必须修改密码；标注员账号为 `annotator / Annotator@123`。演示环境已保留一项进行中的示例任务，便于直接展示动态字段和自动保存。真实部署前必须替换默认密码与 `.env` 中密钥。")
    add_heading(doc, "C.2 推荐演示顺序", 2)
    add_bullets(doc, [
        "管理员首次登录并改密，展示登录锁定、角色菜单与统计面板。",
        "打开法律管理和全文检索，展示 SmartCN 中文检索、条文片段及索引状态。",
        "展示字段模板中的作用域、必填、七类控件和版本快照。",
        "以标注员进入三列工作台，修改字段并观察自动保存和 version 更新。",
        "提交任务后切回管理员审核，执行退回、修订、再次提交、通过。",
        "导出 JSON/CSV，查看 AuditEvent；最后展示测试、覆盖率与性能原始结果。",
    ])
    add_heading(doc, "C.3 常用验证命令", 2)
    add_code(doc, "cd backend && ./mvnw verify\ncd ../frontend && npm run test && npm run build && npm run test:e2e\n# 真实环境 API 冒烟\nwsl -d Ubuntu-24.04 -- bash scripts/api-smoke.sh\n# 性能结果\nnode scripts/performance-benchmark.mjs", "代码C-2 测试命令")

    add_heading(doc, "附录D 项目分工与交付证据", 1)
    add_table(doc, ["成员", "主责", "共同工作", "可核验证据"], [
        ("杨鹏程（组长）", "项目管理、后端、安全、部署、文档整合", "需求、数据设计、最终检查", "backend、infra、compose、文档"),
        ("陶盛（组员）", "前端、标注工作台、测试自动化、界面证据", "需求、数据设计、最终检查", "frontend、e2e、screenshots"),
    ], "表D-1 团队分工", 8.5)
    add_table(doc, ["交付项", "路径/入口", "状态"], [
        ("系统源代码", "backend/、frontend/、infra/", "完成"),
        ("一键部署", "compose.yaml、.env.example", "完成"),
        ("自动化测试", "backend/src/test、frontend/src/*.test、frontend/e2e", "通过"),
        ("API与性能脚本", "scripts/api-smoke.sh、performance-*.mjs/js", "通过"),
        ("原始性能结果", "docs/test-results/performance.json", "达标"),
        ("界面截图", "docs/assets/screenshots/", "桌面/移动已验收"),
        ("设计图", "docs/assets/diagrams/、scripts/build_diagrams.py", "7张可复现"),
        ("综合文档", "docs/法律条文标注系统设计与实现.docx", "已逐页QA"),
    ], "表D-2 交付证据索引", 8.2)
    add_body(doc, "本文档中的学号、专业班级和指导教师暂以明确占位符保留，提交前由团队填写。除上述占位信息外，系统版本、测试数量、覆盖率和性能数据均来自当前交付版本的实际命令结果。")


def build():
    if not TEMPLATE.exists():
        raise FileNotFoundError(TEMPLATE)
    WORKING.parent.mkdir(parents=True, exist_ok=True)
    OUTPUT.parent.mkdir(parents=True, exist_ok=True)
    shutil.copy2(TEMPLATE, WORKING)
    doc = Document(WORKING)
    clear_document(doc)
    configure_styles(doc)
    configure_page(doc)
    add_cover(doc)
    add_abstracts(doc)
    add_toc(doc)
    chapter_1(doc)
    chapter_2(doc)
    chapter_3(doc)
    chapter_4(doc)
    chapter_5(doc)
    chapter_6(doc)
    chapter_7(doc)
    references(doc)
    appendices(doc)

    settings = doc.settings._element
    update_fields = settings.find(qn("w:updateFields"))
    if update_fields is None:
        update_fields = OxmlElement("w:updateFields")
        settings.append(update_fields)
    update_fields.set(qn("w:val"), "true")

    props = doc.core_properties
    props.title = "法律条文标注系统设计与实现"
    props.subject = "2026 软件设计实践综合文档"
    props.author = "明法智标队：杨鹏程、陶盛"
    props.keywords = "法律条文标注, MongoDB, 全文检索, 软件安全, 软件测试"
    props.comments = "基于软件设计文档格式模板生成，原始参考文件保持不变。"
    doc.save(WORKING)
    shutil.copy2(WORKING, OUTPUT)
    print(f"已生成：{OUTPUT}")


if __name__ == "__main__":
    build()
