from __future__ import annotations

import argparse
import re
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont
from docx import Document
from docx.enum.style import WD_STYLE_TYPE
from docx.enum.table import WD_CELL_VERTICAL_ALIGNMENT, WD_TABLE_ALIGNMENT
from docx.enum.text import WD_ALIGN_PARAGRAPH, WD_BREAK, WD_LINE_SPACING
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Inches, Pt, RGBColor


NAVY = "17233B"
BLUE = "17365D"
LIGHT_BLUE = "EAF1F8"
PALE_BLUE = "F5F8FC"
GRAY = "D9D9D9"
MID_GRAY = "666666"
BLACK = "000000"
WHITE = "FFFFFF"


def clean_text(value: str) -> str:
    replacements = {
        "\u2011": "-",
        "\u2012": "-",
        "\u2013": "-",
        "\u2014": "-",
        "\u2212": "-",
        "\u2018": "'",
        "\u2019": "'",
        "\u201c": '"',
        "\u201d": '"',
        "\u2264": "<=",
        "\u2265": ">=",
        "\u2026": "...",
        "\u00a0": " ",
    }
    for source, target in replacements.items():
        value = value.replace(source, target)
    return value


def set_run_font(run, name: str = "Liberation Sans", size: float | None = None) -> None:
    run.font.name = name
    run._element.get_or_add_rPr().get_or_add_rFonts().set(qn("w:ascii"), name)
    run._element.get_or_add_rPr().get_or_add_rFonts().set(qn("w:hAnsi"), name)
    run._element.get_or_add_rPr().get_or_add_rFonts().set(qn("w:eastAsia"), name)
    if size is not None:
        run.font.size = Pt(size)


def shade_cell(cell, fill: str) -> None:
    tc_pr = cell._tc.get_or_add_tcPr()
    shd = tc_pr.find(qn("w:shd"))
    if shd is None:
        shd = OxmlElement("w:shd")
        tc_pr.append(shd)
    shd.set(qn("w:fill"), fill)


def set_cell_margins(cell, top=90, start=110, bottom=90, end=110) -> None:
    tc_pr = cell._tc.get_or_add_tcPr()
    tc_mar = tc_pr.first_child_found_in("w:tcMar")
    if tc_mar is None:
        tc_mar = OxmlElement("w:tcMar")
        tc_pr.append(tc_mar)
    for side, value in (("top", top), ("start", start), ("bottom", bottom), ("end", end)):
        node = tc_mar.find(qn(f"w:{side}"))
        if node is None:
            node = OxmlElement(f"w:{side}")
            tc_mar.append(node)
        node.set(qn("w:w"), str(value))
        node.set(qn("w:type"), "dxa")


def set_table_borders(table, color: str = GRAY, size: str = "6") -> None:
    tbl_pr = table._tbl.tblPr
    borders = tbl_pr.find(qn("w:tblBorders"))
    if borders is None:
        borders = OxmlElement("w:tblBorders")
        tbl_pr.append(borders)
    for edge in ("top", "left", "bottom", "right", "insideH", "insideV"):
        tag = borders.find(qn(f"w:{edge}"))
        if tag is None:
            tag = OxmlElement(f"w:{edge}")
            borders.append(tag)
        tag.set(qn("w:val"), "single")
        tag.set(qn("w:sz"), size)
        tag.set(qn("w:space"), "0")
        tag.set(qn("w:color"), color)


def set_repeat_table_header(row) -> None:
    tr_pr = row._tr.get_or_add_trPr()
    tbl_header = OxmlElement("w:tblHeader")
    tbl_header.set(qn("w:val"), "true")
    tr_pr.append(tbl_header)


def set_cell_width(cell, inches: float) -> None:
    cell.width = Inches(inches)
    tc_pr = cell._tc.get_or_add_tcPr()
    tc_w = tc_pr.find(qn("w:tcW"))
    if tc_w is None:
        tc_w = OxmlElement("w:tcW")
        tc_pr.append(tc_w)
    tc_w.set(qn("w:w"), str(int(inches * 1440)))
    tc_w.set(qn("w:type"), "dxa")


