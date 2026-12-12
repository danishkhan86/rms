---
title: Remove the paid Google features already in the app
labels: feature
---
## Request
**User's words (Roman Urdu):** "Paid features jo aap ki app mein already hain woh nikal dein."

## Remove
- **Google search** (top-bar icon on Restaurants): the Discover screen with Google Text/Nearby Search, its Search/Saved tabs and area searches.
- **In-app Google place details**: the PlaceDetail screen (name, rating, reviews, photos fetched from Places API) and the "Google reviews inside the app (uses API)" button. Replaced by the free **See on Google** button (free-buttons issue).
- **Saved Google places** list (the `saved_places` table may stay in the database for now; remove the UI; a later migration can drop it).
- **Google Static Map image** on the restaurant page (also covered by #7).
- Related code in `PlacesApi`/`PlacesRepository`, navigation routes, view models.

## Keep
- The Places key in Settings, used only by the free IDs-only linking and the #7 address autocomplete. Update the Settings help text, README and privacy policy (no more Google search, details, photos or static maps).
