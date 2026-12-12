---
title: "Open in Google Maps" does not open at the restaurant's exact pin
labels: bug
---
## Problem
On a restaurant fetched from OpenStreetMap, tapping **Open in Google Maps** opens the map slightly off from the real restaurant (a little forward/back), not exactly on its Google listing.

**User's words (Roman Urdu):** "Jo fetch ho kar restaurants aa rahe hain, unko jab main open karta hoon aur 'Open in Google Maps' button par click karta hoon to woh restaurant bilkul exact pin point par open nahi hota, thora sa aage peeche open ho raha hai."

## Likely cause (from code)
`googleMapsUrl()` in `ui/components/Components.kt`:
- If the restaurant has no Google Place ID (not linked yet — linking needs an API key), the URL is `query=<lat>,<lng>`. Google then drops a plain pin on the OSM coordinate instead of opening the restaurant's own listing.
- OSM coordinates can differ from Google's by a few metres; for buildings/areas (`way`), Overpass `out center` gives the centre of the shape, not the entrance.

## Expected
The button should open the restaurant's actual Google Maps listing (its own pin), even when there is no Place ID.

## Fix idea
When there is no Place ID, search by **name + coordinates** (e.g. `query=<name>` near the lat/lng, or `query=<name>, <address/area>, <city>`) so Google matches the real place; keep `query_place_id` when linked.