def set_keep_with_next(paragraph) -> None:
    paragraph.paragraph_format.keep_with_next = True


def add_page_number(paragraph) -> None:
    paragraph.alignment = WD_ALIGN_PARAGRAPH.RIGHT
    run = paragraph.add_run("Página ")
    set_run_font(run, size=9)
    fld_char = OxmlElement("w:fldChar")
    fld_char.set(qn("w:fldCharType"), "begin")
    instr = OxmlElement("w:instrText")
    instr.set(qn("xml:space"), "preserve")
    instr.text = "PAGE"
    sep = OxmlElement("w:fldChar")
    sep.set(qn("w:fldCharType"), "separate")
    value = OxmlElement("w:t")
    value.text = "1"
    end = OxmlElement("w:fldChar")
    end.set(qn("w:fldCharType"), "end")
    run._r.extend([fld_char, instr, sep, value, end])


def add_toc(paragraph) -> None:
    run = paragraph.add_run()
    fld_char = OxmlElement("w:fldChar")
    fld_char.set(qn("w:fldCharType"), "begin")
    fld_char.set(qn("w:dirty"), "true")
    instr = OxmlElement("w:instrText")
    instr.set(qn("xml:space"), "preserve")
    instr.text = 'TOC \\o "1-3" \\h \\z \\u'
    sep = OxmlElement("w:fldChar")
    sep.set(qn("w:fldCharType"), "separate")
    placeholder = OxmlElement("w:t")
    placeholder.text = "Contenido"
    end = OxmlElement("w:fldChar")
    end.set(qn("w:fldCharType"), "end")
    run._r.extend([fld_char, instr, sep, placeholder, end])


def configure_styles(doc: Document) -> None:
    styles = doc.styles

    normal = styles["Normal"]
    normal.font.name = "Liberation Sans"
    normal._element.rPr.rFonts.set(qn("w:ascii"), "Liberation Sans")
    normal._element.rPr.rFonts.set(qn("w:hAnsi"), "Liberation Sans")
    normal.font.size = Pt(10.5)
    normal.font.color.rgb = RGBColor.from_string(BLACK)
    normal.paragraph_format.space_after = Pt(6)
    normal.paragraph_format.line_spacing_rule = WD_LINE_SPACING.SINGLE
    normal.paragraph_format.line_spacing = 1.15
    normal.paragraph_format.widow_control = True

    title = styles["Title"]
    title.font.name = "Liberation Sans"
    title._element.rPr.rFonts.set(qn("w:ascii"), "Liberation Sans")
    title._element.rPr.rFonts.set(qn("w:hAnsi"), "Liberation Sans")
    title.font.size = Pt(27)
    title.font.bold = True
    title.font.color.rgb = RGBColor.from_string(BLACK)
    title.paragraph_format.space_after = Pt(14)
    title.paragraph_format.keep_with_next = True
    title_ppr = title._element.get_or_add_pPr()
    title_border = title_ppr.find(qn("w:pBdr"))
    if title_border is not None:
        title_ppr.remove(title_border)

    heading_specs = {
        "Heading 1": (18, 18, 8, True),
        "Heading 2": (14, 14, 6, False),
        "Heading 3": (11.5, 10, 4, False),
    }
    for name, (size, before, after, page_break) in heading_specs.items():
        style = styles[name]
        style.font.name = "Liberation Sans"
        style._element.rPr.rFonts.set(qn("w:ascii"), "Liberation Sans")
        style._element.rPr.rFonts.set(qn("w:hAnsi"), "Liberation Sans")
        style.font.size = Pt(size)
        style.font.bold = True
        style.font.color.rgb = RGBColor.from_string(BLACK)
        style.paragraph_format.space_before = Pt(before)
        style.paragraph_format.space_after = Pt(after)
        style.paragraph_format.keep_with_next = True
        style.paragraph_format.keep_together = True
        style.paragraph_format.page_break_before = page_break

    if "Caption" in styles:
        caption = styles["Caption"]
    else:
        caption = styles.add_style("Caption", WD_STYLE_TYPE.PARAGRAPH)
    caption.font.name = "Liberation Sans"
    caption._element.rPr.rFonts.set(qn("w:ascii"), "Liberation Sans")
    caption._element.rPr.rFonts.set(qn("w:hAnsi"), "Liberation Sans")
    caption.font.size = Pt(9)
    caption.font.italic = True
    caption.font.color.rgb = RGBColor.from_string(MID_GRAY)
    caption.paragraph_format.alignment = WD_ALIGN_PARAGRAPH.CENTER
    caption.paragraph_format.space_before = Pt(4)
    caption.paragraph_format.space_after = Pt(10)
    caption.paragraph_format.keep_with_next = True

    if "Table Text" not in styles:
        table_text = styles.add_style("Table Text", WD_STYLE_TYPE.PARAGRAPH)
    else:
        table_text = styles["Table Text"]
    table_text.font.name = "Liberation Sans"
    table_text._element.rPr.rFonts.set(qn("w:ascii"), "Liberation Sans")
    table_text._element.rPr.rFonts.set(qn("w:hAnsi"), "Liberation Sans")
    table_text.font.size = Pt(8.2)
    table_text.font.color.rgb = RGBColor.from_string(BLACK)
    table_text.paragraph_format.space_before = Pt(0)
    table_text.paragraph_format.space_after = Pt(0)
    table_text.paragraph_format.line_spacing = 1.05


