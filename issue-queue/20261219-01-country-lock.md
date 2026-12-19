---
title: Country lock: the app works only in the user's own country (from location, else SIM)
labels: feature
---
## What the user wants
**User's words (Roman Urdu):** "Main yeh chah raha hoon ke yeh application country specific ho jaye. Let's suppose mera area Lahore aa raha hai, location meri mobile ki on hai, to system pick kare ke is ki country Pakistan hai, to woh sirf Pakistan ke restaurants hi select kar sake. Jo doosra user USA se hai, to jab USA se user aaye to us ko US side ka area hi nazar aaye."

Reason (user): later Google locations and Google Maps will be added, and Google hits must stay minimal and specific (see "Rules for any future Google feature" in CLAUDE.md). Decision: **Option A (strict)**: the user cannot change the country by hand.

## Expected
- **Detect the country** on start:
  1. From the phone's location (Nominatim reverse already gives `country_code`).
  2. If location is off/denied: from the SIM / mobile network (`TelephonyManager.networkCountryIso`, then `simCountryIso`); no permission needed.
  3. If neither: ask the user to turn on location (no free choice of country).
- Save the detected country (code + name) and show it in Settings (read-only), e.g. "Country: Pakistan (from your location)".
- **Change city** shows only cities of that country (Nominatim search with `countrycodes=<cc>`); "Use my location" outside the country is not possible by design.
- **Search (#13)** location box: only cities and areas of that country.
- **New restaurant** search / map search / Near me: limited to that country (`countrycodes`). Shared Google Maps places outside the country are refused with a clear message.
- Cities already added from another country are hidden (kept in the database) while the lock is on.
- **Travelling:** when the detected country changes (location or network), switch to the new country, tell the user ("You are now in United Arab Emirates"), and let them pick a city there.
- Expose the country code for future Google requests (region restriction, rule 4 in CLAUDE.md).

## Cost
Free: OpenStreetMap lookup + SIM/network country; no Google calls.
