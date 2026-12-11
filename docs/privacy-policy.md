# Privacy Policy: Review Manager

_Last updated: 11 December 2026 (v2)_

Review Manager ("the app") is an Android app for managing restaurant reviews and
finding restaurants in any city. This policy explains what data the app handles.

## Data stored on your device

- **Restaurants and reviews you enter** in the Restaurants tab (names, addresses,
  reviewer names, ratings, comments, your replies). This data stays in a database on
  your phone. It is not uploaded anywhere.
- **Saved places:** when you save a place from the Discover tab, the app stores
  only its Google **Place ID**, the Lahore area name, and the date you saved it.
  It does not store names, ratings, reviews or photos from Google.
- **Cities you choose** (name, country and map area).
- **Restaurant lists from OpenStreetMap** for those cities: names, locations, cuisine,
  phone numbers, websites and opening hours, published by OpenStreetMap under the Open
  Database License. This is public business data, stored on your phone so the list
  works offline. It is not personal data about you.
- **Google Place IDs** found for those restaurants, if you use "Link with Google".
- **Your Google Places API key**, if you enter one in Settings. It is kept on your phone
  and is sent only to Google with your search requests.

We do not run our own servers, and the app has no analytics, advertising or
tracking.

## Location

If you allow it, the app reads your **approximate location** (network-based, not exact GPS)
once, to pick your city. The coordinates are sent to OpenStreetMap's Nominatim service to
find the city name, and are not stored. You can refuse and choose your city by name instead.

## Data sent to OpenStreetMap

- **City search and location lookup:** your search text, or your approximate coordinates,
  go to nominatim.openstreetmap.org.
- **Restaurant download:** the city's map area goes to a public Overpass server
  (overpass-api.de, or a public mirror if it is busy).

These servers receive your IP address with the request. See the
[OSMF Privacy Policy](https://osmfoundation.org/wiki/Privacy_Policy).

## Data sent to Google

When you use the Discover tab, the app sends requests to the **Google Maps Platform
Places API**. A request contains your search (for example "restaurants in Gulberg
Lahore"), the area's map coordinates, the Place ID you open, and your API key. When you use
**Link with Google**, the app sends each OpenStreetMap restaurant's name and location
and asks Google only for the matching Place ID. Google
also receives your device's IP address, as with any internet request. Google's use of
this data is governed by the [Google Privacy Policy](https://policies.google.com/privacy).

Your location is never sent to Google.

## Deleting your data

Delete restaurants, reviews and saved places inside the app. To delete everything,
open Android Settings → Apps → Review Manager → Storage → Clear data, or uninstall the
app.

## Children

The app is not directed at children under 13.

## Changes

If this policy changes, the new version will be published at this address with a
new date.

## Contact

Questions? Open an issue at https://github.com/danishkhan86/rms/issues
