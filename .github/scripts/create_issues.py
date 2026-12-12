"""Create GitHub Issues from issue-queue/*.md files, then delete those files.

A file with `number: N` in its front matter updates issue #N (title, body, labels) instead.
With `action: close` (and optional `reason: not planned`), issue #N is closed, with the body as comment.
With `action: reopen`, issue #N is reopened, with the body as comment.
"""
import glob
import os
import re
import subprocess

created = []
for path in sorted(glob.glob("issue-queue/*.md")):
    if os.path.basename(path).lower() == "readme.md":
        continue
    text = open(path, encoding="utf-8").read()
    meta, body = {}, text
    m = re.match(r"---\s*\n(.*?)\n---\s*\n?(.*)", text, re.S)
    if m:
        for line in m.group(1).splitlines():
            if ":" in line:
                key, value = line.split(":", 1)
                meta[key.strip().lower()] = value.strip()
        body = m.group(2)
    title = meta.get("title") or "Untitled issue"
    labels = [l.strip() for l in meta.get("labels", "").split(",") if l.strip()]
    number = meta.get("number", "").lstrip("#")
    action = meta.get("action", "").lower()
    if number and action == "close":
        cmd = ["gh", "issue", "close", number]
        if meta.get("reason", "").lower() in ("not planned", "not_planned"):
            cmd += ["--reason", "not planned"]
        if body.strip():
            cmd += ["--comment", body.strip()]
        subprocess.check_call(cmd)
        created.append(f"closed #{number}")
    elif number and action == "reopen":
        cmd = ["gh", "issue", "reopen", number]
        if body.strip():
            cmd += ["--comment", body.strip()]
        subprocess.check_call(cmd)
        created.append(f"reopened #{number}")
    elif number:
        cmd = ["gh", "issue", "edit", number, "--title", title, "--body", body.strip() or "(no details)"]
        for label in labels:
            cmd += ["--add-label", label]
        subprocess.check_call(cmd)
        created.append(f"updated #{number}  {title}")
    else:
        cmd = ["gh", "issue", "create", "--title", title, "--body", body.strip() or "(no details)"]
        for label in labels:
            cmd += ["--label", label]
        url = subprocess.check_output(cmd, text=True).strip()
        created.append(f"{url}  {title}")
    os.remove(path)

print("\n".join(created) if created else "No queued issues.")
