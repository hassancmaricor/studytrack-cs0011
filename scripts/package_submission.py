#!/usr/bin/env python3
"""Verify report formatting and build one submission ZIP from successful CI outputs."""
from pathlib import Path
import hashlib
import json
import shutil
import zipfile
from docx import Document
from lxml import etree
from pypdf import PdfReader

ROOT = Path(__file__).resolve().parents[1]
DIST = ROOT / 'dist'

def main():
    report = DIST / 'StudyTrack_Final_Report.docx'
    doc = Document(report)
    texts = '\n'.join(p.text for p in doc.paragraphs)
    for expected in ['I. Project Description', 'II. Main Features', 'III. Technology Used',
                     'IV. System Architecture', 'V. Screenshots', 'Allen Jacob Corpuz',
                     'Hassan Maricor', 'Section TA31', 'Professor Michelle Constantino']:
        assert expected in texts, expected
    assert len(doc.inline_shapes) == 7, 'The final report needs seven genuine app screenshots'
    for style in ['Normal', 'Title', 'Heading 1', 'Heading 2', 'Footer']:
        assert doc.styles[style].font.name == 'Calibri'
        assert doc.styles[style].font.size.pt == 11
    assert 'placeholder' not in texts.lower() and 'fixture' not in texts.lower()
    with zipfile.ZipFile(report) as archive:
        root = etree.fromstring(archive.read('word/document.xml'))
        ns = {'w': 'http://schemas.openxmlformats.org/wordprocessingml/2006/main'}
        assert all(value == '22' for value in root.xpath('//w:sz/@w:val', namespaces=ns))
    pdf = PdfReader(DIST / 'StudyTrack_Final_Report.pdf')
    assert len(pdf.pages) == 9, f'Unexpected page count {len(pdf.pages)}; inspect the document layout'
    for i, page in enumerate(pdf.pages, 1):
        assert page.extract_text().strip(), f'Blank page {i}'
    assert 'I. Project Description' in pdf.pages[1].extract_text()
    for i in range(5, 9):
        assert 'V. Screenshots' in pdf.pages[i].extract_text(), f'Screenshot page overflow at {i+1}'
    apk = ROOT / 'app/build/outputs/apk/debug/app-debug.apk'
    evidence = json.loads((DIST / 'evidence.json').read_text())
    assert hashlib.sha256(apk.read_bytes()).hexdigest() == evidence['apk_sha256']
    shutil.copy2(apk, DIST / 'StudyTrack.apk')
    for source, target in [('docs/DEMO_GUIDE.md', 'Demo_and_Defense_Guide.md'),
                           ('docs/REQUIREMENTS.md', 'Requirements_Checklist.md'),
                           ('docs/USER_GUIDE.md', 'User_Guide.md')]:
        shutil.copy2(ROOT / source, DIST / target)
    source_zip = DIST / 'StudyTrack_Source.zip'
    with zipfile.ZipFile(source_zip, 'w', zipfile.ZIP_DEFLATED) as z:
        for path in sorted(ROOT.rglob('*')):
            relative = path.relative_to(ROOT)
            if not path.is_file() or any(part in {'.git', '.gradle', 'build', 'dist', '__pycache__', '.idea'} for part in relative.parts):
                continue
            if path.name == 'local.properties' or path.suffix in {'.jks', '.keystore'}: continue
            z.write(path, str(Path('StudyTrack') / relative))
    (DIST / 'READ_ME_FIRST.txt').write_text(
        'STUDYTRACK FINAL PROJECT\nAllen Jacob Corpuz and Hassan Maricor\n'
        'Mobile Programming CS0011 | TA31 | Professor Michelle Constantino\n\n'
        'SUBMIT: StudyTrack_Final_Report.docx (or its PDF if requested), StudyTrack.apk, '
        'and StudyTrack_Source.zip. Keep the remaining evidence and guides for demonstration.\n\n'
        'APK: Debug signed classroom build for Android 8.0 or later. Install on an Android '
        'phone only if you wish to demonstrate it there. No Android Studio is required. '
        'For emulator evidence, open screenshots/ and evidence.json.\n\n'
        'The report uses Calibri 11 and has no submission date. The PDF may use the metrically '
        'compatible Carlito substitute on the Linux build host.\n\n'
        'Read Demo_and_Defense_Guide.md before presenting. A successful CI run verifies the '
        'automated checks included here; it cannot determine an instructor grade.\n')
    checksum_paths = sorted(p for p in DIST.rglob('*') if p.is_file()
                            and p.name not in {'SHA256SUMS.txt', 'StudyTrack_Submission.zip'})
    checksums = ''.join(hashlib.sha256(p.read_bytes()).hexdigest() + '  ' + p.relative_to(DIST).as_posix() + '\n'
                        for p in checksum_paths)
    (DIST / 'SHA256SUMS.txt').write_text(checksums)
    output = DIST / 'StudyTrack_Submission.zip'
    with zipfile.ZipFile(output, 'w', zipfile.ZIP_DEFLATED) as z:
        for path in sorted(DIST.rglob('*')):
            if path.is_file() and path != output:
                z.write(path, path.relative_to(DIST).as_posix())
    print('PASS: nine report pages, seven screenshots, Calibri 11 and verified APK checksum')
    print(output)

if __name__ == '__main__': main()
