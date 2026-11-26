#!/usr/bin/env python3
"""Collect genuine device screenshots and passing machine-readable test reports."""
from pathlib import Path
import hashlib
import json
import os
import shutil
import subprocess
import xml.etree.ElementTree as ET
from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
SHOTS = ['01-home', '02-tasks', '03-editor', '04-details', '05-progress', '06-about', '07-empty']

def sha(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()

def report_totals(paths):
    totals = dict(tests=0, failures=0, errors=0, skipped=0)
    for path in paths:
        element = ET.parse(path).getroot()
        suites = [element] if element.tag == 'testsuite' else element.findall('.//testsuite')
        for suite in suites:
            for key in totals:
                totals[key] += int(suite.get(key, 0))
    return totals

def main():
    out = ROOT / 'dist'
    screenshots = out / 'screenshots'
    screenshots.mkdir(parents=True, exist_ok=True)
    images = []
    for name in SHOTS:
        path = screenshots / (name + '.png')
        subprocess.run(['adb', 'pull', '/data/local/tmp/studytrack-screenshots/' + name + '.png',
                        str(path)], check=True)
        with Image.open(path) as img:
            assert img.format == 'PNG' and img.width >= 320 and img.height > img.width, name
            assert img.convert('L').getextrema()[0] != img.convert('L').getextrema()[1], name
            images.append(dict(file=path.name, width=img.width, height=img.height, sha256=sha(path)))
    units = list((ROOT / 'app/build/test-results/testDebugUnitTest').glob('TEST-*.xml'))
    device = list((ROOT / 'app/build/outputs/androidTest-results/connected/debug').rglob('TEST-*.xml'))
    assert units and device, 'Unit and instrumented test reports must both exist'
    unit_totals, device_totals = report_totals(units), report_totals(device)
    assert unit_totals['tests'] >= 9 and device_totals['tests'] >= 8
    for totals in [unit_totals, device_totals]:
        assert totals['failures'] == totals['errors'] == totals['skipped'] == 0, totals
    records = out / 'test-evidence'
    records.mkdir(exist_ok=True)
    for i, path in enumerate(units + device):
        shutil.copy2(path, records / f'{i:02d}-{path.name}')
    apk = ROOT / 'app/build/outputs/apk/debug/app-debug.apk'
    assert apk.is_file()
    evidence = dict(app='StudyTrack', apk_sha256=sha(apk),
                    source_commit=os.environ.get('GITHUB_SHA', 'local'),
                    run_url=os.environ.get('GITHUB_SERVER_URL', 'https://github.com') + '/'
                    + os.environ.get('GITHUB_REPOSITORY', '') + '/actions/runs/'
                    + os.environ.get('GITHUB_RUN_ID', ''),
                    unit_tests=unit_totals, device_tests=device_totals,
                    screenshots=images,
                    device_api=subprocess.check_output(['adb', 'shell', 'getprop', 'ro.build.version.sdk'], text=True).strip(),
                    status='passed')
    (out / 'evidence.json').write_text(json.dumps(evidence, indent=2) + '\n')
    print(f"PASS: {unit_totals['tests']} unit tests, {device_totals['tests']} device tests, {len(images)} real screenshots")

if __name__ == '__main__':
    main()
