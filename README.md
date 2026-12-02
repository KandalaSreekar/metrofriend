# MetroFriend

MetroFriend is an Android app that helps people ride the Hyderabad Metro. When you come near a station, it shows a bubble on your screen. During a trip, it tells you when to change lines and when to get off.

MetroFriend is not an official app. It is not related to L&T Metro Rail (Hyderabad) Limited or to Hyderabad Metro Rail Limited.

## Features

- **Station bubble.** MetroFriend watches the 57 Red, Blue and Green line stations. Near a station, a bubble asks if you are taking one of your saved routes.
- **Saved routes.** Save the trips that you take most days, for example to work and back home.
- **Trip alerts.** A notification shows the trip as a line strip and an arrival time. MetroFriend alerts you with sound, vibration and voice before each change and before your stop.
- **Reminders on the way.** Set an alert for a station on your route, for example to call someone. The alert can show a Call button.
- **Change guides.** Write steps, with photos, for a change between lines at an interchange station. The guide shows in the change alert.
- **Metro map.** The app draws its own map of the network from the station coordinates.
- **Trip log.** A log on the phone records stations, alerts and trip events. You can export it as a `.txt` file.

## Privacy

- MetroFriend has no server and no account.
- Your location stays on the phone. MetroFriend compares it with the station locations in the app.
- MetroFriend checks your location only between 6:00 and 23:00, when the metro is open.
- When you search for a place (not a station), MetroFriend uses the phone's Android geocoder. The geocoder can send the search text to its online service. Your location is not sent.
- Routes, guides and the trip log are stored on the phone only. Entries in the trip log are deleted after 3 days.

## Permissions

| Permission | Why |
|---|---|
| Location, precise | Find the station that you are near |
| Location, all the time | Show the bubble when the app is closed |
| Display over other apps | Show the bubble on top of other apps |
| Notifications | Show trip progress and station alerts |
| No battery limits (optional) | Some phones stop background apps, and the bubble then does not show |

MetroFriend asks for each permission on its setup screen, not at install.

## Build from source

Requirements:
- Android Studio (latest version), or JDK 21 and the Android SDK
- An Android 8.0 (API 26) or later phone or emulator with Google Play services

```
./gradlew lintDebug testDebugUnitTest assembleDebug
./gradlew installDebug
```

The debug app ID is `com.sreekar.metrofriend.debug`, so a debug build can be installed next to a release build. See [SETUP.md](SETUP.md) for more details.

## Contributing

Issues and pull requests are welcome. Before you open a pull request, run:

```
./gradlew lintDebug testDebugUnitTest assembleDebug
```

## License

The code is licensed under the [Apache License 2.0](LICENSE).

The station data comes from [OpenStreetMap](https://www.openstreetmap.org/copyright), © OpenStreetMap contributors, and is available under the [Open Database License](https://opendatacommons.org/licenses/odbl/1-0/). See [NOTICE](NOTICE).
