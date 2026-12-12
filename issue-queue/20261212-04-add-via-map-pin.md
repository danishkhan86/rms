---
title: "Add through map": pick a new restaurant by dropping a pin on a map
labels: feature
---
## Problem
Follow-up to #1. The New restaurant form can search by name or list restaurants **Near me**, but the user wants to pick the exact place on a map. Restaurants that are missing from OpenStreetMap (e.g. "Craft" in Johar Town, Lahore, which shows on Google Maps but not in the app) cannot be picked at all today.

**User's words (Roman Urdu):** "Jab main manual address add kar raha hoon to main kisi tarah map se pick kar ke bhi add kar sakoon. Aap ne Near me ka option diya hai jis se mere qareebi restaurants load ho jaate hain. Kya is tarah ho sakta hai ke 'Add through map' karoon to ek map open ho jaye jis ke upar se main pin point location kar ke add karoon, to wahan ka restaurant ka data mere manual Add Restaurant form mein add ho jaye?"

## Expected
- New restaurant form: an **Add through map** button.
- It opens a full-screen map, starting at the phone's location (or the selected city), with search, zoom and a centre pin. The user moves the map / taps to put the pin exactly on the restaurant, then presses **Use this location**.
- Back on the form:
  - If an OpenStreetMap restaurant is at/very near the pin, offer it (tap to fill name, cuisine, address, phone, hours, website).
  - Otherwise fill the **address** (reverse geocoding) and save the exact **latitude/longitude**; the user types the name.
- The saved location is then used by "Open in Google Maps" (#2).

## Notes / constraints
- Map: free OpenStreetMap map inside the app (e.g. osmdroid), no API key, works on phones without Google services. Show "© OpenStreetMap contributors".
- Google Maps' own map/data can't be used to fill the form: the Google Maps SDK needs a key, and Google's terms don't allow copying names/addresses into our database (only Place IDs). If a key is set, the app may look up and store only the Place ID for the picked point.
