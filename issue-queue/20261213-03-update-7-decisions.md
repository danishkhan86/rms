---
number: 7
title: Use only Google Maps: Google map picker for new restaurants, remove other maps, plain button on restaurant page
labels: feature
---
## What the user wants
Remove the third-party (OpenStreetMap) maps from the app and use **Google Maps only**.

**User's words (Roman Urdu):** "Main apni app mein jo third party maps hain yeh remove karna chahta hoon. Main use karunga Google ke maps hi. Aur jab user create karega new address / new restaurant to woh search kar sakega aur app ke through bhi select kar sakega restaurant ki location. Aur jab woh save ho jayegi to aap image show na karein, na koi map show karein, sirf ek button hoga jis par hum click karenge to us saved location ko dobara coordinates ke through Google Maps mein open kar dega."

**Decisions (agreed in chat):** "Sirf map hatayein, alag key aur free search rakhein."
- Remove only the OSM **maps**; keep the OpenStreetMap **restaurant data** (city download, search by name, Near me).
- Google map inside the app uses a **separate key** restricted to Maps SDK for Android only, built into the APK from a GitHub secret.
- Search on the map stays **free** (OpenStreetMap Nominatim), the map itself is Google's.

## Expected
### 1. Remove the OpenStreetMap maps
- Remove the osmdroid map (map picker from #4/#6 and the restaurant-page map from #5), its dependency, tile settings and those attributions.

### 2. New / edit restaurant: pick the location on a Google map
- **Add through map** (and **Edit → Set / Change location on map**) opens a full-screen **Google map** (Maps SDK for Android, Maps Compose) with a red pin fixed in the centre, zoom, a **My location** button and a **search box** (Nominatim, free) to move the map to a place / road / area.
- **Use this location** saves the exact latitude/longitude on the form (same flow as #6). Address filled by the free OSM address lookup (as now); the user can edit it.
- OSM restaurants at the pin are still offered (data, not map).

### 3. Restaurant page: button only
- Remove the Google Static Map image / OSM map box (#5). Show only the **Open in Google Maps** button.
- The button opens Google Maps **at the saved coordinates** (pin exactly on the saved latitude/longitude): Google Maps app with `geo:<lat>,<lng>?q=<lat>,<lng>(<name>)`, web fallback `https://www.google.com/maps/search/?api=1&query=<lat>,<lng>`.
- Restaurants with no saved location: the button searches by name + address (as today).

## Key setup
- Build: read secret `MAPS_SDK_KEY` (GitHub repository secret) into the manifest `com.google.android.geo.API_KEY` via `manifestPlaceholders`; empty when not set.
- Without the key, or on phones without Google Play services (e.g. Huawei): the picker shows a clear message ("Google map not available") and the user types the address; the rest of the app works.
- Settings / README: explain the Maps SDK key (restrict to Android app package + SHA-1 and to "Maps SDK for Android" only; map loads are free) and how to add the GitHub secret. Remove the Maps Static API text.
- Privacy policy: OSM map tiles no longer loaded; Google Maps SDK shows the map; no static map images.
