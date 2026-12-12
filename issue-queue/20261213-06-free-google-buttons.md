---
title: Restaurant page: free Google buttons (Directions, See on Google, Write a review, Street View, Share)
labels: feature
---
## Approved design (free plan, features 3–7)
**User's approval (Roman Urdu):** "2 faislon mein main aap ko 1 se 8 ka approval deta hoon, aur paid features jo aap ki app mein already hain woh nikal dein."

## Expected
Below **Open in Google Maps** (#7: opens the saved coordinates), a row/grid of buttons. All use free Google Maps URLs / intents (no API calls, no key):
1. **Directions**: start directions/navigation to the restaurant in Google Maps (`https://www.google.com/maps/dir/?api=1&destination=<lat>,<lng>` + `destination_place_id` when linked; or `google.navigation:q=<lat>,<lng>`).
2. **See on Google**: the restaurant's Google page with reviews & photos (`https://www.google.com/maps/search/?api=1&query=<name>&query_place_id=<placeId>`). Shown only when the restaurant has a Google Place ID.
3. **Write a review on Google**: `https://search.google.com/local/writereview?placeid=<placeId>`. Only with a Place ID.
4. **Street View**: `https://www.google.com/maps/@?api=1&map_action=pano&viewpoint=<lat>,<lng>`. Only with a location.
5. **Share**: Android share sheet with the restaurant name, address and a Google Maps link (Place ID link when linked, else coordinates).
- Replaces the paid in-app "Google reviews inside the app (uses API)" button.
- Hide buttons that cannot work (no location / no Place ID), with a hint "Link with Google to get more buttons".
