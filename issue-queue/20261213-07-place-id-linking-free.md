---
title: Google Place ID linking: keep it free (IDs only) and run it automatically
labels: feature
---
## Approved design (free plan, feature 8)
**User's approval (Roman Urdu):** "2 faislon mein main aap ko 1 se 8 ka approval deta hoon, aur paid features jo aap ki app mein already hain woh nikal dein."

## Expected
- Every restaurant stores its **Google Place ID** (allowed to store forever) so all Google buttons (#7 and the free-buttons issue) open exactly the right place.
- Check that the lookup requests **only `places.id`** in the field mask (Text Search Essentials IDs Only, no charge); no other Google fields are requested or stored.
- Run linking **automatically** (in the background) when a Places key is set and after a city download / new restaurant / location change, instead of only from the ⋮ menu. Keep the menu item for a manual run and "retry no match".
- New restaurant picked from a Google autocomplete suggestion (#7) already has its Place ID: no extra lookup.
- Show on the restaurant page whether it is linked to Google.
- Periodic refresh of old Place IDs (older than 12 months) uses the free IDs-only request.