def add_inline(paragraph, text: str) -> None:
    text = clean_text(text)
    token_pattern = re.compile(r"(`[^`]+`|\*\*[^*]+\*\*)")
    position = 0
    for match in token_pattern.finditer(text):
        if match.start() > position:
            run = paragraph.add_run(text[position : match.start()])
            set_run_font(run)
        token = match.group(0)
        if token.startswith("**"):
            run = paragraph.add_run(token[2:-2])
            run.bold = True
            set_run_font(run)
        else:
            run = paragraph.add_run(token[1:-1])
            set_run_font(run, "Liberation Mono", 9)
        position = match.end()
    if position < len(text):
        run = paragraph.add_run(text[position:])
        set_run_font(run)


def add_numbered_paragraph(doc: Document, number: str, text: str) -> None:
    paragraph = doc.add_paragraph()
    paragraph.paragraph_format.left_indent = Inches(0.26)
    paragraph.paragraph_format.first_line_indent = Inches(-0.22)
    paragraph.paragraph_format.space_after = Pt(4)
    prefix = paragraph.add_run(f"{number}. ")
    prefix.bold = True
    set_run_font(prefix)
    add_inline(paragraph, text)


def add_bullet_paragraph(doc: Document, text: str) -> None:
    paragraph = doc.add_paragraph(style="List Bullet")
    paragraph.paragraph_format.left_indent = Inches(0.27)
    paragraph.paragraph_format.first_line_indent = Inches(-0.18)
    paragraph.paragraph_format.space_after = Pt(4)
    add_inline(paragraph, text)


def write_cell(cell, text: str, header: bool = False, center: bool = False) -> None:
    cell.text = ""
    cell.vertical_alignment = WD_CELL_VERTICAL_ALIGNMENT.CENTER
    set_cell_margins(cell)
    paragraph = cell.paragraphs[0]
    paragraph.style = "Table Text"
    paragraph.alignment = WD_ALIGN_PARAGRAPH.CENTER if center else WD_ALIGN_PARAGRAPH.LEFT
    add_inline(paragraph, text)
    if header:
        shade_cell(cell, BLUE)
        for run in paragraph.runs:
            run.font.color.rgb = RGBColor.from_string(WHITE)
            run.bold = True


