---
number: 5
title: Show a Google Static Map image with a red pin and an "Open in Google Maps" button on the restaurant page
labels: feature
---
## Problem
When a saved restaurant is opened, its page only has the **Open in Google Maps** button. The user wants to see where it is right there.

**User's words (Roman Urdu):** "Jab hum saved restaurant ko open karenge to jahan button aa raha hota hai 'Open in Google Maps', us button ke upar ek box type mein Google ka map bhi show ho raha ho, aur us ke upar woh location red colour ki pin-wise bhi show ho rahi ho."

Follow-up (agreed in chat): use a **Google map image** (Maps Static API), not an interactive map, like the user did in an earlier app: "Saved location ko ek Google ke box mein ek specific resolution par image type Google map dikha dete hain, jis ke upar image ke neeche centre mein ek button laga dete hain, taake us button ko click karein to woh Google mein us location ko open kar de."

## Expected
- On the restaurant page, in place of the current button area: a box (full width, about 180 dp high, rounded corners) showing a **Google Static Map image** of the restaurant's saved location at street zoom (~16–17), with a **red marker** at the pin.
- An **Open in Google Maps** button overlaid at the **bottom centre** of the image. Tapping the button (or the image) opens Google Maps at that place (existing `openInGoogleMaps`, #2).
- Image size requested to fit the box (e.g. `size=640x300&scale=2`), so it is sharp on phone screens.
- Not shown when the restaurant has no saved latitude/longitude; then only the button (location can be added via #4).

## Key, cost and Google terms
- Uses the API key entered in **Settings** (never built into the APK). The key must allow **Maps Static API**; check whether the Android-app restriction works for Static Maps image requests, otherwise explain to the user how to make a separate key restricted to Maps Static API only (and add a field for it in Settings if needed).
- Cost: Maps Static API has 10,000 free requests per month, then about $2 per 1,000. One request each time a restaurant page is opened.
- Do **not** store the image on the phone (no disk cache for it; memory only while the page is open), per Google Maps terms. Keep Google's logo/attribution that is part of the image visible (don't crop it).
- With no API key or if the image fails to load: show a free OpenStreetMap map with a red pin in the same box instead (© OpenStreetMap contributors), with the same button.
