# DriveSentinel

An open-source alternative to Android Auto on the phone side.

DriveSentinel is a fork of [Gearslip](https://github.com/twinksoftware/Gearslip) by Twink Software
LLC and contributors. All the core work is theirs. This fork is not affiliated with or endorsed by
them. Report DriveSentinel problems [here](https://github.com/kherio/DriveSentinel/issues), not to
the Gearslip project.

> [!WARNING]
> This is alpha software. It can drop the connection, freeze the car screen, or fail to start.
> Set it up while parked, and keep another way to navigate.

## What differs from Gearslip

- Name and application ID (`io.github.kherio.drivesentinel`).
- Updates come from this repository's releases.
- Usage statistics have no server, so nothing is sent.
- No donation pop-up. The support section still points to the original author.

Code packages and the app protocol keep their Gearslip names, to make upstream merges easier.

## Limitations

- **Uninstall Gearslip first.** Both apps declare the same car template permission, so Android
  won't install the two side by side.
- Some cars reject the certificate. See [CARS.md](CARS.md) (results reported for Gearslip).
- Apps that only trust Gearslip's signing key, including Gearslip SDK apps, won't accept
  DriveSentinel.
- Requires Android 12 or later.

## Building

```
./gradlew :gearslip:assembleDebug
```

The APK lands at `build/DriveSentinel-debug.apk`. The **Test build** workflow produces the same
file as a downloadable artifact. Each CI debug build is signed with a new key, so uninstall the
previous one before installing.

## Syncing with upstream

After merging upstream changes, run `python3 scripts/rebrand.py` to rename any new strings.

## License

AGPL-3.0, like Gearslip. See [LICENSE](LICENSE) and [NOTICE.md](NOTICE.md).