def add_markdown_table(doc: Document, lines: list[str]) -> None:
    parsed: list[list[str]] = []
    for index, line in enumerate(lines):
        cells = [clean_text(cell.strip()) for cell in line.strip().strip("|").split("|")]
        if index == 1 and all(re.fullmatch(r":?-{3,}:?", cell) for cell in cells):
            continue
        parsed.append(cells)

    columns = len(parsed[0])
    table = doc.add_table(rows=len(parsed), cols=columns)
    table.alignment = WD_TABLE_ALIGNMENT.CENTER
    table.autofit = False
    set_table_borders(table)
    set_repeat_table_header(table.rows[0])

    if columns == 5:
        widths = [0.55, 1.35, 1.0, 1.25, 2.55]
    elif columns == 4:
        widths = [1.35, 1.8, 1.6, 1.95]
    elif columns == 3:
        widths = [1.35, 2.65, 2.7]
    else:
        widths = [6.7 / columns] * columns

    for row_index, row_data in enumerate(parsed):
        row = table.rows[row_index]
        for col_index, value in enumerate(row_data):
            cell = row.cells[col_index]
            set_cell_width(cell, widths[col_index])
            center = col_index == 0 and columns >= 4
            write_cell(cell, value, header=row_index == 0, center=center)
            if row_index > 0 and row_index % 2 == 0:
                shade_cell(cell, PALE_BLUE)

    doc.add_paragraph().paragraph_format.space_after = Pt(2)


def font_path(bold: bool = False) -> str:
    candidates = (
        [Path("C:/Windows/Fonts/arialbd.ttf"), Path("C:/Windows/Fonts/calibrib.ttf")]
        if bold
        else [Path("C:/Windows/Fonts/arial.ttf"), Path("C:/Windows/Fonts/calibri.ttf")]
    )
    for candidate in candidates:
        if candidate.exists():
            return str(candidate)
    raise FileNotFoundError("No compatible font found for the navigation diagram")


