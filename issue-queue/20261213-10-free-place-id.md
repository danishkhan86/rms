---
title: Get a new restaurant's Google Place ID for free: Share from Google Maps, or name + location
labels: feature
---
## What the user wants
When adding a new restaurant, pick it from **Google**, but without paid searches. Place IDs may be stored forever; the Place ID lookup that returns **only IDs** (Text Search Essentials, IDs Only) is free and unlimited.

**User's words (Roman Urdu):** "Place ID free hai, par Place ID jis search se get karni hai woh search kaise hai, us ka koi alternate hal batayein." … "Ji, share aur naam-location wale free tareeqon ka issue bana dein."

## Expected
### Way 1: Share from the Google Maps app
- The app appears in Android's **Share** menu for text/links (`ACTION_SEND`, `text/plain`).
- The user finds the restaurant in the **Google Maps app**, taps **Share → Review Manager**.
- The app opens the **New restaurant** form with the shared **name** filled in and reads the **location** from the shared link (resolve the short `maps.app.goo.gl` link by following redirects; read the coordinates from the final URL, e.g. `@lat,lng` or `!3d<lat>!4d<lng>`). If no coordinates can be read, ask the user to set the location (Near me / map pin).
- Then the free IDs-only lookup (name + exact location, small area) finds the **Place ID**; it is saved with the restaurant.
- Address: filled by the free OpenStreetMap lookup of the location; editable.

### Way 2: Name + location
- On the New restaurant form, after the name and a location are set (Near me result, map pin, or an existing OSM place), the app runs the free IDs-only lookup in a ~150 m area around the location and saves the Place ID when found.
- Show "Linked to Google ✓" with a **Check on Google Maps** button (opens the Place ID link) so the user can confirm it's the right restaurant, and a way to clear a wrong link.

### Rules
- Only `places.id` in the field mask (no names, addresses, ratings from Google). Store only the Place ID and our own data.
- **Open in Google Maps** uses the Place ID when present.
- Needs the Places key (Settings) and a billing account, but costs nothing (IDs Only is free).
- No paid Autocomplete.
