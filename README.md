# Context Vault

Context Vault is a local-first Android app for saving AI conversation context as plain text. It is designed for older phones like the Samsung Galaxy S9 and for free Gemini usage without API keys, logins, cloud sync, analytics, ads, or paid services.

The app helps a user build a reusable "conversation save state" that can be copied into a new Gemini chat when a tab is lost or a conversation needs to continue somewhere else.

## What It Does

- Creates multiple conversation projects.
- Stores everything locally on the phone.
- Builds structured save-state prompts from guided fields.
- Keeps raw notes and messy transcript captures.
- Copies prompts to the Android clipboard.
- Shares prompts through the Android share sheet.
- Exports save-states as `.txt` files.
- Exports/imports full local backups as `.json`.
- Opens Gemini in the installed app when possible, or the Gemini website in a browser.
- Maintains version history for each project.
- Provides quick captures for fast notes.
- Includes templates for general AI chats, coding, websites, business planning, cannabis breeding notes, and creative writing.

## Target Phone

- Samsung Galaxy S9 or similar Android phone.
- Minimum Android version: Android 8.0 / API 26.
- Portrait phone layout.
- Offline by default. Internet is only used when the user opens Gemini outside the app.

## Gemini Free Workflow

1. Open Context Vault.
2. Create or open a project.
3. Fill in the save-state fields or paste raw notes.
4. Open the Generated Prompt tab.
5. Tap `Copy`.
6. Tap `Open Gemini`.
7. Paste the copied save-state into a new Gemini chat.
8. Continue the conversation.
9. Paste important new Gemini results back into Context Vault and save a new version.

No Gemini API key is needed.

## Build in Android Studio

1. Install Android Studio.
2. Open this folder as an existing project.
3. Let Android Studio sync Gradle.
4. If Android Studio asks for a JDK, use its bundled JDK 17 or newer.
5. Connect an Android phone with USB debugging enabled, or create an emulator.
6. Click `Run`.

## Build a Debug APK

In Android Studio:

1. Open `Build`.
2. Choose `Build Bundle(s) / APK(s)`.
3. Choose `Build APK(s)`.
4. Android Studio will show the APK path when the build finishes.

From a terminal with Java 17, Android SDK, and Gradle installed:

```bash
gradle assembleDebug
```

The debug APK will be created at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

## Install on a Phone

The easiest route:

1. Build the debug APK.
2. Send `app-debug.apk` to the phone.
3. Open the APK on the phone.
4. Allow installation from that source if Android asks.
5. Install Context Vault.

For a cleaner release build, create a signing key in Android Studio and use `Build > Generate Signed Bundle / APK`.

## Export and Backup

Text export:

- Open a project.
- Go to `Generated Prompt` or `Export`.
- Tap `Export TXT`.
- Pick a folder and save the file.

JSON backup:

- Open a project.
- Go to `Export`.
- Tap `Export JSON Backup`.
- This exports all projects, versions, and quick captures.

Import:

- Tap `Import TXT Save-State` to create a new project from a text file.
- Tap `Import JSON Backup` to merge projects from a backup file.

## Manual QA Checklist

Test these before sending the APK to a friend:

- Create a new project.
- Edit title, description, tags, and platform.
- Fill every save-state field.
- Switch templates and confirm extra fields appear.
- Paste long raw notes.
- Copy the Gemini summarizer prompt.
- Generate and manually edit a state prompt.
- Copy the state prompt.
- Share the state prompt.
- Export the state prompt as `.txt`.
- Import a `.txt` save-state.
- Export a `.json` backup.
- Import a `.json` backup.
- Create a version.
- View, copy, restore, duplicate, and export a version.
- Create a quick capture.
- Attach a quick capture to a project.
- Close and reopen the app to confirm local autosave.
- Toggle Big Text Mode.
- Archive and unarchive a project.
- Search by project title, tag, and note text.
- Turn on airplane mode and confirm the app still works.
- Tap Open Gemini and confirm it opens the Gemini app or website.

## Notes and Assumptions

- The app is intentionally local-first. It does not upload data anywhere.
- It uses internal app storage plus Android file picker/share intents.
- It does not request broad storage permissions.
- It does not include paid AI APIs.
- The Gemini handoff is manual copy/paste because free Gemini does not provide reliable app automation for this use case.
- Long prompts are allowed because the user prefers text files and manual control.

## Project Structure

```text
app/src/main/java/com/contextvault/app/
  MainActivity.java       Main UI and Android intents
  PromptBuilder.java      Save-state generator, templates, memory score
  VaultStore.java         Local JSON storage and backup merge
  VaultProject.java       Project data model
  VaultVersion.java       Version history model
  QuickCapture.java       Fast note model
  FieldDef.java           Field metadata
  TemplateDef.java        Template metadata
```

## GitHub

This folder is ready to upload to GitHub. Do not upload generated build folders or APKs unless you intentionally want to share an APK release. The `.gitignore` already excludes common Android build output.

This repo also includes a GitHub Actions workflow at `.github/workflows/android-build.yml`. After pushing to GitHub, open the repository's `Actions` tab, run or view the `Android Build` workflow, and download the `context-vault-debug-apk` artifact. Your friend can install that APK on his Android phone.