def create_navigation_diagram(path: Path) -> None:
    width, height = 1800, 870
    image = Image.new("RGB", (width, height), "white")
    draw = ImageDraw.Draw(image)
    regular = ImageFont.truetype(font_path(False), 25)
    bold = ImageFont.truetype(font_path(True), 25)
    caption_font = ImageFont.truetype(font_path(False), 22)

    box_w, box_h = 330, 110
    xs = [55, 485, 915, 1345]
    ys = [75, 350, 625]

    nodes = {
        "login": (xs[0], ys[0], "Inicio de sesión", True),
        "conv": (xs[1], ys[0], "Convocatorias", True),
        "post": (xs[2], ys[0], "Postulaciones", True),
        "timeline": (xs[3], ys[0], "Detalle y línea de tiempo", True),
        "candidates": (xs[0], ys[1], "Candidatos", False),
        "profile": (xs[1], ys[1], "Perfil del candidato", False),
        "ranking": (xs[2], ys[1], "Ranking y selección", False),
        "trio": (xs[3], ys[1], "Crear terna", False),
        "dashboard": (xs[0], ys[2], "Dashboard por convocatoria", False),
        "access": (xs[1], ys[2], "Control de acceso", False),
        "audit": (xs[2], ys[2], "Auditoría", False),
        "retention": (xs[3], ys[2], "Retención", False),
    }

    def wrap(label: str, max_width: int) -> list[str]:
        words = label.split()
        lines: list[str] = []
        current = ""
        for word in words:
            test = f"{current} {word}".strip()
            if draw.textlength(test, font=bold) <= max_width:
                current = test
            else:
                if current:
                    lines.append(current)
                current = word
        if current:
            lines.append(current)
        return lines

    for x, y, label, primary in nodes.values():
        fill = "#EAF1F8" if primary else "#FFFFFF"
        outline = "#17365D" if primary else "#AEBAC9"
        draw.rounded_rectangle((x, y, x + box_w, y + box_h), radius=18, fill=fill, outline=outline, width=3)
        lines = wrap(label, box_w - 35)
        total_h = len(lines) * 32
        start_y = y + (box_h - total_h) / 2
        for idx, line in enumerate(lines):
            text_w = draw.textlength(line, font=bold)
            draw.text((x + (box_w - text_w) / 2, start_y + idx * 32), line, font=bold, fill="#17233B")

    def center(key: str) -> tuple[int, int]:
        x, y, _, _ = nodes[key]
        return x + box_w // 2, y + box_h // 2

    def arrow(start: tuple[int, int], end: tuple[int, int]) -> None:
        draw.line((start, end), fill="#606A7A", width=4)
        x1, y1 = start
        x2, y2 = end
        dx, dy = x2 - x1, y2 - y1
        length = max((dx * dx + dy * dy) ** 0.5, 1)
        ux, uy = dx / length, dy / length
        px, py = -uy, ux
        tip = (x2, y2)
        left = (x2 - ux * 20 + px * 10, y2 - uy * 20 + py * 10)
        right = (x2 - ux * 20 - px * 10, y2 - uy * 20 - py * 10)
        draw.polygon((tip, left, right), fill="#606A7A")

    def h_arrow(a: str, b: str) -> None:
        ax, ay = center(a)
        bx, by = center(b)
        arrow((ax + box_w // 2, ay), (bx - box_w // 2, by))

    h_arrow("login", "conv")
    h_arrow("conv", "post")
    h_arrow("post", "timeline")
    h_arrow("candidates", "profile")
    h_arrow("ranking", "trio")
    h_arrow("access", "audit")
    h_arrow("audit", "retention")
    px, py = center("post")
    rx, ry = center("ranking")
    arrow((px, py + box_h // 2), (rx, ry - box_h // 2))
    cx, cy = center("conv")
    kx, ky = center("candidates")
    arrow((cx - 70, cy + box_h // 2), (kx + 70, ky - box_h // 2))
    dx, dy = center("dashboard")
    arrow((cx, cy + box_h // 2), (dx, dy - box_h // 2))

    caption = "Flujos de reclutamiento decisión y gobierno"
    caption_w = draw.textlength(caption, font=caption_font)
    draw.text(((width - caption_w) / 2, height - 45), caption, font=caption_font, fill="#666666")
    path.parent.mkdir(parents=True, exist_ok=True)
    image.save(path, format="PNG", optimize=True)


def add_cover(doc: Document) -> None:
    paragraph = doc.add_paragraph()
    paragraph.alignment = WD_ALIGN_PARAGRAPH.CENTER
    paragraph.paragraph_format.space_before = Pt(34)
    run = paragraph.add_run("UNIVERSIDAD CATÓLICA BOLIVIANA SAN PABLO")
    run.bold = True
    run.font.color.rgb = RGBColor.from_string(BLACK)
    set_run_font(run, size=12)

    mark = doc.add_paragraph()
    mark.alignment = WD_ALIGN_PARAGRAPH.CENTER
    mark.paragraph_format.space_before = Pt(42)
    mark.paragraph_format.space_after = Pt(30)
    run = mark.add_run("UCB")
    run.bold = True
    run.font.color.rgb = RGBColor.from_string(BLUE)
    set_run_font(run, size=30)

    title = doc.add_paragraph("Escenarios de casos de uso y diseño de interfaces", style="Title")
    title.alignment = WD_ALIGN_PARAGRAPH.CENTER

    subtitle = doc.add_paragraph()
    subtitle.alignment = WD_ALIGN_PARAGRAPH.CENTER
    subtitle.paragraph_format.space_after = Pt(24)
    run = subtitle.add_run("Sistema de Reclutamiento y Organización de Currículums")
    set_run_font(run, size=14)

    purpose = doc.add_paragraph()
    purpose.alignment = WD_ALIGN_PARAGRAPH.CENTER
    purpose.paragraph_format.left_indent = Inches(0.65)
    purpose.paragraph_format.right_indent = Inches(0.65)
    purpose.paragraph_format.space_before = Pt(16)
    purpose.paragraph_format.space_after = Pt(8)
    run = purpose.add_run("Documento de especificación funcional y de interacción")
    set_run_font(run, size=11)

    source = doc.add_paragraph()
    source.alignment = WD_ALIGN_PARAGRAPH.CENTER
    run = source.add_run("Basado en el documento académico y el repositorio human_resources")
    run.font.color.rgb = RGBColor.from_string(MID_GRAY)
    set_run_font(run, size=10)

    date = doc.add_paragraph()
    date.alignment = WD_ALIGN_PARAGRAPH.CENTER
    date.paragraph_format.space_before = Pt(70)
    run = date.add_run("La Paz Bolivia 2026")
    set_run_font(run, size=10)

    doc.add_page_break()


def configure_page(doc: Document) -> None:
    section = doc.sections[0]
    section.page_width = Inches(8.5)
    section.page_height = Inches(11)
    section.top_margin = Inches(0.72)
    section.bottom_margin = Inches(0.65)
    section.left_margin = Inches(0.78)
    section.right_margin = Inches(0.78)
    section.header_distance = Inches(0.3)
    section.footer_distance = Inches(0.28)
    section.different_first_page_header_footer = True

    header = section.header
    paragraph = header.paragraphs[0]
    paragraph.alignment = WD_ALIGN_PARAGRAPH.LEFT
    run = paragraph.add_run("Universidad Católica Boliviana San Pablo")
    run.font.color.rgb = RGBColor.from_string(MID_GRAY)
    set_run_font(run, size=8.5)

    footer = section.footer
    add_page_number(footer.paragraphs[0])


def add_document_toc(doc: Document) -> None:
    heading = doc.add_paragraph("Contenido", style="Heading 1")
    heading.paragraph_format.page_break_before = False
    toc = doc.add_paragraph()
    add_toc(toc)
    doc.add_page_break()


def markdown_to_docx(doc: Document, markdown_text: str, diagram_path: Path) -> None:
    lines = markdown_text.splitlines()
    index = 0
    first_title_seen = False

    while index < len(lines):
        raw = lines[index]
        stripped = raw.strip()
        if not stripped:
            index += 1
            continue

        if stripped.startswith("```mermaid"):
            index += 1
            while index < len(lines) and not lines[index].strip().startswith("```"):
                index += 1
            index += 1
            paragraph = doc.add_paragraph()
            paragraph.alignment = WD_ALIGN_PARAGRAPH.CENTER
            paragraph.paragraph_format.keep_with_next = True
            run = paragraph.add_run()
            inline_shape = run.add_picture(str(diagram_path), width=Inches(6.75))
            inline_shape._inline.docPr.set(
                "descr",
                "Diagrama de la arquitectura de navegación propuesta del sistema de reclutamiento",
            )
            caption = doc.add_paragraph("Figura 1 Arquitectura de navegación propuesta", style="Caption")
            caption.paragraph_format.keep_with_next = False
            continue

        if stripped.startswith("```"):
            index += 1
            code_lines: list[str] = []
            while index < len(lines) and not lines[index].strip().startswith("```"):
                code_lines.append(lines[index])
                index += 1
            index += 1
            paragraph = doc.add_paragraph()
            for line_index, line in enumerate(code_lines):
                run = paragraph.add_run(clean_text(line))
                set_run_font(run, "Liberation Mono", 9)
                if line_index < len(code_lines) - 1:
                    run.add_break()
            continue

        heading_match = re.match(r"^(#{1,4})\s+(.+)$", stripped)
        if heading_match:
            level = len(heading_match.group(1))
            text = clean_text(heading_match.group(2))
            if level == 1 and not first_title_seen:
                first_title_seen = True
                index += 1
                continue
            style = {1: "Heading 1", 2: "Heading 1", 3: "Heading 2", 4: "Heading 3"}[level]
            paragraph = doc.add_paragraph(text, style=style)
            if style == "Heading 1":
                paragraph.paragraph_format.page_break_before = True
            index += 1
            continue

        if stripped.startswith("|") and index + 1 < len(lines) and re.match(r"^\s*\|?\s*:?-{3,}", lines[index + 1]):
            table_lines = [lines[index], lines[index + 1]]
            index += 2
            while index < len(lines) and lines[index].strip().startswith("|"):
                table_lines.append(lines[index])
                index += 1
            add_markdown_table(doc, table_lines)
            continue

        bullet_match = re.match(r"^-\s+(.+)$", stripped)
        if bullet_match:
            add_bullet_paragraph(doc, bullet_match.group(1))
            index += 1
            continue

        number_match = re.match(r"^(\d+)\.\s+(.+)$", stripped)
        if number_match:
            add_numbered_paragraph(doc, number_match.group(1), number_match.group(2))
            index += 1
            continue

        paragraph_lines = [raw]
        index += 1
        while index < len(lines):
            nxt = lines[index]
            nxt_stripped = nxt.strip()
            if not nxt_stripped:
                break
            if re.match(r"^(#{1,4})\s+", nxt_stripped):
                break
            if nxt_stripped.startswith("|") or nxt_stripped.startswith("```"):
                break
            if re.match(r"^-\s+", nxt_stripped) or re.match(r"^\d+\.\s+", nxt_stripped):
                break
            paragraph_lines.append(nxt)
            index += 1

        paragraph = doc.add_paragraph()
        for part_index, part in enumerate(paragraph_lines):
            forced_break = part.endswith("  ")
            add_inline(paragraph, part.strip())
            if forced_break:
                paragraph.add_run().add_break()
            elif part_index < len(paragraph_lines) - 1:
                paragraph.add_run(" ")

        label = re.sub(r"[*`]", "", clean_text(" ".join(paragraph_lines))).strip()
        if label in {"Flujo principal", "Alternativas y excepciones"}:
            paragraph.paragraph_format.keep_with_next = True


def set_update_fields(doc: Document) -> None:
    settings = doc.settings._element
    update = settings.find(qn("w:updateFields"))
    if update is None:
        update = OxmlElement("w:updateFields")
        settings.append(update)
    update.set(qn("w:val"), "true")


def build_docx(markdown_path: Path, output_path: Path, diagram_path: Path) -> None:
    markdown = markdown_path.read_text(encoding="utf-8")
    create_navigation_diagram(diagram_path)

    doc = Document()
    configure_page(doc)
    configure_styles(doc)
    doc.core_properties.title = "Escenarios de casos de uso y diseño de interfaces"
    doc.core_properties.subject = "Sistema de Reclutamiento UCB"
    doc.core_properties.author = "Proyecto Sistema de Reclutamiento UCB"
    doc.core_properties.keywords = "casos de uso, interfaces, reclutamiento, UCB"
    doc.core_properties.comments = "Especificación funcional y diseño de respuestas de interfaz"

    add_cover(doc)
    add_document_toc(doc)
    markdown_to_docx(doc, markdown, diagram_path)
    set_update_fields(doc)

    output_path.parent.mkdir(parents=True, exist_ok=True)
    doc.save(output_path)


def main() -> None:
    parser = argparse.ArgumentParser(description="Generate the editable use-cases DOCX.")
    parser.add_argument("markdown", type=Path)
    parser.add_argument("output", type=Path)
    parser.add_argument("diagram", type=Path)
    args = parser.parse_args()
    build_docx(args.markdown.resolve(), args.output.resolve(), args.diagram.resolve())


if __name__ == "__main__":
    main()
