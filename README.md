# Senator Patches

Morphe patches by Senator.

## ❓ About

Patches that let Google Clock sync alarms between a phone and a Wear OS watch that is not a Pixel Watch.

### How to use these patches

Click the button below, or manually add this repo url to Morphe Manager: https://github.com/senatorhaa/morphe-patches

<a href="https://morphe.software/add-source?github=senatorhaa/morphe-patches">
  <img src=".github/assets/add-to-morphe.svg" alt="Add to Morphe" height="48">
</a>

## Clock alarm sync

Google Clock only syncs alarms between a phone and a Pixel Watch. These patches make a copy of the phone Clock and of the Wear OS Clock, both with the package name `dev.senatorhaa.clocksync`. The two copies sync alarms with each other, also with a watch that is not a Pixel Watch.

The approach is based on [liongalahad/pixel-watch-alarm-sync](https://github.com/liongalahad/pixel-watch-alarm-sync) (no code was copied; the patches are written against the Morphe API).

| Patch | App | What it does |
|---|---|---|
| Change package name | Phone and watch | Changes the package name to `dev.senatorhaa.clocksync`, so on the phone the app installs next to the stock Clock. |
| Allow non-Pixel watches | Watch | Lets the app install and start on any Wear OS watch, and turns on alarm sync there. |

Known issue: in the patched phone app, city search in the world clock shows "Go online for more cities".

### Tested with

- Phone: Pixel 10 Pro XL, Clock `9.3 (1033234942)` (version code 76133281), the APKM bundle from APKMirror.
- Watch: OnePlus Watch 4 (Wear OS 6), Clock for Wear OS `6.12.195.877790408` (version code 60326770, armeabi-v7a APK).

The phone app requires Pixel phone features, so the patched phone app only installs on Pixel phones.

### Sign both apps with the same key

The phone and the watch app only see each other when both have the same package name and the same signing certificate. Morphe signs every patched app with a keystore, so patch both apps with the same one:

- Patch both apps in the same Morphe Manager, or both in the same Morphe Desktop install. Each keeps one keystore and reuses it.
- To use Morphe Manager for one app and Morphe Desktop for the other, move the keystore. Morphe Manager imports and exports it under Settings > Advanced. Morphe Desktop exports it under Settings > Signing > Export.
- Without `--keystore`, the CLI signs with the keystore configured in Morphe Desktop (export it from Settings > Signing). To be sure both runs use the same key, pass the same keystore file to both. The file must already exist. If it needs a password or an alias other than the default, add `--keystore-password`, `--keystore-entry-alias` and `--keystore-entry-password`.

  ```
  java -jar morphe-desktop-*-all.jar patch -p patches-*.mpp --keystore clock-sync.keystore -o clock-phone-patched.apk clock-phone.apkm
  java -jar morphe-desktop-*-all.jar patch -p patches-*.mpp --keystore clock-sync.keystore -o clock-watch-patched.apk clock-watch.apk
  ```

To check, run `apksigner verify --print-certs` on both patched APKs. The `SHA-256 digest` lines must be the same.

### Install

1. If an older patched copy of Clock with another package name is installed, uninstall it on both devices. Its alarms are not moved to the new app.
2. Phone: `adb -s PHONE_SERIAL install clock-phone-patched.apk`.
3. Watch: under Developer options, turn on ADB debugging and Wireless debugging. Pair with `adb pair WATCH_IP:PAIR_PORT`, connect with `adb connect WATCH_IP:CONNECT_PORT`, then run `adb -s WATCH_SERIAL install clock-watch-patched.apk`.
4. Open the patched Clock on both devices and allow notifications. If the watch app never asks, run `adb -s WATCH_SERIAL shell pm grant dev.senatorhaa.clocksync android.permission.POST_NOTIFICATIONS`.
5. In the patched phone Clock, open Settings > Alarms > Alarm sync, select the watch and confirm.

On the phone the stock Clock stays installed and keeps its own alarms. To stop them, delete them in the stock app or disable it with `adb -s PHONE_SERIAL shell pm disable-user --user 0 com.google.android.deskclock` (undo with `pm enable`).

### Build the Wear OS app from a script

`scripts/build-wear-apk.sh STOCK_WATCH_APK OUTPUT_DIR` patches a Clock for Wear OS APK you already have and signs it with your keystore. It first checks that the file is exactly the tested build (6.12.195.877790408) and refuses anything else. It never downloads an APK.

```
MORPHE_CLI_JAR=path/to/morphe-desktop.jar CLOCK_KEYSTORE=path/to/clock.keystore \
  scripts/build-wear-apk.sh watch-6.12.195.apk out
```

Use the same keystore that signs the phone app. `scripts/build-wear-apk.sh --check-update` reads the public release feed and tells you if a newer Wear OS build exists. The patches are only tested against 6.12.195.877790408, and Google renames internal classes between builds, so a newer build needs a check first.

No patched Google APK is distributed from this repo.

### Known limits

- The stock Clock for Wear OS does not install on a watch that is not a Pixel Watch, so there the patched app is the only Clock. On the phone, the stock and the patched Clock work side by side.
- Some names in the apps still use the stock package name. The scripts this approach is based on left them the same way:
  - On the watch, the `taskAffinity` of the launcher activities (`com.google.android.deskclock.*_LAUNCHER`).
  - On the watch, the retail mode tiles, which open activities of the stock package `com.google.android.deskclock`.
  - Intent action names and phenotype meta-data names.
  - On the phone, the intent filter host `com.google.android.deskclock` and the URI `content://com.google.android.deskclock/instances`.

## 🩹 Patches list

<!-- PATCHES_START -->

<!-- Do not modify this section by hand. The patch list is generated when release.yml creates a new release.
     
     This section shows one row for each app. The details of each patch are in PATCHES.md,
     which is generated at the same time.

     If you wish to manually keep this list updated then remove the PATCHES_START and PATCHES_END 
     comment blocks entirely. -->

#### A list of your patches will automatically be shown here after your first patches release is created.

&nbsp;

## 🚀 Getting development started

To start using this template, follow these steps:

1. [Setup](https://github.com/MorpheApp/morphe-documentation/blob/main/docs/morphe-development/README.md) your development environment.
2. [Create a new repository using this template](https://github.com/new?template_name=morphe-patches-template&template_owner=MorpheApp). Select create a new repository, and **enable 'Include all branches'** 
3. Enable "Allow GitHub Actions to create and approve pull requests" in your repo Settings > Actions > General > Workflow permissions
4. Update the [build.gradle.kts](patches/build.gradle.kts) file (Specifically, the 
   [group of the project](patches/build.gradle.kts#L1), and the [About](patches/build.gradle.kts#L6-L11))
5. Update the [README.md](README.md) file to be specific of your repo, and update the links in the [issue templates](.github/ISSUE_TEMPLATE).
6. Choose a name for your patches project. Keep in mind you must use a name that does not 
   imply authorship by the Morphe open source project. If unsure, then simply name these
   patches after yourself ("UserXYZ Morphe patches"). See the [NOTICE](NOTICE) for details. 
7. (Optional): Add `patches-bundle.png` to the project if you want a custom icon to show in
   Morphe Manager instead of your GitHub profile avatar.
8. (Optional): Set `INCLUDE_APP_ICONS = True` in [generate_patches_readme.py](.github/scripts/generate_patches_readme.py) to show app icons in the generated patches list.
9. (Optional): Sign your releases, so Morphe Manager refuses a release that was changed or swapped after you published it:
   1. Run `./gradlew generateSigningKey`. It creates `morphe-signing.pub` and `morphe-signing.key`.
   2. Commit `morphe-signing.pub`. Never commit `morphe-signing.key`, it is already ignored by git.
   3. Add the content of `morphe-signing.key` as the `MORPHE_SIGNING_KEY` secret in your repo
      Settings > Secrets and variables > Actions, then keep a backup of it somewhere safe and delete the file.

   Every release is signed from then on. If you lose the key or it leaks, create a new one the same way;
   users then have to confirm the new key in Morphe Manager before they get your next release.

10. Set up [AI issue triage](#-ai-issue-triage), or turn it off.

🎉 You are now ready to start creating patches!

## 🧑‍💻 Dev usage

To develop and release your Patches using this template:

- **Make all changes to the `dev` branch.**
- For local development work build your patches using the gradle task `./gradlew buildAndroid` to generate the mpp file found in `patches/build/libs/patches-*.mpp`. Apply your patches locally using Morphe Desktop tool like any other patch bundle.
- Always use [Semantic commit](https://kapeli.com/cheat_sheets/Semantic_Commits.docset/Contents/Resources/Documents/index) messages for commits. To keep it simple use only 3 commit message types: 
  - `feat: Added a new feature`
  - `fix: Some problem now fixed`
  - `chore: Random change you do not want in the user facing changelog`
- Commits of `fix:` and `feat:` will automatically generate new pre-releases and `chore:` will not create a new release.
- Users can apply your dev branch releases by enabling `pre-release` in Morphe Manager patch sources.
- When your dev branch is ready, and you want a stable release, merge dev branch to main (do not squash, and only merge).
- **Always use semantic release (release.yml)**. Do not manually upload or create releases by hand
  because many files must be updated and release.yml handles everything.

## 🤓 Tips
- See the [patcher documentation](https://github.com/MorpheApp/morphe-patcher/blob/main/docs/1_patcher_intro.md) for more examples of creating patches and fingerprints.
- Do not use AI to create new release scripts. The `release.yml` here already handles everything.
  If you need something custom with your releases then modify the existing `release.yml`
  and `.releaserc` instead of writing everything new from scratch.
- Do not manually edit or manually commit any generated files such as: `patches-list.json`,
  `patches-bundle.json`, `PATCHES.md`, `CHANGELOG.md`.  These files will be automatically updated by `release.yml`.
- Do not force push any semantic release commits as that will break all future releases.
  If you need to fix a broken release, it's always easiest to create a new release instead of 
  fixing an existing release.


## 🤖 AI issue triage

The [Issue triage](.github/workflows/issue_triage.yml) GitHub Action uses a free [OpenRouter](https://openrouter.ai)
AI model to help with new issues:

- It rewrites titles that do not match the issue text, as `bug:`, `feat:` or `question:`.
- It closes issues without enough information to act on, and asks the author for the missing details.
  When the author then edits the issue or replies, it is checked again, and reopened if there is enough
  information. This happens at most 2 times (`MAX_RECHECKS` in [triage.js](.github/scripts/issue-triage/triage.js)).
  Issues with logs, screenshots or other attachments are never closed.

### Setup

1. Create an [OpenRouter](https://openrouter.ai) account, then create an [API key](https://openrouter.ai/settings/keys).
2. In your repo, open Settings > Secrets and variables > Actions, and add the key as a **secret** named `OPENROUTER_API_KEY`.
3. Check that issues are enabled in Settings > General > Features.

Without the key, no issue is changed and each run only logs a warning. If you do not want AI triage, turn the
action off in the Actions tab > Issue triage > "..." menu > Disable workflow.

### Options

All are optional repository **variables** (Settings > Secrets and variables > Actions > Variables):

| Variable | Description |
|---|---|
| `OPENROUTER_MODEL` | The [model](https://openrouter.ai/models?q=free) to use. To add fallbacks, separate multiple models with commas. The default models are listed in `DEFAULT_MODELS` of [triage.js](.github/scripts/issue-triage/triage.js). |
| `ISSUE_TRIAGE_MODE` | Set to `dry-run` to only show the planned changes in the summary of each run. The AI is still used. |
| `ISSUE_TRIAGE_INCLUDE_MAINTAINERS` | Set to `true` to also triage issues of the repo owner, members and collaborators, which are skipped by default. Useful for testing. |

To triage an issue again, such as after a failed run, use Actions > Issue triage > Run workflow.

### Limits and privacy

- OpenRouter [limits free models](https://openrouter.ai/docs/api/reference/limits) to 20 requests per minute and
  50 per day, or 1000 per day after buying at least $10 of credits. An issue normally uses one request,
  plus one for each time it is checked again. Failed requests are retried with the fallback models.
- Free models come and go. If runs start to fail, set `OPENROUTER_MODEL` to another model.
- The text of issues is sent to OpenRouter and to the provider of the model, which may log it or use it
  for training. Your OpenRouter [privacy settings](https://openrouter.ai/settings/privacy) must allow the
  providers of the free models.


<!-- The patches end tag is intentionally placed here so the first release will clean up 
     this readme of all developer instructions above. -->
<!-- PATCHES_END -->

### 🛠️ Building locally

- Run `./gradlew buildAndroid`
- The built patches .mpp file is found in `patches/build/libs/patches-*.mpp`
- Patch the mpp file using [Morphe-Desktop](https://github.com/MorpheApp/morphe-desktop)
  like any other patch bundle.

See the [Morphe documentation](https://github.com/MorpheApp/morphe-documentation) for more information.

## 📜 License

Senator Patches are licensed under the [GNU General Public License v3.0](LICENSE)
