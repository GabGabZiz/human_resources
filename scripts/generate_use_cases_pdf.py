from __future__ import annotations

import argparse
import html
import re
from pathlib import Path

from reportlab.lib import colors
from reportlab.lib.enums import TA_CENTER, TA_JUSTIFY, TA_LEFT, TA_RIGHT
from reportlab.lib.pagesizes import A4
from reportlab.lib.styles import ParagraphStyle, getSampleStyleSheet
from reportlab.lib.units import mm
from reportlab.pdfbase.pdfmetrics import stringWidth
from reportlab.platypus import (
    BaseDocTemplate,
    Flowable,
    Frame,
    HRFlowable,
    KeepTogether,
    LongTable,
    NextPageTemplate,
    PageBreak,
    PageTemplate,
    Paragraph,
    Spacer,
    Table,
    TableStyle,
)
from reportlab.platypus.tableofcontents import TableOfContents


PURPLE = colors.HexColor("#35118A")
PURPLE_DARK = colors.HexColor("#24105E")
PURPLE_PALE = colors.HexColor("#F0ECFA")
NAVY = colors.HexColor("#202136")
MUTED = colors.HexColor("#646779")
GOLD = colors.HexColor("#F5C518")
LINE = colors.HexColor("#DADCE5")
ROW_ALT = colors.HexColor("#F7F7FA")
WHITE = colors.white

PAGE_WIDTH, PAGE_HEIGHT = A4
LEFT_MARGIN = 18 * mm
RIGHT_MARGIN = 18 * mm
TOP_MARGIN = 22 * mm
BOTTOM_MARGIN = 18 * mm
CONTENT_WIDTH = PAGE_WIDTH - LEFT_MARGIN - RIGHT_MARGIN


def clean_text(value: str) -> str:
    """Normalize punctuation that is fragile in standard PDF fonts."""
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


def inline_markup(value: str) -> str:
    value = clean_text(value.strip())
    value = html.escape(value, quote=False)
    value = re.sub(r"`([^`]+)`", r"<font name='Courier'>\1</font>", value)
    value = re.sub(r"\*\*([^*]+)\*\*", r"<b>\1</b>", value)
    value = re.sub(r"(?<!\*)\*([^*]+)\*(?!\*)", r"<i>\1</i>", value)
    return value


