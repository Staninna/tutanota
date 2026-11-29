# Tuta Mail: droid fork

A personal fork of tutao/tutanota, maintained as a droid app: only the Android Mail app ships, as
signed GitHub releases. The fork keeps every server interaction as upstream has it (tuta-sdk,
entities, API calls, crypto stay untouched) and changes the client only: a native Material 3
Expressive shell around the web client, Material You colors, no upsells, Seedvault backups. Load
the droid skill with `/droid` before any branch, sync, signing or release work. When it isn't
available, the ground rules below are enough to work safely.

## This repo

- `origin` is the fork (Staninna/tutanota), `upstream` is tutao/tutanota.
- `my-main` holds all fork work and is the GitHub default branch. `master` mirrors `upstream/master`.
- Install mode: side by side. Application ID `de.tutao.tutanota.fork`, own file provider and
  contacts account type. Kotlin packages and the namespace stay `de.tutao.tutanota`: the web
  client maps native errors by Java class name.
- Only the Mail app (`app-android/app`) ships. Calendar and Drive are upstream's, untouched.
- The Android app is a WebView around the TypeScript web client in `src/`. A build is two steps:
  `node fork/build-android-web.js release` (web client into `build/`), then in `app-android/`
  `./gradlew :app:assembleFdroidRelease`. The `fdroid` flavor has no Google Play Billing.
- Toolchain: Node 24.17 (`nvm use 24.17.0`), Emscripten 3.1.59 with `upstream/bin` on PATH for
  `wasm2js`, Rust with the Android targets, NDK 28.2.13676358, JDK 21, `ANDROID_HOME`.
  The tracked `app-android/local.properties` points at `/opt/android-sdk`; Gradle falls back to
  `ANDROID_HOME`, so leave that file as upstream has it.
- `.github/workflows/release.yml` is the droid release workflow; it replaced upstream's release
  draft workflow. Upstream's test workflows only run on `dev-*` branches and PRs; leave them alone.

## Ground rules

- **Commit to `my-main`**, directly or through a short-lived branch merged into it. Upstream
  reaches `my-main` by merge; never rebase it.
- **`master` only fast-forwards from `upstream/master`.** If it has diverged, stop and ask.
- **A push to `my-main` is a release** (`v<versionName>-fork.<n>`, signed APK). The tip commit's
  body is the release notes. `[skip ci]` or docs-only pushes don't release.
- **Server traffic stays upstream's.** Fork code changes what the user sees, never what the
  client sends: no edits to `tuta-sdk/`, entity types, service calls or crypto.
- **Fork code lives in its own files, and upstream files only get `fork:` hooks.** See below.
- **Verify before committing:** `npm run test:types`, the web unit tests for fork modules, and
  `./gradlew :app:testFdroidDebugUnitTest`. Before pushing, build the minified release (above):
  R8 problems only show there. Emulator only, never a physical phone.
- **The laptop and its emulator are shared with other agents.** Use the running emulator
  (`ANDROID_SERIAL=emulator-5580`); never start or kill one, and touch only this fork's packages.
  Claim the screen with `~/code/android-apps/emu.sh claim tutanota <min>` and give it back with
  `emu.sh release tutanota`. Run every heavy job (any Gradle compile, test, lint or assemble, the
  web build, R8, `build-signed.sh`) through the shared queue:
  `~/code/android-apps/heavy.sh run tutanota -- <cmd>`. When a heavy job needs the screen, take the
  heavy slot first and the screen inside it: `heavy.sh run tutanota -- emu.sh run tutanota -- <cmd>`.
  Keep jobs short: one test class while iterating, not the full suite.
- **Signing keys are hands-off.** Only the droid scripts `signing-key.sh` and `build-signed.sh`
  touch them.
- **Backups:** Seedvault backup-ready via `res/xml/fork_data_extraction_rules.xml`. It keeps shared
  prefs and the WebView localStorage (all settings) and excludes databases and files, which are
  Keystore-bound or caches. A restore means logging in again. Check it when a change stores data.

## Fork code and hooks

Each fork change is in a fork file or marked where it touches upstream, so upstream syncs merge
cleanly and a conflict shows at a glance whose line it is.

- **New code goes in fork files.** Kotlin: `app-android/app/src/main/java/de/tutao/tutanota/fork/`.
  TypeScript: `src/applications/common/fork/` (`ForkApp.ts` has `isForkApp()`, which every web
  hook checks first so the web and desktop clients and upstream's tests behave as upstream) and
  `src/applications/mail-app/fork/` for Mail-only code. `src/ui/` never imports from
  `src/applications/`, so fork code that `src/ui/` needs (the Material You theme) lives in
  `src/ui/fork/`. Web tests: `test/tests/fork/`, run with `cd test && node test -f fork`. Build
  scripts: `fork/`. Resources get a `fork_` prefix.
- **An upstream file gets a hook, not logic.** A hook is the smallest edit that hands off to fork
  code, usually one call. Once it needs more than a call and a condition, move the body into a fork
  file and call that.
- **Every changed upstream line carries `fork: <why>`** in the file's comment syntax (`//`, `#`,
  `<!-- -->`); a multi-line hook gets the comment on the line above.
- **Native and web talk over the fork channel**, never through `ipc-schema`: regenerating IPC
  rewrites about 250 committed upstream files. The channel is the native shell's: the web side
  (`src/applications/mail-app/fork/ForkShell.ts`) posts its state as JSON to the JavaScript
  interface `window.forkShell.postState`, and `ForkShell.kt` sends taps back by calling
  `window.forkShellCommand(json)`. The web client decides which native bar shows by rendering a
  hidden marker where upstream renders its own bar.
- **List every hook** with:

      grep -rn "fork:" src buildSrc app-android/app app-android/gradle .github/workflows test/tests/Suite.ts | grep -v "/fork/"

- **Bundles:** a new fork web folder needs a chunk rule in `buildSrc/RollupConfig.js`
  (`getChunkName`), and a fork module imported by boot code (like `ThemeController`) calls
  `EnvProvider.assertMainOrNodeBoot()`. Only the minified build catches either.

- **In a sync conflict on a `fork:` line,** take upstream's version of the line and put the hook
  back on top of it.

## Known limits

- Security-key (WebAuthn) 2FA can't finish: Tuta's server page whitelists the official package
  names for the callback. TOTP works.
