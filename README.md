# Italian Cards

A small Android app for revising Italian grammar (A1–A2), one swipeable card at a time.

Pick a module, or tap **Surprise me**. It covers Modules 1–7 of the course, up to Lesson 24. You get one topic: an explanation card, then three examples.
Tap **Listen** to hear an example in an Italian voice. The speaker icon on the first screen changes the voice.

## Install

1. Open the latest successful run on the **Actions** tab and download `italian-cards-apk`.
2. Unzip it and open `app-release.apk` on your phone. Allow installs from that source if asked.

### Signing

Android only updates an installed app if the new version has the same signing key. The build uses the same key as `cdcat`,
from two repository secrets (**Settings → Secrets and variables → Actions**):

- `SIGNING_KEYSTORE_B64`: the output of `base64 -w0 cdcat.jks` (macOS: `base64 -i cdcat.jks`)
- `SIGNING_PASSWORD`: the keystore password

Without them, each build gets a throwaway key and you have to uninstall the old version first. Never commit the key.

## Change the cards

All the text is in [`app/src/main/assets/cards.json`](app/src/main/assets/cards.json).
Put `*asterisks*` around words to highlight them. In a topic, every row needs the same number of columns.

## Build

Open the folder in Android Studio, or run `./gradlew assembleDebug testDebugUnitTest`.
The tests check every card, walk through the app, and save screenshots in `app/build/screens`.