def make_styles() -> dict[str, ParagraphStyle]:
    sample = getSampleStyleSheet()
    styles: dict[str, ParagraphStyle] = {}
    styles["cover_kicker"] = ParagraphStyle(
        "CoverKicker",
        parent=sample["Normal"],
        fontName="Helvetica-Bold",
        fontSize=10,
        leading=13,
        textColor=PURPLE,
        alignment=TA_CENTER,
        spaceAfter=8,
        uppercase=True,
    )
    styles["cover_title"] = ParagraphStyle(
        "CoverTitle",
        parent=sample["Title"],
        fontName="Helvetica-Bold",
        fontSize=27,
        leading=32,
        textColor=NAVY,
        alignment=TA_CENTER,
        spaceAfter=13,
    )
    styles["cover_subtitle"] = ParagraphStyle(
        "CoverSubtitle",
        parent=sample["Normal"],
        fontName="Helvetica",
        fontSize=12,
        leading=17,
        textColor=MUTED,
        alignment=TA_CENTER,
        spaceAfter=8,
    )
    styles["cover_meta"] = ParagraphStyle(
        "CoverMeta",
        parent=sample["Normal"],
        fontName="Helvetica",
        fontSize=9,
        leading=13,
        textColor=MUTED,
        alignment=TA_CENTER,
    )
    styles["h1"] = ParagraphStyle(
        "H1",
        parent=sample["Heading1"],
        fontName="Helvetica-Bold",
        fontSize=19,
        leading=23,
        textColor=PURPLE_DARK,
        spaceBefore=2,
        spaceAfter=10,
        keepWithNext=True,
    )
    styles["h2"] = ParagraphStyle(
        "H2",
        parent=sample["Heading2"],
        fontName="Helvetica-Bold",
        fontSize=15,
        leading=19,
        textColor=PURPLE_DARK,
        spaceBefore=5,
        spaceAfter=9,
        keepWithNext=True,
    )
    styles["h3"] = ParagraphStyle(
        "H3",
        parent=sample["Heading3"],
        fontName="Helvetica-Bold",
        fontSize=11.5,
        leading=15,
        textColor=NAVY,
        borderColor=PURPLE,
        borderWidth=0,
        borderPadding=(0, 0, 3, 0),
        spaceBefore=10,
        spaceAfter=6,
        keepWithNext=True,
    )
    styles["screen"] = ParagraphStyle(
        "ScreenHeading",
        parent=sample["Heading4"],
        fontName="Helvetica-Bold",
        fontSize=10,
        leading=13,
        textColor=PURPLE_DARK,
        spaceBefore=7,
        spaceAfter=4,
        keepWithNext=True,
    )
    styles["body"] = ParagraphStyle(
        "Body",
        parent=sample["BodyText"],
        fontName="Helvetica",
        fontSize=9.2,
        leading=13.4,
        textColor=NAVY,
        alignment=TA_JUSTIFY,
        spaceAfter=7,
        allowWidows=0,
        allowOrphans=0,
    )
    styles["bullet"] = ParagraphStyle(
        "Bullet",
        parent=styles["body"],
        leftIndent=13,
        firstLineIndent=-8,
        bulletIndent=4,
        alignment=TA_LEFT,
        spaceAfter=4,
    )
    styles["number"] = ParagraphStyle(
        "Number",
        parent=styles["body"],
        leftIndent=17,
        firstLineIndent=-13,
        alignment=TA_LEFT,
        spaceAfter=4,
    )
    styles["table_header"] = ParagraphStyle(
        "TableHeader",
        parent=sample["Normal"],
        fontName="Helvetica-Bold",
        fontSize=7.3,
        leading=9.3,
        textColor=WHITE,
        alignment=TA_LEFT,
    )
    styles["table_cell"] = ParagraphStyle(
        "TableCell",
        parent=sample["Normal"],
        fontName="Helvetica",
        fontSize=7.2,
        leading=9.4,
        textColor=NAVY,
        alignment=TA_LEFT,
        splitLongWords=True,
    )
    styles["toc_title"] = ParagraphStyle(
        "TOCTitle",
        parent=styles["h1"],
        fontSize=18,
        spaceAfter=14,
    )
    styles["toc0"] = ParagraphStyle(
        "TOC0",
        fontName="Helvetica-Bold",
        fontSize=9.2,
        leading=11,
        textColor=PURPLE_DARK,
        leftIndent=0,
        firstLineIndent=0,
        spaceBefore=1,
    )
    styles["toc1"] = ParagraphStyle(
        "TOC1",
        fontName="Helvetica",
        fontSize=7.6,
        leading=9.2,
        textColor=NAVY,
        leftIndent=12,
        firstLineIndent=0,
    )
    styles["caption"] = ParagraphStyle(
        "Caption",
        parent=sample["Normal"],
        fontName="Helvetica-Oblique",
        fontSize=7.5,
        leading=10,
        textColor=MUTED,
        alignment=TA_CENTER,
        spaceBefore=4,
        spaceAfter=10,
    )
    return styles


class AcademicDocTemplate(BaseDocTemplate):
    def __init__(self, filename: str, **kwargs):
        super().__init__(filename, **kwargs)
        self._heading_seq = 0
        frame = Frame(
            LEFT_MARGIN,
            BOTTOM_MARGIN,
            CONTENT_WIDTH,
            PAGE_HEIGHT - TOP_MARGIN - BOTTOM_MARGIN,
            id="body",
            leftPadding=0,
            rightPadding=0,
            topPadding=0,
            bottomPadding=0,
        )
        self.addPageTemplates(
            [
                PageTemplate(id="cover", frames=[frame], onPage=draw_cover_page),
                PageTemplate(id="body", frames=[frame], onPage=draw_body_page),
            ]
        )

    def beforeDocument(self):
        self._heading_seq = 0

    def afterFlowable(self, flowable):
        if not isinstance(flowable, Paragraph):
            return
        style_name = flowable.style.name
        if style_name not in {"H1", "H2", "H3"}:
            return
        level = {"H1": 0, "H2": 1, "H3": 2}[style_name]
        text = flowable.getPlainText()
        self._heading_seq += 1
        key = f"heading-{self._heading_seq}"
        self.canv.bookmarkPage(key)
        self.canv.addOutlineEntry(text, key, level=level, closed=False)
        self.notify("TOCEntry", (level, text, self.page, key))


