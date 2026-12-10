# Review Manager: Android restaurant reviews management app

A native Android app (Kotlin, Jetpack Compose, Material 3) for restaurant owners and managers
to record reviews, reply to them, moderate them, and track ratings across several restaurants.
All data is stored on the device in a Room (SQLite) database, so no server is needed.

## Features

**Restaurants**
- Add, edit and delete restaurants (name, cuisine, address, phone, price level $–$$$$).
  Deleting a restaurant also deletes its reviews.
- Search by name, cuisine or address.
- Sort by name, top rated, most reviewed, or most reviews waiting for a reply.
- Each card shows the average rating, the number of reviews, and a "N to reply" badge.

**Reviews (restaurant detail screen)**
- Overall rating, a 1–5★ breakdown bar chart, and averages for food, service and ambience.
- Add and edit reviews: overall stars, optional food/service/ambience stars, headline, comment.
- **Reply** to a review as the owner. Edit a reply, or clear its text to remove it.
- **Flag** reviews for moderation (spam, abuse). Flagged reviews are highlighted.
- Delete reviews (asks for confirmation first).
- Filters: All / Needs reply / Positive / Neutral / Negative / Flagged.
- Sort: Newest / Oldest / Highest / Lowest.

**Dashboard**
- Totals: average rating, number of reviews, restaurants, awaiting reply, reply rate, flagged.
- Rating breakdown across all restaurants.
- The top 3 restaurants by rating, the latest reviews waiting for a reply, and recent negative reviews.
  Tap one to open that restaurant.

**Discover → Lahore (Free): OpenStreetMap**
- **Download** every named restaurant, fast food place and cafe in Lahore from OpenStreetMap
  (Overpass API) in one request: free, no key. The list is saved on the phone and works offline.
- Search, filter by area and type, open in Google Maps (free Maps URL, no key), and
  **Add to My Restaurants** to manage reviews.
- **Link with Google:** an automatic, resumable job that looks up the Google **Place ID**
  for each OSM restaurant. It uses IDs-only Text Search restricted to about 250 m around the
  OSM location, and stores only the Place ID. Linked places open directly in Google Maps
  with their reviews and photos, even after the API trial ends.
- Shows "© OpenStreetMap contributors" (ODbL).

**Discover → Google (Places API)**
- Find restaurants in Lahore with **Text Search** ("restaurants in Gulberg Lahore", up to 60
  results with "Load more") or **Nearby Search** (area centre lat/lng + radius, `type=restaurant`).
- Lahore is split into areas (Gulberg, DHA, Johar Town, Model Town, Bahria Town, Garden Town,
  Cantt, Township, Iqbal Town, Wapda Town, Walled City) because one search returns limited
  results. **Scan all areas** searches each one and merges the results without duplicates.
- **Policy-compliant storage:** only the Google **Place ID** is saved. Names, ratings, reviews
  and photos are never written to the database; they are fetched fresh when a place is opened.
- Reviews show **author attribution** (name linked to their profile, photo); photos show their
  author; lists show the "Google Maps" attribution.
- **Settings:** enter your Places API key (kept only on the phone), see the package name and
  SHA-1 needed to restrict the key, and open the Privacy Policy and Terms of Use.

Sample restaurants and reviews are added the first time the app runs.

## Legal

- Privacy Policy: [docs/privacy-policy.md](docs/privacy-policy.md)
- Terms of Use: [docs/terms-of-use.md](docs/terms-of-use.md)

## Google Places API key

1. In [Google Cloud Console](https://console.cloud.google.com/), create a project, enable
   billing, and enable **Places API (New)**.
2. Under **APIs & Services → Credentials**, create an **API key**.
3. Restrict it: **Android apps** → package `com.example.restaurantreviews`, SHA-1
   `2D:6B:9E:A1:1C:F6:D7:65:9E:AF:43:72:B7:DA:4F:CC:84:08:3F:B1`. Under **API restrictions**,
   allow only **Places API (New)**.
4. In the app, open **Discover → ⚙ Settings**, paste the key, and tap **Save key**.

Do not build the key into the public release APKs: anyone could download an APK and
extract it.

## Architecture

```
app/src/main/java/com/example/restaurantreviews/
├── ReviewsApp.kt              Application: creates the DB and repository, adds the sample data
├── MainActivity.kt
├── data/
│   ├── Entities.kt            Restaurant, Review (Room entities) + query result classes
│   ├── Daos.kt                SQL queries (ratings and reply counts are calculated in SQL)
│   ├── AppDatabase.kt
│   ├── ReviewRepository.kt    The only data access point used by the UI
│   ├── ReviewStats.kt         Pure-Kotlin rating statistics (unit tested)
│   └── SampleData.kt
└── ui/
    ├── AppViewModelProvider.kt  ViewModel factory (simple manual DI)
    ├── navigation/            NavHost, routes, bottom navigation bar
    ├── restaurants/           Restaurant list screen + ViewModel
    ├── detail/                Restaurant detail / review management screen + ViewModel
    ├── edit/                  Add/edit restaurant and review forms + ViewModels
    ├── dashboard/             Analytics dashboard + ViewModel
    ├── components/            Star ratings, distribution bars, stat tiles, empty states
    └── theme/
```

MVVM: each screen's ViewModel combines Room `Flow`s into one `StateFlow<UiState>`, so the UI
updates by itself whenever data changes.

## Build and run

Requirements: Android Studio Ladybug (2024.2) or newer, which includes JDK 17+ and Android SDK 35.

1. In Android Studio, choose **File → Open** and select the `RestaurantReviews` folder.
2. Wait for the Gradle sync to finish.
3. Choose an emulator or a connected phone (Android 8.0 / API 26 or newer) and click **Run**.

From the command line (with the SDK installed and `ANDROID_HOME` set):

```bash
./gradlew assembleDebug        # APK in app/build/outputs/apk/debug/
./gradlew testDebugUnitTest    # runs the ReviewStats unit tests
```

## Ideas for next steps

- Sign-in and roles (owner, manager, staff) with a cloud backend such as Firebase or your own REST API.
- Photos on reviews.
- Import reviews from external platforms through their official APIs.
- Reply templates, and push notifications for new negative reviews.
- Export reports (CSV or PDF) and rating trend charts over time.
