# Italian Cards

A small Android app for revising Italian (A1–A2), one swipeable card at a time.

**Grammar** covers Modules 1–7 of the course. **Situations** covers words and phrases for visiting Italy: restaurants, menus,
shops, money, transport, directions, hotels, meeting people, making plans, pharmacies and emergencies.
Pick a module, tap its number or icon to choose a topic, or tap **Surprise me**. Each topic is an explanation card, then examples.
Tap **Listen** to hear them in an Italian voice. See [CHANGELOG.md](CHANGELOG.md) for everything in each version.

## Install

Open this link on your Android phone or tablet, then open the downloaded file. Allow installs from your browser if asked.

**[Download the latest version](https://github.com/ffx271/Italian.cards/releases/latest/download/italian-cards.apk)**

Every signed build of `main` is posted there, and installs over the previous one.

Each version also has its own permanent release, such as [v1.0.0](https://github.com/ffx271/Italian.cards/releases/tag/v1.0.0),
with the APK named for it (`italian-cards-1.0.0.apk`). To make a new one, change [`version.txt`](version.txt) and add a section
to [`CHANGELOG.md`](CHANGELOG.md); the release notes come from that section.

### Signing

Android only updates an installed app if the new version has the same signing key. The key comes from two repository
secrets (**Settings → Secrets and variables → Actions**):

- `KEYSTORE_BASE64`: the keystore file as base64 text
- `KEYSTORE_PASSWORD`: its password, used for both the keystore and the key

Without them, each build gets a throwaway key and you have to uninstall the old version first. Never commit the key.

## Change the cards

All the text is in [`app/src/main/assets/cards.json`](app/src/main/assets/cards.json).
Put `*asterisks*` around words to highlight them. In a topic, every row needs the same number of columns.
Every piece of Italian in a table or example must be correct. If a common mistake is worth knowing, describe it in the
English text (the topic's explanation, note or an example's "why"), not as Italian on the card.

## Build

Open the folder in Android Studio, or run `./gradlew assembleDebug testDebugUnitTest`.
The tests check every card, walk through the app, and save screenshots in `app/build/screens`.

Changes go in through pull requests, and each branch is deleted once it is merged.