def draw_ucb_mark(canvas, cx: float, cy: float, radius: float) -> None:
    canvas.saveState()
    canvas.setFillColor(PURPLE)
    canvas.circle(cx, cy, radius, fill=1, stroke=0)
    canvas.setStrokeColor(GOLD)
    canvas.setLineWidth(2.2)
    canvas.circle(cx, cy, radius - 3, fill=0, stroke=1)
    canvas.setFillColor(WHITE)
    canvas.setFont("Helvetica-Bold", 17)
    label = "UCB"
    canvas.drawString(cx - stringWidth(label, "Helvetica-Bold", 17) / 2, cy - 6, label)
    canvas.restoreState()


def draw_cover_page(canvas, doc) -> None:
    canvas.saveState()
    canvas.setFillColor(PURPLE)
    canvas.rect(0, PAGE_HEIGHT - 26 * mm, PAGE_WIDTH, 26 * mm, fill=1, stroke=0)
    canvas.setFillColor(GOLD)
    canvas.rect(0, PAGE_HEIGHT - 27.8 * mm, PAGE_WIDTH, 1.8 * mm, fill=1, stroke=0)
    canvas.setFillColor(PURPLE_PALE)
    canvas.rect(0, 0, PAGE_WIDTH, 15 * mm, fill=1, stroke=0)
    draw_ucb_mark(canvas, PAGE_WIDTH / 2, PAGE_HEIGHT - 57 * mm, 16 * mm)
    canvas.restoreState()


def draw_body_page(canvas, doc) -> None:
    canvas.saveState()
    canvas.setStrokeColor(LINE)
    canvas.setLineWidth(0.5)
    canvas.line(LEFT_MARGIN, PAGE_HEIGHT - 14 * mm, PAGE_WIDTH - RIGHT_MARGIN, PAGE_HEIGHT - 14 * mm)
    canvas.setFillColor(MUTED)
    canvas.setFont("Helvetica", 7.5)
    canvas.drawString(LEFT_MARGIN, PAGE_HEIGHT - 11 * mm, "Universidad Católica Boliviana San Pablo")
    header = "Sistema de Reclutamiento UCB"
    canvas.drawRightString(PAGE_WIDTH - RIGHT_MARGIN, PAGE_HEIGHT - 11 * mm, header)
    canvas.setStrokeColor(LINE)
    canvas.line(LEFT_MARGIN, 12 * mm, PAGE_WIDTH - RIGHT_MARGIN, 12 * mm)
    canvas.setFillColor(MUTED)
    canvas.drawString(LEFT_MARGIN, 8 * mm, "Escenarios de casos de uso y diseño de interfaces")
    canvas.drawRightString(PAGE_WIDTH - RIGHT_MARGIN, 8 * mm, f"Página {doc.page}")
    canvas.restoreState()


