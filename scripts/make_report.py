#!/usr/bin/env python3
"""Create the submission report. Real screenshots and passing evidence are mandatory."""
from pathlib import Path
import argparse
import hashlib
import json
from docx import Document
from docx.shared import Inches, Pt, RGBColor
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.enum.table import WD_TABLE_ALIGNMENT, WD_CELL_VERTICAL_ALIGNMENT
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from PIL import Image

ROOT = Path(__file__).resolve().parents[1]

def configure(doc):
    sec = doc.sections[0]
    sec.page_width, sec.page_height = Inches(8.5), Inches(11)
    sec.top_margin = sec.bottom_margin = sec.left_margin = sec.right_margin = Inches(1)
    sec.header_distance = sec.footer_distance = Inches(.45)
    sec.different_first_page_header_footer = True
    for style in doc.styles:
        if style.type == 1 or style.type == 2:
            style.font.name = 'Calibri'
            style.font.size = Pt(11)
            style.font.color.rgb = RGBColor(0, 0, 0)
            rf = style.element.get_or_add_rPr()
            fonts = rf.find(qn('w:rFonts'))
            if fonts is None:
                fonts = OxmlElement('w:rFonts'); rf.insert(0, fonts)
            for k in ['ascii', 'hAnsi', 'eastAsia', 'cs']:
                fonts.set(qn('w:' + k), 'Calibri')
            for k in ['asciiTheme', 'hAnsiTheme', 'eastAsiaTheme', 'cstheme']:
                fonts.attrib.pop(qn('w:' + k), None)
    # The bundled default template can contain a decorative Title rule.
    for border in list(doc.styles.element.iter(qn('w:pBdr'))):
        border.getparent().remove(border)
    base = doc.styles['Normal'].paragraph_format
    base.line_spacing = 1.08; base.space_after = Pt(6)
    for name in ['Title', 'Heading 1', 'Heading 2']:
        s = doc.styles[name]
        s.font.bold = True; s.paragraph_format.space_before = Pt(10)
        s.paragraph_format.space_after = Pt(7)
        s.paragraph_format.keep_with_next = True
    for s in ['Header', 'Footer', 'Caption']:
        doc.styles[s].font.size = Pt(11)
    footer = sec.footer.paragraphs[0]
    footer.alignment = WD_ALIGN_PARAGRAPH.CENTER
    footer.add_run('StudyTrack  |  ')
    field = OxmlElement('w:fldSimple'); field.set(qn('w:instr'), 'PAGE')
    footer._p.append(field)
    doc.core_properties.title = 'StudyTrack Final Project'
    doc.core_properties.author = 'Allen Jacob Corpuz and Hassan Maricor'
    doc.core_properties.subject = 'Mobile Programming CS0011 Section TA31'
    doc.core_properties.comments = ''

def para(doc, text, bold=False):
    p = doc.add_paragraph(); p.add_run(text).bold = bold; return p

def title(doc, text):
    return doc.add_paragraph(text, 'Heading 1')

def sub(doc, text):
    return doc.add_paragraph(text, 'Heading 2')

def page(doc):
    doc.add_page_break()

def flow(doc, name, user_input, process, output):
    sub(doc, name)
    for label, content in [('Input', user_input), ('Process', process), ('Output', output)]:
        p = doc.add_paragraph(); p.paragraph_format.space_after = Pt(3)
        p.add_run(label + ': ').bold = True; p.add_run(content)

