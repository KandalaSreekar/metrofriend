# App content and permission declarations

Answers for Play Console → Policy and programs → App content, and for the permission declarations that Play asks for at the first release with these permissions.

Facts that the answers use:
- The release APK has no `INTERNET` permission. The app cannot send data over the network.
- Place search uses the Android `Geocoder`. Google Play services runs it outside the app. The app sends no location with it, only the search text and a fixed Hyderabad area.
- Location is compared with station locations on the phone. The app stores no coordinates. The on-device trip log keeps station names, times and GPS accuracy, and deletes entries after 3 days.
- The contact picker uses the system picker (`ACTION_PICK`). The app has no contacts permission. It saves only the chosen phone number with the route, on the phone.

## Privacy policy

`https://ksreekarhyd.com/metrofriend/privacy/`

## Sign in details (was App access)

Is any part of your app restricted? **No.** The app has no login, no payments and no codes. The share QR code is not an access restriction.

## Ads

No, the app does not contain ads.

## Content rating (IARC questionnaire)

- Category: **All other app types** (utility, reference, productivity).
- Violence, fear, sexuality, language, controlled substances, gambling: **No** to all.
- Users can interact or exchange content: **No**.
- Shares the user's current physical location with other users: **No**.
- Allows users to buy digital goods: **No**.
- Web browser or search engine: **No**.

Expected rating: 3+ / Everyone.

## Target audience and content

- Age groups: **13–15, 16–17, 18 and over**. Do not select ages under 13; then the Families policy does not apply.
- Appeals to children: **No**.

## News app

No.

## Government app

No. MetroFriend is not an official app and is not made for a government body.

## Financial features

None.

## Health

None.

## Data safety

- Does the app collect or share any of the required user data types? **No.**
- Reason: Play counts data as collected only when it leaves the device. The app has no internet access, and everything it uses stays on the phone: location, routes, the chosen phone number, guide photos and the trip log. The user can export the trip log or guides by choice; that is user-initiated sharing and is not declared.
- Encryption in transit and data deletion questions do not show when nothing is collected.

## Background location permission declaration

**Main feature that needs background location:**

```
Station bubble: when the user arrives at a Hyderabad Metro station, MetroFriend shows a bubble on the screen that offers to start one of the user's saved routes, for example "Going to Work?". Users arrive at stations with the phone in a pocket and the app closed, so the app must detect arrival at a station while it runs in the background.
```

**Why foreground location is not enough:**

```
The bubble is useful only when the app is closed: users do not open a metro app when they walk into a station. MetroFriend registers geofences around the 57 stations and receives an event when the user enters one. Without background location, no geofence events arrive and the bubble cannot show.
```

**How the app limits background use:**

```
Geofences are active only between 6:00 and 23:00, when the metro runs. Location is compared with the station list on the phone and is never sent off the device; the app has no internet permission. Users see a prominent disclosure before the system permission request, and can turn the feature off at any time.
```

**Video:** https://www.youtube.com/watch?v=_t287Cx2ye8 (unlisted, 55 s). Shot list:
1. Open MetroFriend. Show the setup screen and the disclosure screen, then tap Agree and choose "Allow all the time".
2. Close the app (go to the home screen).
3. Walk into a metro station, or record on the emulator with a test location at a station.
4. The bubble appears on the home screen without opening the app.
5. Tap the bubble and start a saved route.

## Foreground service: location

- Type: `location`.
- Task:

```
Trip progress. The user starts a trip, and a foreground service with an ongoing notification tracks the train's position against the route. It alerts the user before each line change and before the destination station, and shows the next station and the arrival time. The service stops when the user arrives or taps End trip.
```

- Why it must start at once and cannot be deferred: the alerts must fire at the right station during the ride; a delay means a missed stop.
- Video: https://www.youtube.com/watch?v=EDqLevCHdk8 (unlisted, 56 s). Shot list:
  1. Start a trip from a saved route.
  2. Show the trip notification with the line strip and the arrival time.
  3. Show a change alert or the arrival alert.
  4. Show that the notification goes away after "End trip" or arrival.

## Display over other apps

No form. The store listing and the setup screen explain that the bubble shows on top of other apps.