class NavigationDiagram(Flowable):
    def __init__(self, width: float, height: float = 112 * mm):
        super().__init__()
        self.width = width
        self.height = height

    def draw_box(self, canvas, x, y, w, h, label, fill=WHITE, stroke=LINE, font_size=7.2):
        canvas.setFillColor(fill)
        canvas.setStrokeColor(stroke)
        canvas.setLineWidth(0.7)
        canvas.roundRect(x, y, w, h, 4, fill=1, stroke=1)
        canvas.setFillColor(NAVY)
        canvas.setFont("Helvetica-Bold", font_size)
        words = label.split()
        lines: list[str] = []
        current = ""
        for word in words:
            test = f"{current} {word}".strip()
            if stringWidth(test, "Helvetica-Bold", font_size) <= w - 8:
                current = test
            else:
                if current:
                    lines.append(current)
                current = word
        if current:
            lines.append(current)
        total = len(lines) * (font_size + 2)
        ty = y + h / 2 + total / 2 - font_size
        for line in lines:
            canvas.drawCentredString(x + w / 2, ty, line)
            ty -= font_size + 2

    def arrow(self, canvas, x1, y1, x2, y2):
        canvas.setStrokeColor(MUTED)
        canvas.setFillColor(MUTED)
        canvas.setLineWidth(0.8)
        canvas.line(x1, y1, x2, y2)
        angle = 4
        if abs(x2 - x1) >= abs(y2 - y1):
            direction = 1 if x2 >= x1 else -1
            canvas.line(x2, y2, x2 - direction * angle, y2 + angle / 2)
            canvas.line(x2, y2, x2 - direction * angle, y2 - angle / 2)
        else:
            direction = 1 if y2 >= y1 else -1
            canvas.line(x2, y2, x2 + angle / 2, y2 - direction * angle)
            canvas.line(x2, y2, x2 - angle / 2, y2 - direction * angle)

    def draw(self):
        c = self.canv
        c.saveState()
        w = self.width
        box_w = 33 * mm
        box_h = 12 * mm
        gap = (w - 4 * box_w) / 3
        xs = [i * (box_w + gap) for i in range(4)]
        y_top = self.height - 22 * mm
        y_mid = self.height - 52 * mm
        y_low = self.height - 82 * mm

        self.draw_box(c, xs[0], y_top, box_w, box_h, "Inicio de sesión", PURPLE_PALE, PURPLE)
        self.draw_box(c, xs[1], y_top, box_w, box_h, "Convocatorias", PURPLE_PALE, PURPLE)
        self.draw_box(c, xs[2], y_top, box_w, box_h, "Postulaciones", PURPLE_PALE, PURPLE)
        self.draw_box(c, xs[3], y_top, box_w, box_h, "Detalle y línea de tiempo", PURPLE_PALE, PURPLE)
        for i in range(3):
            self.arrow(c, xs[i] + box_w, y_top + box_h / 2, xs[i + 1], y_top + box_h / 2)

        self.draw_box(c, xs[0], y_mid, box_w, box_h, "Candidatos")
        self.draw_box(c, xs[1], y_mid, box_w, box_h, "Perfil del candidato")
        self.draw_box(c, xs[2], y_mid, box_w, box_h, "Ranking y selección")
        self.draw_box(c, xs[3], y_mid, box_w, box_h, "Crear terna")
        self.arrow(c, xs[1] + box_w / 2, y_top, xs[0] + box_w / 2, y_mid + box_h)
        self.arrow(c, xs[0] + box_w, y_mid + box_h / 2, xs[1], y_mid + box_h / 2)
        self.arrow(c, xs[2] + box_w / 2, y_top, xs[2] + box_w / 2, y_mid + box_h)
        self.arrow(c, xs[2] + box_w, y_mid + box_h / 2, xs[3], y_mid + box_h / 2)

        self.draw_box(c, xs[0], y_low, box_w, box_h, "Dashboard por convocatoria")
        self.draw_box(c, xs[1], y_low, box_w, box_h, "Control de acceso")
        self.draw_box(c, xs[2], y_low, box_w, box_h, "Auditoría")
        self.draw_box(c, xs[3], y_low, box_w, box_h, "Retención")
        self.arrow(c, xs[1] + box_w / 2, y_top, xs[0] + box_w / 2, y_low + box_h)
        self.arrow(c, xs[1] + box_w, y_low + box_h / 2, xs[2], y_low + box_h / 2)
        self.arrow(c, xs[2] + box_w, y_low + box_h / 2, xs[3], y_low + box_h / 2)

        c.setFillColor(MUTED)
        c.setFont("Helvetica", 7)
        c.drawCentredString(w / 2, 5 * mm, "Navegación funcional propuesta para los flujos de reclutamiento, decisión y gobierno")
        c.restoreState()