def grid(doc, headers, rows, widths):
    table = doc.add_table(rows=1, cols=len(headers))
    table.alignment = WD_TABLE_ALIGNMENT.CENTER; table.autofit = False
    for col, width in zip(table.columns, widths): col.width = Inches(width)
    for cell, label, width in zip(table.rows[0].cells, headers, widths):
        cell.width = Inches(width); cell.text = label
        for r in cell.paragraphs[0].runs: r.bold = True
        shading = OxmlElement('w:shd'); shading.set(qn('w:fill'), 'EEEEEE'); cell._tc.get_or_add_tcPr().append(shading)
    for row in rows:
        cells = table.add_row().cells
        for cell, value, width in zip(cells, row, widths): cell.width = Inches(width); cell.text = value
    for row in table.rows:
        props = row._tr.get_or_add_trPr(); props.append(OxmlElement('w:cantSplit'))
        for cell in row.cells:
            cell.vertical_alignment = WD_CELL_VERTICAL_ALIGNMENT.CENTER
            tc = cell._tc.get_or_add_tcPr()
            borders = OxmlElement('w:tcBorders')
            for side in ['top', 'left', 'bottom', 'right']:
                b = OxmlElement('w:' + side); b.set(qn('w:val'), 'single'); b.set(qn('w:sz'), '4'); b.set(qn('w:color'), 'D9D9D9'); borders.append(b)
            tc.append(borders)
            mar = OxmlElement('w:tcMar')
            for side in ['top', 'left', 'bottom', 'right']:
                el = OxmlElement('w:' + side); el.set(qn('w:w'), '75'); el.set(qn('w:type'), 'dxa'); mar.append(el)
            tc.append(mar)
            for p in cell.paragraphs:
                p.paragraph_format.space_after = Pt(0); p.paragraph_format.line_spacing = 1.0
    return table

def figures(doc, shots, items):
    # Two inline images on one paragraph avoid using a table as a page-layout device.
    labels = doc.add_paragraph(); labels.paragraph_format.keep_with_next = True
    labels.paragraph_format.tab_stops.add_tab_stop(Inches(3.35))
    for i, (name, label, caption) in enumerate(items):
        if i: labels.add_run('\t')
        labels.add_run(label).bold = True
    image_p = doc.add_paragraph(); image_p.paragraph_format.keep_with_next = True
    image_p.paragraph_format.tab_stops.add_tab_stop(Inches(3.35))
    for i, (name, label, caption) in enumerate(items):
        if i: image_p.add_run('\t')
        image_p.add_run().add_picture(str(shots / (name + '.png')), width=Inches(2.75))
    for name, label, caption in items:
        p = doc.add_paragraph(); p.add_run(label + '. ').bold = True; p.add_run(caption)

