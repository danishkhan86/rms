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

Sample restaurants and reviews are added the first time the app runs.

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
