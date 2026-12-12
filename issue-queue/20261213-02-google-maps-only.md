---
title: Use only Google Maps: Google map picker for new restaurants, remove other maps, plain button on restaurant page
labels: feature
---
## What the user wants
Remove the third-party (OpenStreetMap) maps from the app and use **Google Maps only**.

**User's words (Roman Urdu):** "Main apni app mein jo third party maps hain yeh remove karna chahta hoon. Main use karunga Google ke maps hi. Aur jab user create karega new address / new restaurant to woh search kar sakega aur app ke through bhi select kar sakega restaurant ki location. Aur jab woh save ho jayegi to aap image show na karein, na koi map show karein, sirf ek button hoga jis par hum click karenge to us saved location ko dobara coordinates ke through Google Maps mein open kar dega."

## Expected
### 1. Remove the OpenStreetMap maps
- Remove the osmdroid map (map picker from #4/#6 and the restaurant-page map from #5), its dependency, tile settings and attribution on those screens.
- Scope: only the **maps**. The OpenStreetMap **restaurant data** (city download, search by name, Near me) is not part of this issue unless the user says so.

### 2. New restaurant: pick the location on a Google map
- **Add through map** opens a full-screen **Google map** (Maps SDK for Android) with a red pin in the centre, zoom, My location, and a **search box** to move the map (place / road / area).
- **Use this location** saves the exact latitude/longitude on the form (same flow as #6), and fills the address if possible.
- Same for **Edit restaurant → Set / Change location on map**.

### 3. Restaurant page: button only
- Remove the map image / map box (#5). Show only the **Open in Google Maps** button.
- The button opens Google Maps **at the saved coordinates** (a pin exactly on the saved latitude/longitude), e.g. `geo:<lat>,<lng>?q=<lat>,<lng>(<name>)` in the Google Maps app, web fallback `https://www.google.com/maps/search/?api=1&query=<lat>,<lng>`.
- Restaurants with no saved location: button searches by name + address (as today).

## Notes / constraints (to confirm with the user)
- **Key:** the Google map inside the app (Maps SDK for Android) needs an API key **inside the APK** (AndroidManifest), not the one typed in Settings. Use a **separate key restricted to "Maps SDK for Android" only** (map loads are free/unlimited, so a leaked key costs nothing) and add it as a GitHub repository secret (e.g. `MAPS_SDK_KEY`) so the release build injects it. Billing account must be enabled on the Google Cloud project.
- **Search box on the map:** Google search (Places API Autocomplete / Text Search or Geocoding API) uses the Settings key and is billed beyond Google's free monthly calls. Free alternative: keep OSM Nominatim for the search text only. Decide with the user.
- **Address after picking:** Google reverse geocoding results may not be stored long-term under Google terms; options: keep the free OSM address lookup, or let the user type the address.
- **Phones without Google Play services** (e.g. Huawei) cannot show the Google map; there the picker shows a message and the user types the address.
- Update README, Settings help, privacy policy (OSM tiles no longer loaded; Google Maps SDK used).