def parse_table(lines: list[str], styles: dict[str, ParagraphStyle]) -> LongTable:
    rows: list[list[str]] = []
    for index, line in enumerate(lines):
        cells = [cell.strip() for cell in line.strip().strip("|").split("|")]
        if index == 1 and all(re.fullmatch(r":?-{3,}:?", cell) for cell in cells):
            continue
        rows.append(cells)

    header_text = [clean_text(cell) for cell in rows[0]]
    if "Situación actual" in " ".join(header_text):
        widths = [13 * mm, 35 * mm, 25 * mm, 32 * mm, 65 * mm]
    elif len(rows[0]) == 3:
        widths = [35 * mm, 67 * mm, 68 * mm]
    elif len(rows[0]) == 4:
        widths = [34 * mm, 46 * mm, 44 * mm, 46 * mm]
    else:
        widths = [CONTENT_WIDTH / len(rows[0])] * len(rows[0])

    data = []
    for row_index, row in enumerate(rows):
        style = styles["table_header"] if row_index == 0 else styles["table_cell"]
        data.append(
            [Paragraph(inline_markup(cell.replace("/", "/ ")), style) for cell in row]
        )

    table = LongTable(data, colWidths=widths, repeatRows=1, hAlign="LEFT", splitByRow=1)
    table.setStyle(
        TableStyle(
            [
                ("BACKGROUND", (0, 0), (-1, 0), PURPLE),
                ("TEXTCOLOR", (0, 0), (-1, 0), WHITE),
                ("VALIGN", (0, 0), (-1, -1), "TOP"),
                ("LEFTPADDING", (0, 0), (-1, -1), 5),
                ("RIGHTPADDING", (0, 0), (-1, -1), 5),
                ("TOPPADDING", (0, 0), (-1, -1), 5),
                ("BOTTOMPADDING", (0, 0), (-1, -1), 5),
                ("GRID", (0, 0), (-1, -1), 0.35, LINE),
                ("ROWBACKGROUNDS", (0, 1), (-1, -1), [WHITE, ROW_ALT]),
            ]
        )
    )
    return table


def markdown_to_story(markdown_text: str, styles: dict[str, ParagraphStyle]) -> list:
    lines = markdown_text.splitlines()
    story: list = []
    index = 0
    first_h1_seen = False
    section_count = 0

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
            story.append(Spacer(1, 3 * mm))
            story.append(NavigationDiagram(CONTENT_WIDTH))
            story.append(Paragraph("Figura 1. Arquitectura de navegación propuesta.", styles["caption"]))
            continue

        if stripped.startswith("```"):
            index += 1
            code_lines: list[str] = []
            while index < len(lines) and not lines[index].strip().startswith("```"):
                code_lines.append(lines[index])
                index += 1
            index += 1
            code = "<br/>".join(html.escape(clean_text(line)) for line in code_lines)
            story.append(Paragraph(f"<font name='Courier'>{code}</font>", styles["body"]))
            continue

        heading_match = re.match(r"^(#{1,4})\s+(.+)$", stripped)
        if heading_match:
            level = len(heading_match.group(1))
            text = inline_markup(heading_match.group(2))
            if level == 1 and not first_h1_seen:
                first_h1_seen = True
                index += 1
                continue
            if level == 2:
                section_count += 1
                if section_count > 1:
                    story.append(PageBreak())
                story.append(Paragraph(text, styles["h1"]))
                story.append(HRFlowable(width="100%", thickness=1.2, color=GOLD, spaceAfter=8))
            elif level == 3:
                story.append(Paragraph(text, styles["h2"]))
            elif level == 4:
                story.append(Paragraph(text, styles["screen"]))
            else:
                story.append(Paragraph(text, styles["h1"]))
            index += 1
            continue

        if stripped.startswith("|") and index + 1 < len(lines) and re.match(r"^\s*\|?\s*:?-{3,}", lines[index + 1]):
            table_lines = [lines[index], lines[index + 1]]
            index += 2
            while index < len(lines) and lines[index].strip().startswith("|"):
                table_lines.append(lines[index])
                index += 1
            story.append(parse_table(table_lines, styles))
            story.append(Spacer(1, 5 * mm))
            continue

        bullet_match = re.match(r"^-\s+(.+)$", stripped)
        if bullet_match:
            story.append(Paragraph(inline_markup(bullet_match.group(1)), styles["bullet"], bulletText="-"))
            index += 1
            continue

        number_match = re.match(r"^(\d+)\.\s+(.+)$", stripped)
        if number_match:
            number = number_match.group(1)
            story.append(Paragraph(f"<b>{number}.</b> {inline_markup(number_match.group(2))}", styles["number"]))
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

        parts: list[str] = []
        for part in paragraph_lines:
            forced_break = part.endswith("  ")
            parts.append(inline_markup(part))
            if forced_break:
                parts.append("<br/>")
            else:
                parts.append(" ")
        paragraph = "".join(parts).strip()
        story.append(Paragraph(paragraph, styles["body"]))

    return story


