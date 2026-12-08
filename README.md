# DriveSentinel

An open-source alternative to Android Auto on the phone side: your phone draws the car's screen,
and the map, music, messaging and calling apps you already use run on it.

DriveSentinel is a fork of Gearslip. Report problems
[here](https://github.com/kherio/DriveSentinel/issues). The original copyright is in
[NOTICE.md](NOTICE.md).

> [!WARNING]
> This is alpha software. It can drop the connection, freeze the car screen, or fail to start.
> Set it up while parked, and keep another way to navigate. It has not been tested in many cars.

## Download

Get the latest APK from the [releases page](https://github.com/kherio/DriveSentinel/releases).
Releases are pre-releases while the app is in alpha. Requires Android 12 or later.

## What it does

- **Car screen.** Light and dark themes that follow the car's day and night, a bottom bar with the
  map and your most used apps, and a menu with card tiles. The map's side card folds away.
- **Home.** A welcome with the player, your next appointment, and Home and Work places.
- **Calls and messages.** Call screens, a notification list where each one can be removed, and
  messages read aloud with a voice reply.
- **Voice assistant.** Built-in commands for navigating, music and apps, with speech turned into
  text on the phone. Optionally connect your own AI server, or a free
  [Groq](https://console.groq.com) key, for conversation, and allow web search.
- **Driving mode.** Starts by itself when the car moves, at a speed you choose. Bigger buttons,
  the browser, screen sharing and settings wait until you stop, notifications are held (calls,
  alarms and favourites still come through), messages are read aloud, music search works by voice,
  a speed alert can warn you, and the screen drops its wallpaper.
- **After the drive.** A trip summary, and a parking reminder with a way back to the car.

## What differs from Gearslip

- Name, application ID, and code package (`io.github.kherio.drivesentinel`).
- Updates come from this repository's releases.
- Usage statistics have no server, so nothing is sent.
- No donation requests.
- No developer page or SDK links.
- A redesigned car screen, driving mode, and the AI assistant options above.

## Limitations

- **Uninstall Gearslip first.** Both apps declare the same car template permission, so Android
  won't install the two side by side.
- Some cars reject the certificate. See [CARS.md](CARS.md) (results reported for Gearslip).
- Apps that only trust Gearslip's signing key, including Gearslip SDK apps, won't accept
  DriveSentinel.
- The speed alert uses a limit you set, not the road's limit, which map apps don't share.
- Voice commands are in English. The AI assistant answers in the language you use.
- Driving mode and the assistant have not been tested in a car yet.

## Privacy

Most of it stays on the phone. See [PRIVACY.md](PRIVACY.md) for what is sent, and to whom,
when you turn on the AI server or web search.

## Building

```
./gradlew :gearslip:assembleDebug
```

The APK lands at `build/DriveSentinel-debug.apk`. The **Test build** workflow produces the same
file as a downloadable artifact. Each CI debug build is signed with a new key, so uninstall the
previous one before installing.

Releases are built by the **Release** workflow when a `v*` tag is pushed. It signs the APK with
the keystore held in the `release` environment's secrets.

## Syncing with upstream

After merging upstream changes, move new files into the `io/github/kherio/drivesentinel` package
and run `python3 scripts/rebrand.py` to rename new strings.

## License

AGPL-3.0, like Gearslip. See [LICENSE](LICENSE) and [NOTICE.md](NOTICE.md).
