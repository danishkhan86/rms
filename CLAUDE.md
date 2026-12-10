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
