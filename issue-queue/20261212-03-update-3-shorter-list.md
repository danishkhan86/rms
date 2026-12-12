---
number: 3
title: Make the long Restaurants list short: Areas first, A to Z groups, My restaurants
labels: feature
---
## Problem
The Restaurants tab (front screen) shows a very long list of restaurants fetched from the map (OpenStreetMap). It is hard to scroll through and find a place.

**User's words (Roman Urdu):** "Front par Restaurants mein jo map ke through list aa rahi hai woh bohat zyada hai. Kya hum use chhota karne ke liye alphabet-wise laga sakte hain, taake alphabet-wise saari locations ikatthi ho jayein, aur agar mujhe A to Z jana hai to main alphabets ko ikattha kar loon."

Agreed in chat: do all three of the parts below ("Areas, A–Z aur Mere restaurants teeno").

## Expected
### 1. My restaurants first
- At the top of the Restaurants tab, a separate **My restaurants** section (or filter): restaurants the user reviewed or added themselves.
- The thousands of restaurants downloaded from the map come after it.

### 2. Areas
- Below that, instead of the full city list, show the city's **areas** with the restaurant count of each, e.g. Gulberg (230), DHA (310), Johar Town (180). Restaurants with no area go in "Other".
- Tapping an area opens only that area's restaurants.

### 3. A to Z groups (inside an area)
- Restaurants grouped by first letter (A, B, C ... Z, and # for numbers/others), with a header per letter.
- Each letter group can be collapsed/expanded, so only letters show until the user opens one.
- A quick A–Z bar to jump straight to a letter.

### Keep working
- Search stays visible at the top: typing searches the whole city, across areas.
- The existing kind filter and sort options still work.

Result: the first screen shows ~10–20 items instead of thousands.
