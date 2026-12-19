# Privacy Policy: Review Manager

_Last updated: 19 December 2026 (v3)_

Review Manager ("the app") is an Android app for managing restaurant reviews and
finding restaurants in any city. This policy explains what data the app handles.

## Data stored on your device

- **Restaurants and reviews you enter** in the Restaurants tab (names, addresses,
  reviewer names, ratings, comments, your replies). This data stays in a database on
  your phone. It is not uploaded anywhere.
- **Cities you choose** (name, country and map area).
- **Restaurant lists from OpenStreetMap** for those cities: names, locations, cuisine,
  phone numbers, websites and opening hours, published by OpenStreetMap under the Open
  Database License. This is public business data, stored on your phone so the list
  works offline. It is not personal data about you.
- **Google Place IDs** found for those restaurants, if you use "Link with Google".
- **Your Google Places API key**, if you enter one in Settings. It is kept on your phone
  and is sent only to Google with your search requests.

## Your account (login)

You must sign in to use the app, with your **Google account** or with an **email address and
password**. Sign-in is handled by **Firebase Authentication**, a Google service. Firebase
stores your account: email address, name, profile photo link (Google accounts), a user ID,
the sign-in method, and sign-in times. Passwords are stored by Firebase in hashed form; the app
never sees or saves them. Firebase sends the verification and password-reset emails.
Google's use of this data is governed by the [Google Privacy Policy](https://policies.google.com/privacy)
and the [Firebase privacy information](https://firebase.google.com/support/privacy).

Your restaurants and reviews are **not** uploaded: they stay on your phone. Your name may be
filled in as the reviewer name on new reviews, on your phone only.

We do not run our own servers, and the app has no analytics, advertising or
tracking.

## Location

If you allow it, the app reads your **approximate location** (network-based) once, to pick
your city. The coordinates are sent to OpenStreetMap's Nominatim service to find the city
name, and are not stored. You can refuse and choose your city by name instead.

When you tap **Near me** or **My location** while adding a restaurant, the app reads your
location (precise, if you allowed it) to list OpenStreetMap restaurants or move the map
around you. These coordinates go only to OpenStreetMap servers and are not stored.

**Country:** the app works only in your own country. On each start it checks the country
from your approximate location (sent to OpenStreetMap Nominatim, not stored), or, if
location is off, from your mobile network / SIM card country code (read on the phone, no
permission needed, not sent anywhere). Only the country code and name are saved on your phone.

A point you set with **Add through map** is saved on your phone as that restaurant's
location.

## Data sent to OpenStreetMap

- **City search and location lookup:** your search text, or your approximate coordinates,
  go to nominatim.openstreetmap.org.
- **Restaurant download:** the city's map area goes to a public Overpass server
  (overpass-api.de, or a public mirror if it is busy).
- **Adding a restaurant:** the name you search, or the point you picked on the map, goes to
  Nominatim and Overpass to find restaurants and the address there.
- **Maps:** map images (tiles) for the visible area are loaded from tile.openstreetmap.org.

These servers receive your IP address with the request. See the
[OSMF Privacy Policy](https://osmfoundation.org/wiki/Privacy_Policy).

## Data sent to Google

When you use **Link with Google**, the app sends each restaurant's name and location to the
**Google Maps Platform Places API**, with your API key, and asks only for the matching
**Place ID** (no names, ratings, reviews or photos are requested). Buttons such as
**Open in Google Maps** open the Google Maps app or website, which then works under Google's
own terms. Google also receives your device's IP address, as with any internet request.
Google's use of this data is governed by the [Google Privacy Policy](https://policies.google.com/privacy).

When you **share a place from the Google Maps app** to Review Manager, the app opens the
shared link (for example maps.app.goo.gl) only to read the place's coordinates from the
address it redirects to. No other data is sent with that request.

Your own (phone) location is never sent to Google.

## Deleting your data

To delete your account, open **Settings → Delete my account** in the app. This deletes your
Firebase account at once; the restaurants and reviews on your phone are kept until you delete
them.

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
