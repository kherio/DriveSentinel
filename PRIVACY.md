# Privacy policy

This page says what DriveSentinel sends off your phone and to whom. Most of what it does stays on
the phone. DriveSentinel has no statistics server and sends no usage notes.

## What stays on your phone

- **Your voice.** Speech turns into text on the phone. DriveSentinel never records or sends the
  audio. If you turn on an AI server, the words you said, as text, go to that server (see below).
- **Messages, calls, and contacts.** DriveSentinel reads them to show and speak them in the car,
  and it never sends them anywhere.
- **The certificate.** It stays on your phone. DriveSentinel never uploads, backs up, or logs it.
- **Logs.** DriveSentinel writes a log of each connection to the phone. It leaves the phone only
  when you share it yourself, for example by attaching it to a GitHub issue.
- **Your location.** DriveSentinel uses it only while a car is connected, so the car's map and
  weather work, and with Allow all the time, so the map keeps working with the phone locked.
  It sends the location nowhere except to the weather service listed below.
- **Notifications held while driving.** They wait in the phone's memory only, never on disk, and
  disappear when DriveSentinel closes.
- **Where you parked.** The spot is kept on the phone only, for up to a day, and you can forget it
  from Home.
- **What your car reports.** Speed, fuel, location, and the like go only to the apps on
  your phone that ask for them.

## Other services DriveSentinel contacts

Each of these gets only what it needs, and each has its own privacy policy.

| Service | When | What it receives |
|---|---|---|
| [Open-Meteo](https://open-meteo.com/en/terms) | When the car's dashboard shows the weather | Your phone's location |
| BetterLyrics (lyrics-api.boidu.dev), [LRCLIB](https://lrclib.net), and KuGou | While the lyrics panel is open, for each song that plays | The song's title, artist, album, and length |
| [GitHub](https://docs.github.com/en/site-policy/privacy-policies/github-general-privacy-statement) | Once a day, to check for an update, unless you turn checks off | A request for the latest release |
| GitHub | In setup, if you choose to download the certificate | A request for the certificate file |
| [Hugging Face](https://huggingface.co/privacy) | When you download a speech model | A request for the model file |
| [OpenFreeMap](https://openfreemap.org) | When an app in the car shows a list of places on a map | Requests for the map tiles of the area shown |
| [EasyList](https://easylist.to) | About once a week on Wi-Fi, while the browser's ad blocker is on | A request for the filter lists |
| The AI server you set (a server of your own, or [Groq](https://groq.com/privacy-policy/) if you choose it) | Only when you ask the assistant something it can't answer itself, and only if you set a server | The words you said, as text, with your last few questions, and your API key |
| [DuckDuckGo](https://duckduckgo.com/privacy) | Only if you allow the assistant to search the web, when it needs current facts | The search the assistant makes from your question |
| Any address you give | When you download a certificate from a link, or add your own filter list | A request for that file |

Every request also carries your IP address, as any connection to the internet does.

The web browser in the car searches with the engine you pick (DuckDuckGo unless you change
it) and opens whatever sites you visit, like any browser. A bookmark's icon comes from that
site itself. The map, music, and messaging apps you use through DriveSentinel are other
companies' apps, with their own policies.

## Contact

Open an issue at https://github.com/kherio/DriveSentinel/issues.
