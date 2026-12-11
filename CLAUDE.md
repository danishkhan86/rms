# Instructions for Claude

## Language
- Always reply to the user in **Roman Urdu** (Urdu written in English/Latin letters),
  even if the user writes in Hindi, Devanagari, Urdu script or English.
- Keep app UI labels, button names, code and technical terms in English as they appear.

## Project
- Android app "Review Manager" (Kotlin, Jetpack Compose, Room). See README.md.
- Every push to `main` builds an APK on GitHub Actions and publishes it as a release
  (v1.0.<run number>). Changes to docs/, README.md or CLAUDE.md do not trigger a build.
- Google Places policy: store only Place IDs; fetch names, ratings, reviews and photos fresh;
  always show review/photo author attribution and "Google Maps" attribution.

## Issue workflow (GitHub Issues)
- The user adds issues at https://github.com/danishkhan86/rms/issues (bug or feature templates,
  written in Roman Urdu/Hindi/English, often with screenshots).
- Work on issues **only when the user asks**, and pick exactly as many as they say
  (e.g. "5 issues uthao"). No scheduled runs.
- Read open issues with the public API (no auth needed):
  `curl -s "https://api.github.com/repos/danishkhan86/rms/issues?state=open&per_page=100&sort=created&direction=asc"`
  (skip entries that have a `pull_request` key). Also read each issue's comments and images.
- Pick order: issues with "urgent" in the title or an `urgent` label first, then oldest first.
- Commit with `Fixes #N: <short summary>` in the commit message (one issue per commit where
  practical) so GitHub closes the issue when it reaches `main`. Release notes are built from
  commit messages automatically.
- If an issue is unclear or cannot be done, do not close it. Report back to the user (in Roman Urdu)
  what is needed. The GitHub API token here may not allow commenting on issues.
- After pushing, wait for the GitHub Actions build. If it fails, read the "Build errors" annotation:
  `https://api.github.com/repos/danishkhan86/rms/check-runs/<job id>/annotations`
  Fix and push again, then give the user the new release link and a per-issue summary.