def build_pdf(markdown_path: Path, output_path: Path) -> None:
    styles = make_styles()
    output_path.parent.mkdir(parents=True, exist_ok=True)
    markdown_text = markdown_path.read_text(encoding="utf-8")

    doc = AcademicDocTemplate(
        str(output_path),
        pagesize=A4,
        leftMargin=LEFT_MARGIN,
        rightMargin=RIGHT_MARGIN,
        topMargin=TOP_MARGIN,
        bottomMargin=BOTTOM_MARGIN,
        title="Escenarios de casos de uso y diseño de interfaces",
        author="Proyecto Sistema de Reclutamiento UCB",
        subject="Especificación funcional y diseño de respuestas de interfaz",
        creator="Codex",
    )

    cover = [
        Spacer(1, 70 * mm),
        Paragraph("UNIVERSIDAD CATÓLICA BOLIVIANA SAN PABLO", styles["cover_kicker"]),
        Paragraph("Escenarios de casos de uso<br/>y diseño de interfaces", styles["cover_title"]),
        Paragraph(
            "Sistema de Reclutamiento y Organización de Currículums",
            styles["cover_subtitle"],
        ),
        Spacer(1, 6 * mm),
        Table(
            [[Paragraph("Documento de especificación funcional y de interacción", styles["cover_meta"])],
             [Paragraph("Basado en el documento académico y el repositorio human_resources", styles["cover_meta"])]],
            colWidths=[120 * mm],
            hAlign="CENTER",
            style=TableStyle(
                [
                    ("BACKGROUND", (0, 0), (-1, -1), PURPLE_PALE),
                    ("BOX", (0, 0), (-1, -1), 0.6, LINE),
                    ("TOPPADDING", (0, 0), (-1, -1), 7),
                    ("BOTTOMPADDING", (0, 0), (-1, -1), 7),
                ]
            ),
        ),
        Spacer(1, 14 * mm),
        Paragraph("La Paz, Bolivia - 2026", styles["cover_meta"]),
        NextPageTemplate("body"),
        PageBreak(),
    ]

    toc = TableOfContents()
    toc.levelStyles = [styles["toc0"], styles["toc1"]]
    front_matter = [
        Paragraph("Contenido", styles["toc_title"]),
        HRFlowable(width="100%", thickness=1.2, color=GOLD, spaceAfter=10),
        toc,
        PageBreak(),
    ]

    story = cover + front_matter + markdown_to_story(markdown_text, styles)
    doc.multiBuild(story)


def main() -> None:
    parser = argparse.ArgumentParser(description="Generate the academic use-cases PDF.")
    parser.add_argument("markdown", type=Path)
    parser.add_argument("output", type=Path)
    args = parser.parse_args()
    build_pdf(args.markdown.resolve(), args.output.resolve())


if __name__ == "__main__":
    main()
