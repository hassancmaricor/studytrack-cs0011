#!/usr/bin/env python3
"""Create a single-file GitHub workflow and browser copy page from this repository."""
from pathlib import Path
import base64
import hashlib
import html
import io
import json
import textwrap
import zipfile

ROOT = Path(__file__).resolve().parents[1]
EXCLUDED = {'.git', '.gradle', 'build', 'dist', '__pycache__', '.idea'}

def source_bytes():
    output = io.BytesIO()
    with zipfile.ZipFile(output, 'w', zipfile.ZIP_DEFLATED, compresslevel=9) as archive:
        for path in sorted(ROOT.rglob('*')):
            relative = path.relative_to(ROOT)
            if not path.is_file() or any(part in EXCLUDED for part in relative.parts): continue
            if path.name == 'local.properties' or path.suffix in {'.jks', '.keystore'}: continue
            info = zipfile.ZipInfo(relative.as_posix())
            info.compress_type = zipfile.ZIP_DEFLATED
            info.external_attr = 0o100644 << 16
            archive.writestr(info, path.read_bytes())
    return output.getvalue()

def main():
    target = ROOT / 'dist' / 'starter'; target.mkdir(parents=True, exist_ok=True)
    raw = source_bytes(); encoded = base64.b64encode(raw).decode('ascii')
    digest = hashlib.sha256(raw).hexdigest()
    restore = '''
      - name: Restore embedded StudyTrack project
        run: |
          python3 - <<'PY'
          import base64, hashlib, io, zipfile
          from pathlib import PurePosixPath
          payload = base64.b64decode("""
PAYLOAD
          """)
          assert hashlib.sha256(payload).hexdigest() == 'DIGEST'
          with zipfile.ZipFile(io.BytesIO(payload)) as archive:
              for entry in archive.infolist():
                  path = PurePosixPath(entry.filename)
                  assert not path.is_absolute() and '..' not in path.parts
              archive.extractall('.')
          print('Embedded StudyTrack source restored and checksum verified')
          PY
'''.replace('PAYLOAD', textwrap.indent('\n'.join(textwrap.wrap(encoded, 96)), '          ')).replace('DIGEST', digest)
    source = (ROOT / '.github/workflows/build.yml').read_text()
    marker = '      - name: Get project\n        uses: actions/checkout@v4\n'
    assert source.count(marker) == 1
    workflow = '# Standalone StudyTrack builder. Save as .github/workflows/build.yml\n' + source.replace(marker, marker + restore)
    workflow_path = target / 'StudyTrack_GitHub_Workflow.yml'; workflow_path.write_text(workflow)
    (target / 'StudyTrack_Repository_Source.zip').write_bytes(raw)
    (target / 'BROWSER_SETUP.md').write_text((ROOT / 'docs/BROWSER_SETUP.md').read_text())
    encoded_js = json.dumps(workflow).replace('</', '<\\/')
    page = '''<!doctype html>
<html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1">
<title>Build StudyTrack</title><style>
body{font-family:Calibri,Arial,sans-serif;line-height:1.55;color:#213e32;background:#f4f7f5;margin:0;padding:32px 20px}main{max-width:830px;margin:auto;background:white;padding:32px;border-radius:14px}h1{font-size:30px;margin:0}p{margin:12px 0}h2{font-size:20px;margin-top:28px}button,a.button{background:#176b55;color:white;padding:12px 18px;border:0;border-radius:8px;font-size:16px;cursor:pointer;display:inline-block;margin:6px 8px 6px 0;text-decoration:none}button.secondary{background:#e3eee8;color:#174c38}code{background:#f1f3f2;padding:3px 5px;border-radius:4px}textarea{box-sizing:border-box;width:100%;height:200px;font-family:monospace;font-size:12px;padding:12px;border:1px solid #b9cbc0;border-radius:8px}li{margin-bottom:12px}#status{min-height:24px;font-weight:bold}small{color:#52635a}summary{cursor:pointer;font-weight:bold}a{color:#176b55}footer{margin-top:26px;border-top:1px solid #dae5df;padding-top:14px}
</style></head><body><main>
<h1>Build StudyTrack</h1><p>Offline student task planner</p>
<p><strong>Allen Jacob Corpuz and Hassan Maricor</strong><br>TA31 · Mobile Programming CS0011<br>Professor Michelle Constantino</p>
<p>Use one workflow file to build the app, run checks, capture actual Android screens and produce the final report. Your computer only needs a browser.</p>
<h2>1 Create your repository</h2>
<p>Sign into GitHub, create <code>studytrack-cs0011</code>, choose <strong>Private</strong>, enable <strong>Add a README file</strong>, and click <strong>Create repository</strong>.</p>
<a class="button" href="https://github.com/new" target="_blank" rel="noopener noreferrer">Open GitHub</a>
<h2>2 Add the single workflow</h2>
<p>In your repository select <strong>Add file → Create new file</strong>. Paste the filename below, then paste the complete workflow into the editor and select <strong>Commit changes</strong> on the default branch.</p>
<p><code>.github/workflows/build.yml</code></p>
<button id="copy-name" class="secondary">Copy filename</button><button id="copy-workflow">Copy workflow</button><button id="download" class="secondary">Save workflow file</button>
<p id="status" aria-live="polite"></p>
<details><summary>View workflow or copy manually</summary><p>Select all the text below and copy it if the button is unavailable.</p><textarea id="workflow" readonly aria-label="Complete GitHub workflow"></textarea></details>
<h2>3 Run and download</h2>
<ol><li>Open <strong>Actions → Build Complete Deliverables → Run workflow</strong>. Keep API <strong>35</strong> and start the run.</li><li>Wait for the green check. The first run downloads build tools and may take several minutes.</li><li>Open the completed run. Under <strong>Artifacts</strong>, download <strong>StudyTrack-Complete-Deliverables</strong>. Extract the download ZIP and the enclosed <code>StudyTrack_Submission.zip</code>.</li></ol>
<p>The finished package contains the APK, the Calibri 11 Word report with no submission date, its PDF copy, the project source, seven actual app screenshots, test evidence and demonstration guides.</p>
<footer><small>This starter has not been compiled or tested on Android in the preparation session. The workflow creates the final APK and screenshot report after its checks pass. GitHub access was blocked in that session, so repository creation and starting the workflow remain your account actions. No Android Studio or repository secrets are required. A score depends on the instructor assessment.</small></footer>
</main><script>
const workflow=WORKFLOW_JSON;
document.getElementById('workflow').value=workflow;
async function copy(text,label){
 let ok=false;
 try{await navigator.clipboard.writeText(text);ok=true;}catch(e){
  const t=document.createElement('textarea');t.value=text;t.style.position='fixed';t.style.top='0';t.style.left='-10000px';document.body.append(t);t.focus();t.select();ok=document.execCommand('copy');t.remove();
 }
 document.getElementById('status').textContent=ok?label+' copied.':'Open View workflow, select the text, and press Ctrl+C.';
}
document.getElementById('copy-name').onclick=()=>copy('.github/workflows/build.yml','Filename');
document.getElementById('copy-workflow').onclick=()=>copy(workflow,'Workflow');
document.getElementById('download').onclick=()=>{const blob=new Blob([workflow],{type:'text/yaml'});const u=URL.createObjectURL(blob);const a=document.createElement('a');a.href=u;a.download='StudyTrack_GitHub_Workflow.yml';a.click();setTimeout(()=>URL.revokeObjectURL(u),1000);};
</script></body></html>'''.replace('WORKFLOW_JSON', encoded_js)
    (target / 'START_HERE.html').write_text(page)
    (target / 'VERIFICATION.txt').write_text(
        'STUDYTRACK STARTER VERIFICATION\n'
        'Passed locally: 9 Android independent core test groups; Java syntax parsing; XML parsing; '
        'Python syntax; workflow structure; nine page report layout using internal marked fixtures.\n'
        'Pending GitHub: Android compilation, lint, 9 JUnit tests, 8 device tests, real screenshots, '
        'final report generation and APK verification.\n'
        'No layout fixtures or fabricated APK/test results are included in this starter.\n'
        'Embedded source ZIP SHA256: ' + digest + '\n')
    output = ROOT / 'dist' / 'StudyTrack_GitHub_Starter.zip'
    with zipfile.ZipFile(output, 'w', zipfile.ZIP_DEFLATED) as z:
        for path in sorted(target.iterdir()): z.write(path, path.name)
    print(f'Created {workflow_path} ({workflow_path.stat().st_size} bytes)')
    print(output)

if __name__ == '__main__': main()
