# Instructions for Claude

## Language
- Always reply to the user in **Roman Urdu** (Urdu written in English/Latin letters),
  even if the user writes in Hindi, Devanagari, Urdu script or English.
- Keep app UI labels, button names, code and technical terms in English as they appear.

## Project
- Android app "Review Manager" (Kotlin, Jetpack Compose, Room). See README.md.
- Every push to `main` builds an APK on GitHub Actions and publishes it as a release
  (v1.0.<run number>). Changes to docs/, README.md or CLAUDE.md do not trigger a build.
- Google Places policy: store only Place IDs. The user removed all paid Google features (#11):
  no Google search, details, reviews, photos or static maps in the app. Use only free Google
  features (IDs-only lookups, Maps URLs/intents) unless the user asks otherwise.

## Rules for any future Google feature (agreed with the user: keep Google hits minimal)
1. Local first: every search runs on the app's own list (OpenStreetMap + saved restaurants) first;
   Google is called only when the user explicitly taps something like "Search on Google".
2. Only on user action: never call Google on app start, list scrolling or screen changes.
3. Prefer zero-call paths: Share from Google Maps (#12) and free Maps URLs/intents (reviews,
   photos, directions, details open in the Google Maps app, not inside ours).
4. Restrict every Google search to the user's country (region code from the country lock),
   the selected city's bounds and the restaurant type, so results are right the first time.
5. Autocomplete: at least 3 characters, ~500 ms debounce, cancel the previous request.
6. Use session tokens, ending the session with the Place Details call (rest of session free).
7. Field masks: request only the fields needed; Place IDs via IDs-only (free). Never request
   rating, reviews, photos or other Enterprise fields.
8. Store Place IDs forever and never look up a linked restaurant again; Google coordinates
   may be cached for at most 30 days.
9. Maps SDK maps are free: no Map ID, no Static Maps.
10. Safety: per-device daily cap on Google searches (e.g. 30/day) in the app; tell the user to
    set Cloud quotas (e.g. 300/day) and a budget alert; keys restricted to the app and needed APIs.

## Issue workflow (real GitHub Issues, created through a queue)
- The user dictates issues in chat (often by voice, so text may be garbled Hindi/Urdu; ask if unclear).
  This session's token can push but cannot call the Issues API, so issues are created by
  `.github/workflows/create-issues.yml`: Claude writes one file per issue in `issue-queue/`
  (name like `20261211-01-short-title.md`) and pushes. The workflow creates the GitHub Issue
  (labels bug/feature/urgent) and deletes the file in a bot commit, so `git pull` before the next change.
- File format: front matter `title:` and `labels:` (bug or feature, plus urgent if asked), then a
  clear English description plus the user's own words in Roman Urdu. Screenshots: copy into
  `docs/issue-images/` in the same push and embed with
  `https://raw.githubusercontent.com/danishkhan86/rms/main/docs/issue-images/<file>`.
- To change an existing issue, queue a file with `number: N` in the front matter: the workflow
  replaces that issue's title and body (keep the whole text, not only the change) and adds labels.
- To close an issue (e.g. the user drops it), queue `number: N`, `action: close`, `reason: not planned`;
  to reopen one, `number: N`, `action: reopen`.
  Issues cannot be deleted by the bot; only the repo owner can delete one on GitHub.
- After pushing, wait for the "Create issues from queue" run, then read the new issue numbers with
  `curl -s "https://api.github.com/repos/danishkhan86/rms/issues?state=open&per_page=100"` and confirm
  them to the user in Roman Urdu (number + one-line summary).
- Work on issues **only when the user asks**, and pick exactly as many as they say
  (e.g. "5 issues uthao"). No scheduled runs. Order: label `urgent` first, then oldest first.
  Skip entries that have a `pull_request` key. Read comments and images too.
- Commit each fix as `Fixes #N: <short summary>` so GitHub closes the issue when it reaches `main`
  and the release notes (built from commit messages) list it.
- If an issue is unclear or cannot be done, do not close it; ask the user in chat.
- After pushing code, wait for the GitHub Actions build. If it fails, read the "Build errors" annotation:
  `https://api.github.com/repos/danishkhan86/rms/check-runs/<job id>/annotations`
  Fix and push again, then give the user the new release link and a per-issue summary.
