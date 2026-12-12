---
title: "Add through map" does not fill the form after "Use this location"
labels: bug, urgent
---
## Problem
Follow-up to #4. On the New restaurant form, opening **Add through map**, setting any location and pressing **Use this location** returns to the form, but nothing is filled: no address, no location card.

**User's words (Roman Urdu):** "Jab main map open karta hoon aur koi bhi location set kar ke add karta hoon to jo form hai woh fill nahi ho raha, to yeh location kis tarah add hogi?"

## Cause (from code)
The map screen puts the point in the previous screen's `NavBackStackEntry.savedStateHandle`, but `RestaurantEditViewModel` listens on its own `SavedStateHandle` (from `createSavedStateHandle()`), which is a different handle. The point never reaches the form.

## Expected
After **Use this location**, the form shows the "Location set on the map" card, fills the address, saves the exact location, and lists OpenStreetMap restaurants at the pin (if any).
