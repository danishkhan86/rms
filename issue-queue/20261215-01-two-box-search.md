---
title: Two-box restaurant search: "What" (restaurants / cuisine) and "Where" (current location / area)
labels: feature
---
## What the user wants
A search like the example screenshot the user shared (from another app): two boxes on top.

**User's words (Roman Urdu):** "Jo search box hoga us mein sirf restaurants hi hon. Jab user aayega restaurant search karega to 2 text box banenge. Pehla text box jo ke category restaurants hogi, to us mein user wohi type kar sakega jo us ke area ke restaurants honge, us ke ilawa aur koi location select nahi kar sakega kyunki woh restaurants ki category mein hai. Aur doosre text box mein phir load honge restaurants." + screenshot "Is tarah".

![Example](https://raw.githubusercontent.com/danishkhan86/rms/main/docs/issue-images/20261215-two-box-search-example.jpg)

## Expected
### Box 1: "What" (only restaurants)
- Placeholder "Restaurants". Suggestions while typing come **only from restaurants and food categories**, never houses, shops or other places:
  - "Restaurants" (all), then types (Restaurants, Fast food, Cafes) and cuisines found in the city's data (e.g. "Restaurants – Burgers", "Restaurants – Chinese", "Restaurants – BBQ"), and restaurant **names** that match.
- Picking a category filters the results; picking a name opens that restaurant.

### Box 2: "Where"
- Default **Current location** (phone GPS). Suggestions: the selected city's **areas** (Johar Town, Gulberg …) and "Whole city".
- Only areas of the selected city can be chosen.

### Results
- Restaurants matching Box 1 in the place chosen in Box 2, nearest first when using Current location (with "1.2 km away"), else A–Z.
- Tap a result → restaurant page.

## Data and cost
- Free: suggestions and results come from the app's own list (OpenStreetMap download + restaurants the user added), so it works offline and costs nothing.
- Restaurants missing from OpenStreetMap: add them with Share from Google Maps (#12).
- Google suggestions (Places Autocomplete limited to restaurants in the area) are **not** part of this issue: paid beyond 10,000/month and the user removed paid features (#11). Can be added later only if the user asks.
- Our own design/colours; the screenshot only shows the idea of two boxes.
