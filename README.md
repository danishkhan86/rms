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

**Any city, any country (free, OpenStreetMap)**
- On first launch the app asks for approximate location and picks your city
  (OpenStreetMap Nominatim reverse lookup). You can also search any city by name.
- Downloads every named restaurant, fast food place and cafe in the city (Overpass API, free,
  no key), plus its neighbourhoods. Restaurants are grouped into areas automatically.
- Downloaded restaurants go straight into the **Restaurants** list, so each one can get reviews,
  replies and flags. Lists work offline. "© OpenStreetMap contributors" is shown.
- **Link with Google** (⋮ menu): a resumable job that finds each restaurant's Google **Place ID**
  with IDs-only Text Search near its OSM location. Only the Place ID is stored. The free
  "Open in Google Maps" link then opens the exact place with its Google reviews and photos.

**Google search (🔍 icon, needs API key)**
- Text Search ("restaurants in <area>, <city>", up to 60 results) or Nearby Search
  (lat/lng + radius, `type=restaurant`) over the city and its busiest neighbourhoods.
  **Scan all areas** merges them without duplicates.
- Only Place IDs are saved. Details, reviews and photos are fetched fresh and shown with
  author attribution and the "Google Maps" attribution.

Sample restaurants and reviews are added the first time the app runs.

## Legal

- Privacy Policy: [docs/privacy-policy.md](docs/privacy-policy.md)
- Terms of Use: [docs/terms-of-use.md](docs/terms-of-use.md)

## Google Places API key

1. In [Google Cloud Console](https://console.cloud.google.com/), create a project, enable
   billing, and enable **Places API (New)** and **Maps Static API** (map image on restaurant pages).
2. Under **APIs & Services → Credentials**, create an **API key**.
3. Restrict it: **Android apps** → package `com.example.restaurantreviews`, SHA-1
   `2D:6B:9E:A1:1C:F6:D7:65:9E:AF:43:72:B7:DA:4F:CC:84:08:3F:B1`. Under **API restrictions**,
   allow only **Places API (New)** and **Maps Static API**.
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
