---
title: Shared reviews in the cloud + guest (read-only) mode
labels: enhancement
---
**Do this after #15 (login) is done.**

## Goal
Reviews are shared between users. Anyone (even without login) can browse an area's restaurants and other people's reviews. Writing needs login.

## Guest mode (no login)
- Opening the app no longer requires login: a **Continue as guest** option on the Welcome screen.
- Guest can see: Dashboard, area restaurant list, restaurant detail, all reviews and ratings.
- Guest can **not** add/edit/delete restaurants or reviews. Tapping +, Edit or "Add review" shows "Sign in to add reviews" → Sign-in screen.
- Settings shows "Guest" with a Sign in button.

## Signed-in users
- Can add restaurants and reviews; their reviews are visible to everyone.
- Can edit/delete **only their own** reviews (and restaurants they added, if no one else reviewed them).
- Each review shows the reviewer's display name (first name only by default) and date.

## Cloud storage (Firebase Firestore, free Spark plan)
- Collections: `restaurants` (name, lat/lng, address, city/area, country, osm id, googlePlaceId only — no Google content), `reviews` (restaurantId, userId, displayName, ratings, text, dates).
- Security rules: everyone can read; only signed-in users can create; only the owner can update/delete.
- Room stays as the offline cache: app works offline and syncs when online (Firestore offline persistence).
- Keep reads low: load per area/city, paginate lists, no listeners on whole collections. Free limits: 50k reads/day, 20k writes/day, 1 GB.

## Existing data
- On first sign-in, the restaurants and reviews already on the phone are uploaded under that user's account (ask once: "Upload my existing reviews?").

## Later (not in this issue)
- Report review button + admin panel to remove bad reviews.

## Docs
- Update Privacy Policy and Terms: reviews and display name become public; data stored in Firebase (Google); account deletion also deletes the user's cloud reviews.
