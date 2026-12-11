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

## Issue workflow (docs/ISSUES.md)
- The user dictates issues in chat (often by voice, so text may be garbled Hindi/Urdu; ask if unclear).
  Claude cannot create GitHub Issues here (token only allows git push), so the list lives in
  `docs/ISSUES.md`. Changes under docs/ do not trigger an APK build.
- Adding: give each issue the next number (#N, update "Next number"), put it under "## Open" as
  `### #N [urgent] Title` (tag only if urgent) with bullets: Type (Bug/Feature), Added (date),
  Detail (clear English summary + the user's own words in Roman Urdu if helpful), Screenshot
  (copy any attached image into `docs/issue-images/N-1.jpg` and link it). Commit "Add issues #N..#M"
  and push. Confirm back to the user in Roman Urdu with the numbers and a one-line summary of each.
- Work on issues **only when the user asks**, and pick exactly as many as they say
  (e.g. "5 issues uthao"). No scheduled runs. Order: urgent first, then oldest first.
- Commit each fix as `Issue #N: <short summary>` so it appears in the release notes
  (built from commit messages). Then move the issue to "## Done" with "Fixed in vX.Y.Z" once the
  release exists (a docs-only commit).
- If an issue is unclear or cannot be done, leave it open, add a "Question:" bullet, and ask the user.
- Also check https://github.com/danishkhan86/rms/issues (public API, no auth) in case the user
  added any there; treat them the same way (commit with `Fixes #N` closes GitHub issues).
- After pushing code, wait for the GitHub Actions build. If it fails, read the "Build errors" annotation:
  `https://api.github.com/repos/danishkhan86/rms/check-runs/<job id>/annotations`
  Fix and push again, then give the user the new release link and a per-issue summary.
