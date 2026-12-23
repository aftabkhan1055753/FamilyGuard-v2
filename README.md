# FamilyGuard

A two-app parental control project: `child-app` (runs on the child's phone)
and `parent-app` (runs on the parent's phone). They sync through Firebase.

This is a **scaffold**, not a finished product: core pieces (SMS sync,
encryption, pairing) are wired, but the UI layouts, screen mirroring, and
camera streaming need you to finish the layout XML, WebRTC signaling glue,
and Firebase project setup before this is a real working app.

## What's included
- `child-app/` — SMS sync + send, AES-256 encryption, foreground monitoring
  service, launcher icon, location tracking + geofencing, app usage/blocking,
  screen time enforcement, web/content filtering (VPN-based), SOS alert,
  remote device lock, screen mirroring + remote control (MediaProjection +
  WebRTC), remote front/rear camera (CameraX + WebRTC), notification sync,
  contact sync, installed-apps list, battery reporting, tamper detection,
  "request more time" flow
- `parent-app/` — pairing screen, dashboard skeleton, encrypted message view,
  send-message flow, family locator map, dark/light theme setting
- `assets/` — source SVGs for the icon and a dashboard illustration
- `docs/cloud-functions.md` — notes on the one feature (daily report) that
  needs a paid Firebase tier if done server-side

## Pieces that are scaffolded but need real work before they function
- **Web filtering** (`WebFilterVpnService.kt`) — the VPN tunnel is set up,
  but DNS packet parsing/blocking logic is not written; needs a small DNS
  decoding library
- **Camera streaming** (`RemoteCameraStreamer.kt`) — the CameraX-to-WebRTC
  frame bridge (`ImageAnalysis.Analyzer` → WebRTC `VideoFrame`) is stubbed;
  this conversion is fiddly and worth testing in isolation first
- Every `currentDeviceId()` / `intent_deviceId()` stub returns `null` —
  wire these to wherever you store the paired device ID locally (e.g.
  `SharedPreferences` written during pairing)
- UI layouts are still placeholders (`android.R.layout.simple_list_item_1`)
  so the project compiles, but nothing is laid out properly yet

## What you still need to add
- Firebase project (`google-services.json` in both `child-app/app/` and
  `parent-app/app/`) — create one for free at console.firebase.google.com,
  no card required on the Spark plan
- Layout XML for each Activity (the Kotlin files above reference
  `android.R.layout.simple_list_item_1` as a placeholder so the project
  compiles out of the box)
- WebRTC dependency + signaling code for screen mirroring / camera (see the
  earlier plan in this conversation for the schema)

## Building in Termux

Termux can't run the full Android Studio IDE, but it can run a JDK and
Gradle to produce a real APK from the command line.

```bash
# 1. Base packages
pkg update && pkg upgrade -y
pkg install -y git openjdk-17 gradle

# 2. Get the project (after you've pushed this zip's contents to GitHub)
git clone https://github.com/<your-username>/FamilyGuard.git
cd FamilyGuard

# 3. Android SDK command-line tools (one-time)
#    Termux has no Android SDK by itself — download the cmdline-tools
#    from https://developer.android.com/studio#command-tools, unzip it,
#    then accept licenses and install the build-tools/platform:
mkdir -p ~/android-sdk/cmdline-tools
# unzip the downloaded tools into ~/android-sdk/cmdline-tools/latest
yes | ~/android-sdk/cmdline-tools/latest/bin/sdkmanager --licenses
~/android-sdk/cmdline-tools/latest/bin/sdkmanager "platform-tools" "platforms;android-34" "build-tools;34.0.0"

# 4. Point Gradle at the SDK
cp local.properties.example local.properties
# edit local.properties: sdk.dir=/data/data/com.termux/files/home/android-sdk

# 5. Build the child app's debug APK
gradle :child-app:app:assembleDebug

# 6. Build the parent app's debug APK
gradle :parent-app:app:assembleDebug

# APKs land in:
# child-app/app/build/outputs/apk/debug/app-debug.apk
# parent-app/app/build/outputs/apk/debug/app-debug.apk
```

### Pushing to GitHub first (so step 2 above works)
From wherever you unzip this project on a computer:
```bash
git init
git add .
git commit -m "Initial FamilyGuard scaffold"
git branch -M main
git remote add origin https://github.com/<your-username>/FamilyGuard.git
git push -u origin main
```

### Notes on Termux builds
- First Gradle run downloads dependencies — needs internet, and is slow on
  mobile data the first time.
- Gradle + Android builds are memory-heavy; a phone with at least 4GB RAM
  free is recommended.
- `gradlew` here is a thin wrapper that calls Termux's own `gradle` package
  (the usual `gradlew` script expects a Linux glibc environment Termux
  doesn't fully provide) — using `gradle` directly, as shown above, is more
  reliable than `./gradlew` on-device.

## Firebase has been completely removed
There is no Firebase dependency anywhere in this project anymore - no
`google-services` plugin, no `firebase-*` libraries, no
`google-services.json` needed. The build will succeed with zero external
backend configuration.

In its place, both apps use a small local stub at
`.../com/familyguard/localstore/LocalBackend.kt` that mimics the handful
of Firestore/Auth method names (`collection()`, `document()`, `set()`,
`addSnapshotListener()`, `FirebaseAuth.getInstance()`, etc.) the rest of
the code was already calling. Only the `import` lines changed - the
calling code is untouched.

**What this means in practice: nothing syncs between the parent and child
app right now.** Every stub method is a no-op or returns empty data kept
in memory for that single run. SMS sync, location, pairing, messages,
alerts, remote commands - the UI and logic paths all run without crashing,
but no data actually travels from the child's phone to the parent's phone
(or anywhere) until you wire `LocalBackend.kt` up to a real backend:
- Point it at Firebase again (re-add the dependencies you'd be
  reintroducing), or
- Replace its internals with calls to your own server/API, or
- Use it purely for local on-device testing of each screen's logic

This was a deliberate tradeoff: a buildable, dependency-free project now,
in exchange for no real parent-child communication until a backend is
chosen and connected.

## Legal reminder
Default-SMS-handler access, camera, screen mirroring, location, web
filtering, and accessibility-based app blocking are all
disclosure-required under Google Play's policy for parental-control apps.
Keep the non-dismissible "monitored" notice in the child app, and note
that several OS-level indicators (camera dot, screen-sharing notification,
VPN key icon) cannot be hidden by app code — that's Android's own privacy
design, not a bug to work around.

Several permissions here (Accessibility Service, Device Admin, Notification
Access, "Usage access", default SMS handler) cannot be granted via a normal
runtime permission dialog — Android requires the child (or whoever sets up
the device) to turn each one on manually in Settings, by design, to stop
apps from silently acquiring this level of access.
