---
title: Show a small map with a red pin above "Open in Google Maps" on the restaurant page
labels: feature
---
## Problem
When a saved restaurant is opened, its page only has the **Open in Google Maps** button. The user wants to see where it is right there.

**User's words (Roman Urdu):** "Jab hum saved restaurant ko open karenge to jahan button aa raha hota hai 'Open in Google Maps', us button ke upar ek box type mein Google ka map bhi show ho raha ho, aur us ke upar woh location red colour ki pin-wise bhi show ho rahi ho."

## Expected
- On the restaurant page, directly above **Open in Google Maps**: a box-shaped map (about 180 dp high, rounded corners), centred on the restaurant with a **red pin**, zoomed to street level.
- Tapping the map opens Google Maps (same as the button).
- Hidden when the restaurant has no saved location (manual entries without a pin); those can get one through #4.

## Notes / constraints
- Use the same free OpenStreetMap map as #4 (e.g. osmdroid, no key, works without Google services), with "© OpenStreetMap contributors".
- A real Google map inside the app needs the Maps SDK with an API key built into the APK (it cannot use the key typed in Settings), and our APKs are public; it also needs Google Play services. So the box uses the OSM map, and the button opens the real Google Maps.
