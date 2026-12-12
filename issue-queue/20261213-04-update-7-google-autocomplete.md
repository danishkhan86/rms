---
number: 7
title: Use only Google Maps: Google map picker with Google address autocomplete, remove other maps, plain button on restaurant page
labels: feature
---
## What the user wants
Remove the third-party (OpenStreetMap) maps from the app and use **Google Maps only**.

**User's words (Roman Urdu):** "Main apni app mein jo third party maps hain yeh remove karna chahta hoon. Main use karunga Google ke maps hi. Aur jab user create karega new address / new restaurant to woh search kar sakega aur app ke through bhi select kar sakega restaurant ki location. Aur jab woh save ho jayegi to aap image show na karein, na koi map show karein, sirf ek button hoga jis par hum click karenge to us saved location ko dobara coordinates ke through Google Maps mein open kar dega."

**Decisions (agreed in chat):** "Sirf map hatayein, alag key aur free search rakhein."
- Remove only the OSM **maps**; keep the OpenStreetMap **restaurant data** (city download, search by name, Near me).
- Google map inside the app uses a **separate key** restricted to Maps SDK for Android only, built into the APK from a GitHub secret.

**Change (later in chat):** "New address creation ke time addresses mein search use kar sakoon, aur us search mein jo addresses hain auto search hon Google ki location se."
- Address search now uses **Google autocomplete** (suggestions while typing) instead of the free search. Free OSM search is only the fallback when no Places key is set.

## Expected
### 1. Remove the OpenStreetMap maps
- Remove the osmdroid map (map picker from #4/#6 and the restaurant-page map from #5), its dependency, tile settings and those attributions.

### 2. New / edit restaurant: Google address autocomplete + Google map
- New restaurant form: a **"Search address or place"** field with **Google Places Autocomplete (New)** suggestions while typing (from 3 characters, ~300 ms debounce, biased to the selected city, one session token per search).
- Tapping a suggestion gets its location (Place Details Essentials, `location` field, same session token) and opens/moves the **Google map** there with the red pin.
- **Add through map** (and **Edit → Set / Change location on map**) opens a full-screen **Google map** (Maps SDK for Android, Maps Compose) with a red pin fixed in the centre, zoom, **My location**, and the same autocomplete search box on top.
- The user fine-tunes the pin and presses **Use this location**: the exact latitude/longitude is saved on the form (same flow as #6). If the suggestion was a business, also save its **Google Place ID** (allowed to store).
- Address field: filled by the free OSM address lookup of the chosen point (as now), editable by the user. Google's suggestion text is shown in the list only, not stored (Google terms: only Place IDs may be stored).
- Show "Powered by Google" under the suggestions (Google attribution rule).
- No Places key in Settings: the search box falls back to the free OSM search (search button, no type-ahead).
- OSM restaurants at the pin are still offered (data, not map).

### 3. Restaurant page: button only
- Remove the Google Static Map image / OSM map box (#5). Show only the **Open in Google Maps** button.
- The button opens Google Maps **at the saved coordinates** (pin exactly on the saved latitude/longitude): Google Maps app with `geo:<lat>,<lng>?q=<lat>,<lng>(<name>)`, web fallback `https://www.google.com/maps/search/?api=1&query=<lat>,<lng>`.
- Restaurants with no saved location: the button searches by name + address (as today).

## Keys and cost
- **Map key** (Maps SDK for Android, map loads free/unlimited): GitHub repository secret `MAPS_SDK_KEY` → manifest `com.google.android.geo.API_KEY` via `manifestPlaceholders`; empty when not set.
- **Autocomplete** uses the **Places key from Settings** (Places API (New)). Cost: Autocomplete requests 10,000 free per month, then about $2.83 per 1,000; a session that ends with Place Details Essentials bills the first 12 requests and the rest of that session is free; plus the Place Details Essentials call (10,000 free per month). Debounce + minimum length keep calls low.
- Without the map key, or on phones without Google Play services (e.g. Huawei): the picker shows "Google map not available"; autocomplete still sets the location from the chosen suggestion; the rest of the app works.
- Settings / README: explain both keys, the GitHub secret, and costs. Remove the Maps Static API text.
- Privacy policy: OSM map tiles no longer loaded; Google Maps SDK shows the map; search text goes to Google Places when a key is set; no static map images.