def build(out, shots, evidence):
    m = json.loads((ROOT / 'project.json').read_text())
    doc = Document(); configure(doc)
    # Entire cover uses Calibri 11 as requested. No submission date is added.
    for _ in range(3): doc.add_paragraph()
    cover = [m['college'], m['department'], '', 'Final Project',
             m['course'] + ' ' + m['course_code'], 'Section ' + m['section'], '',
             m['title'], m['subtitle'], '', 'Submitted by', *m['authors'], '',
             'Submitted to', m['adviser']]
    for line in cover:
        p = doc.add_paragraph(line, 'Title' if line == m['title'] else 'Normal')
        p.alignment = WD_ALIGN_PARAGRAPH.CENTER
        p.paragraph_format.space_after = Pt(6)
        if line in ['Final Project', m['title'], m['subtitle']]:
            for run in p.runs: run.bold = True
    page(doc)
    title(doc, 'I. Project Description')
    para(doc, 'StudyTrack is a native Android task planning application for students who need a clear record of assignments and academic deadlines. It addresses the difficulty of tracking coursework scattered across notes and messages. Students can record a task, assign its course and priority, choose a due date, and update its completion status. The application highlights overdue work and summarizes progress by course. SQLite keeps records on the device between sessions, allowing the planner to work without an account or an internet connection.')
    title(doc, 'II. Main Features')
    features = [
      ('Dashboard', 'Students see active, overdue and completed totals, a completion percentage, and up to three upcoming active tasks ordered by due date.'),
      ('Create and edit tasks', 'Students enter a required title, course and due date, select Low, Normal or High priority, and optionally add notes. Input checks prevent blank required fields.'),
      ('Task details', 'Students open a task to view its complete due date, course, priority, status and notes, then access edit, completion and delete actions.'),
      ('Search and organize', 'Students search titles, courses and notes, filter All tasks, Active, Completed or Overdue, and sort active work by due date, priority or title.'),
      ('Complete and reopen tasks', 'Students mark tasks complete and reopen them when additional work is needed. Summary counts update after each change.'),
      ('Delete with confirmation', 'Students remove an unwanted task after confirming the action. Canceling the confirmation preserves the record.'),
      ('Progress by course', 'Students view the overall completion rate, overdue and active high priority counts, and completed versus total tasks for each course.'),
      ('Offline storage and sample tasks', 'SQLite preserves tasks locally. Students may load four clearly labeled example records from About only while their task list is empty.')]
    for i, (name, description) in enumerate(features, 1):
        p = doc.add_paragraph(); p.add_run(f'{i}. {name}. ').bold = True; p.add_run(description)
    page(doc)
    title(doc, 'III. Technology Used')
    technologies = [
      ('Programming language — Java 17', 'Java implements the application screens, immutable task model, validation rules, sorting and database operations. It was selected for its direct support in the Android SDK and its clear class structure. Android independent rules can be tested on the JVM.'),
      ('User interface — Native Android SDK', 'Activity, LinearLayout, ScrollView, EditText, Spinner, DatePickerDialog and AlertDialog provide the screens and controls. Native controls keep runtime dependencies small and provide standard keyboard, date selection and accessibility behavior. The application supports Android 8.0 and later.'),
      ('Database — SQLite', 'SQLiteOpenHelper creates a private local database and manages task records. It was selected because structured task data needs reliable persistence without a server. ContentValues and bound selection arguments handle writes and record identifiers. The database contains no account credentials.'),
      ('Build system — Gradle and Android Gradle Plugin', 'Gradle 8.11.1, Android Gradle Plugin 8.9.2, JDK 17 and Android SDK 35 compile and package the project. Fixed versions make the toolchain explicit. The output is an installable debug signed APK intended for classroom demonstration.'),
      ('Development environment — GitHub web editor and GitHub Actions', 'Source files can be managed in a GitHub repository through a browser. GitHub hosted Ubuntu runners build the app, run checks and start the Android emulator. This workflow avoids requiring a locally installed IDE or Android Studio.'),
      ('Testing and documentation — JUnit, Espresso and Python', 'JUnit checks validation, date boundaries, search, sorting and progress rules. Android instrumented tests exercise SQLite and user actions through Espresso. Android UiAutomation captures the actual application screens. Python and python-docx assemble this Calibri 11 report, and LibreOffice produces the PDF copy.')]
    for label, description in technologies:
        sub(doc, label); para(doc, description)
    page(doc)
    title(doc, 'IV. System Architecture')
    sub(doc, '1. Architecture Design')
    para(doc, 'StudyTrack uses a small layered design. The user interface calls task rules and repository operations, then redraws the visible screen from the stored records. Each layer has a defined responsibility, making the application easier to explain and test.')
    sub(doc, 'User Interface Layer')
    para(doc, 'MainActivity presents Home, Tasks, Progress and About, together with the task editor and details dialog. It collects input, displays validation messages, confirms deletion and preserves the current page, search, filter and unsaved form fields during activity recreation.')
    sub(doc, 'Application Logic Layer')
    para(doc, 'Task represents an immutable task record. TaskRules validates field lengths, required values, due dates and priorities; filters and orders records; and calculates completion totals. A task is overdue only when it is incomplete and its due date is earlier than the device local calendar date. Work due today is not overdue.')
    sub(doc, 'Database Layer and Interaction')
    para(doc, 'TaskStore extends SQLiteOpenHelper and owns all create, read, update and delete operations. It validates records before saving, uses parameter binding and closes result cursors. The UI requests an operation, the rules check it, and the repository commits it to SQLite. The UI then reloads records and recalculates summaries. No remote server participates in this flow.')
    sub(doc, 'Task Data Model')
    grid(doc, ['Field', 'Type', 'Purpose'], [
        ('id', 'INTEGER', 'Primary key generated by SQLite'),
        ('title', 'TEXT', 'Required task title, up to 80 characters'),
        ('course', 'TEXT', 'Required course, up to 60 characters'),
        ('notes', 'TEXT', 'Optional notes, up to 500 characters'),
        ('due_date', 'TEXT', 'ISO calendar date stored as YYYY-MM-DD'),
        ('priority', 'INTEGER', '0 Low, 1 Normal, 2 High'),
        ('completed', 'INTEGER', '0 Active, 1 Completed')], [1.15, .95, 4.4])
    page(doc)
    title(doc, 'IV. System Architecture')
    sub(doc, '2. Sample Data Flow')
    flow(doc, 'Create or edit a task', 'The student enters a title and course, chooses a due date and priority, and optionally supplies notes.',
         'The UI checks required fields. TaskRules validates the record. TaskStore inserts a new row or updates the selected row using its ID.',
         'The task appears with its saved values, and dashboard and progress totals update.')
    flow(doc, 'Search and filter tasks', 'The student enters a search phrase and selects a status filter and sort option.',
         'TaskStore reads records. TaskRules compares the phrase with titles, courses and notes, applies the selected status rule and orders matching records.',
         'The Tasks screen shows the matching records or a clear empty result message.')
    flow(doc, 'Complete or reopen a task', 'The student opens task details and selects Mark complete or Reopen task.',
         'TaskStore updates the completion flag for that record. The application reloads the task list and recalculates completion and overdue counts.',
         'The updated status and revised summaries appear. Completed tasks are excluded from overdue work.')
    flow(doc, 'Delete a task', 'The student selects Delete task and then confirms Delete.',
         'The application requests confirmation before TaskStore removes the row with the selected ID. Choosing Cancel makes no database change.',
         'The deleted task disappears and totals update. Cancel leaves the task available.')
    flow(doc, 'View course progress', 'The student opens Progress.',
         'The application counts all records and completed records, calculates the rounded completion percentage, and groups counts by course.',
         'The application displays completion progress, attention counts and each course summary. An empty database displays zero percent.')
    para(doc, 'Scope: StudyTrack is a personal device based planner. It does not provide account roles, cloud synchronization, file export or background notifications. Clearing app storage or uninstalling removes its locally stored tasks.')
    pairs = [
      [('01-home', 'Figure 1 Home', 'The dashboard summarizes task status and shows the next active deadlines.'),
       ('02-tasks', 'Figure 2 Tasks', 'Search, status filters and sorting organize the saved tasks.')],
      [('03-editor', 'Figure 3 Task editor', 'The editor collects the title, course, due date, priority and optional notes.'),
       ('04-details', 'Figure 4 Task details', 'The details dialog provides actions to complete, edit or delete a selected task.')],
      [('05-progress', 'Figure 5 Progress', 'Overall completion and course totals summarize the saved work.'),
       ('06-about', 'Figure 6 About', 'The About screen identifies the project team and explains local storage and sample tasks.')],
      [('07-empty', 'Figure 7 Empty state', 'The first launch guides the student to add a task or try the examples from About.')]
    ]
    for i, pair in enumerate(pairs):
        page(doc); title(doc, 'V. Screenshots')
        if i == 0:
            para(doc, 'The following images were captured from StudyTrack running in the Android emulator. Example task records are used to demonstrate the available screens.')
        figures(doc, shots, pair)
        if i == 3:
            sub(doc, 'Verification')
            para(doc, f"The build associated with this report passed {evidence['unit_tests']['tests']} JVM unit tests and {evidence['device_tests']['tests']} Android instrumented tests on API {evidence['device_api']}. The submission includes the XML results, screenshot hashes and APK checksum in its evidence files.")
    out.parent.mkdir(parents=True, exist_ok=True); doc.save(out)

def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--dist', type=Path, default=ROOT / 'dist')
    args = parser.parse_args(); dist = args.dist
    evidence = json.loads((dist / 'evidence.json').read_text())
    assert evidence['status'] == 'passed'
    expected = {f'{n}.png' for n in ['01-home','02-tasks','03-editor','04-details','05-progress','06-about','07-empty']}
    assert {item['file'] for item in evidence['screenshots']} == expected
    for item in evidence['screenshots']:
        path = dist / 'screenshots' / item['file']
        assert hashlib.sha256(path.read_bytes()).hexdigest() == item['sha256'], path
        with Image.open(path) as image: image.verify()
    out = dist / 'StudyTrack_Final_Report.docx'
    build(out, dist / 'screenshots', evidence)
    print(out)

if __name__ == '__main__': main()
