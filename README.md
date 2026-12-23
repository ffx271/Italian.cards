# Italian Cards

A small Android app for revising Italian grammar (A1–A2), one swipeable card at a time.

Pick a module, or tap **Surprise me**. It covers Modules 1–7 of the course, up to Lesson 24. You get one topic: an explanation card, then three examples.
Tap **Listen** to hear an example in an Italian voice. **Continue** takes you back to the card you were on. Each module shows how many of its topics you have opened.
The menu on the first screen has Settings (theme, color scheme, English translations, voice and resetting progress) and the app version.

## Install

Open this link on your phone, then open the downloaded file. Allow installs from your browser if asked.

**[Download the latest version](https://github.com/ffx271/Italian.cards/releases/latest/download/italian-cards.apk)**

Every signed build of `main` is posted there, and installs over the previous one.

### Signing

Android only updates an installed app if the new version has the same signing key. The key comes from two repository
secrets (**Settings → Secrets and variables → Actions**):

- `KEYSTORE_BASE64`: the keystore file as base64 text
- `KEYSTORE_PASSWORD`: its password, used for both the keystore and the key

Without them, each build gets a throwaway key and you have to uninstall the old version first. Never commit the key.

## Change the cards

All the text is in [`app/src/main/assets/cards.json`](app/src/main/assets/cards.json).
Put `*asterisks*` around words to highlight them. In a topic, every row needs the same number of columns.

## Build

Open the folder in Android Studio, or run `./gradlew assembleDebug testDebugUnitTest`.
The tests check every card, walk through the app, and save screenshots in `app/build/screens`.

## Credits

The Retro color scheme uses the font Jersey 15, under the [SIL Open Font License](app/src/main/assets/licenses/Jersey15-OFL.txt).
