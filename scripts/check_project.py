#!/usr/bin/env python3
"""Fail early on missing files, invalid XML, metadata drift, and source issues."""
from pathlib import Path
import json
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[1]

def main():
    metadata = json.loads((ROOT / 'project.json').read_text())
    assert metadata['authors'] == ['Allen Jacob Corpuz', 'Hassan Maricor']
    assert metadata['section'] == 'TA31' and metadata['course_code'] == 'CS0011'
    assert metadata['adviser'] == 'Professor Michelle Constantino'
    assert 'date' not in metadata
    required = ['settings.gradle', 'build.gradle', 'gradle.properties', 'app/build.gradle',
                'app/src/main/AndroidManifest.xml', 'scripts/make_report.py',
                'scripts/package_submission.py', 'scripts/collect_evidence.py',
                'README.md', 'docs/DEMO_GUIDE.md', 'docs/REQUIREMENTS.md']
    for filename in required:
        assert (ROOT / filename).is_file(), f'Missing {filename}'
    for path in ROOT.glob('app/src/**/*.xml'):
        ET.parse(path)
    ns = '{http://schemas.android.com/apk/res/android}'
    manifest = ET.parse(ROOT / 'app/src/main/AndroidManifest.xml').getroot()
    assert not manifest.findall('uses-permission'), 'This offline app needs no permissions'
    assert manifest.find('application').get(ns + 'allowBackup') == 'false'
    expected_java = ['Task.java', 'TaskRules.java', 'TaskStore.java', 'MainActivity.java']
    for name in expected_java:
        assert (ROOT / 'app/src/main/java/edu/cs0011/studytrack' / name).is_file()
    print('PASS: project structure, XML, offline manifest and submission identity')

if __name__ == '__main__':
    main()
