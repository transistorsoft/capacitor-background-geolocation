# CHANGELOG

## 9.10.0 &mdash; 2026-12-10

* [Changed][iOS] With CocoaPods, this version needs one change to your app. CocoaPods trunk has accepted no new versions since 2026-12-02, so its newest TSLocationManager is 4.9.1, and this version requires 4.10.0. Without the change, `pod install` fails with `CocoaPods could not find compatible versions for pod "TSLocationManager"`, followed by `None of your spec sources contain a spec satisfying the dependency` or by a line blaming a higher minimum deployment target, which is not the cause. Apps created with Capacitor CLI 8 or later build with Swift Package Manager and need nothing; `npx cap spm-migration-assistant` moves an older app to it. To stay on CocoaPods, inside `target 'App'` in `ios/App/Podfile`, add `pod 'TSLocationManager', :podspec => 'https://raw.githubusercontent.com/transistorsoft/native-background-geolocation/4.10.0/TSLocationManager.podspec'`, then run `pod update TSLocationManager` in `ios/App`. With a `Podfile.lock`, `pod install` and `npx cap sync` alone fail; `npx cap sync` keeps the line. The line names one version: change it in the URL to take a later 4.10.x (WO-217)
* [Added] `getCurrentPosition()` takes an `allowStale` option (default `true`). With `allowStale: false`, it returns a location the device fixed before the call only when that location is no older than `maximumAge` when the call returns, and a new location at any age; with nothing it may return, it rejects with a timeout error (`408`). With the default, when no new location arrives before the `timeout`, the call returns the last known location, whatever its age (react-native-background-geolocation #2683) (WO-224)
* [Fixed] `getCurrentPosition()` no longer returns at once with an old location that iOS or Android delivers as a new one. When location updates start, the OS often delivers its last known location first, sometimes minutes old. The SDK counted it as one of the call's `samples`, so with `samples: 1`, or once its other samples were spent, the call returned that location before a new one could arrive. A location fixed before the call is no longer a sample: unless it already meets `desiredAccuracy` and `maximumAge`, the call waits for new locations, and returns the old one only if none arrives before its `timeout`. On the iOS Simulator, a fixed location sends no new locations, so a call with the default `maximumAge` of `0` now waits out its whole `timeout` (`locationTimeout` when not set, 60 seconds by default) before it returns: pass a `maximumAge`, or play a route such as City Run. The location requests the SDK makes itself, such as the one for a `motionchange`, no longer count it as a sample either. On Android with Approximate location only, where the SDK takes a single sample, a location from before the call still ends it at once, as before, unless `allowStale` is `false` (react-native-background-geolocation #2683) (WO-224)
* [Fixed][iOS] Each new location now reaches `getCurrentPosition()`. The SDK gave the call the most accurate location so far instead, so after a precise old location the fresher ones never reached it, a `watchPosition()` running at the same time received that one location again with every update, and `onLocation` received it as a `sample` each time (WO-224)
* [Fixed][iOS] When iOS reports an error such as `kCLErrorLocationUnknown` during a `getCurrentPosition()` call and no location follows within 5 seconds, the call now ends with the location it would return at its `timeout`, and fails with iOS's error only when it has no location to return. It failed with iOS's error before, even when it had received some of its `samples`. An error from before the call no longer ends it early, and a second error within 5 seconds of the first no longer leaves the call waiting out its whole `timeout` (WO-224)
* [Fixed][iOS] While the device is stationary, failures of the SDK's own location check for movement no longer reach the `onLocation` error callback (WO-224)
* [Changed] Requires `tslocationmanager` 4.8.0 on Android (`4.8.+`, was `4.7.+`) and TSLocationManager 4.10.0 on iOS (`~> 4.10.0`, was `~> 4.9.0`; `.upToNextMinor(from: "4.10.0")` with Swift Package Manager), which carry the `getCurrentPosition()` changes above. The build overrides an `ext.tslocationmanagerVersion` older than 4.8.0, with a warning (WO-224)
* [Types] Requires `@transistorsoft/background-geolocation-types` 5.5.0. `CurrentPositionRequest`
  declares `allowStale`, so `getCurrentPosition({allowStale: false})` now compiles. The package also
  ships an ES module build beside the CommonJS one (types 5.4.0), so Angular no longer warns that it
  "is not ESM" (WO-224)
* [Docs] Correction to the 9.4.0 entry "`getCurrentPosition()` rejected with a `408` timeout": when no new location arrives before the `timeout`, iOS resolves with the newest cached location whatever its age, not only one that satisfies `maximumAge`, so that entry's last sentence does not hold. Android has done the same since `tslocationmanager` 4.5.1. Check the returned location's `timestamp`, or pass `allowStale: false` (WO-224)

## 9.9.0 &mdash; 2026-12-08

* [Added] Capacitor 9 support. The plugin accepts Capacitor 8 or 9 (`@capacitor/core` `^8.0.0 || ^9.0.0`), so `npm install` in a Capacitor 9 app no longer needs `--legacy-peer-deps`. With Swift Package Manager on Capacitor 9, the first `npx cap sync` after an install warns that this plugin "is built for Capacitor 8, it might cause issues". The warning is expected: the plugin's `Package.swift` names Capacitor 8's Swift package so that Capacitor 8 apps keep building, and Capacitor 9's CLI points it at Capacitor 9 when it syncs (#415) (WO-222)
* [Changed][Android] The plugin's `build.gradle` no longer uses what Gradle 10 removes (reading the root project's properties through `project.hasProperty()`, and `prop value` assignments), so Gradle prints no deprecation warnings for it, on Capacitor 8 or 9 (WO-222)
* [Docs] `activity.stopDetectionDelay` (iOS) is in milliseconds, which its documentation didn't say. Before version 9 it was in minutes. The migration guide now lists the change. Multiply an older value by 60000: `2` (minutes) becomes `120000` (react-native-background-geolocation #2691) (WO-210)

## 9.8.1 &mdash; 2026-11-25

* [Changed][Android] The Android setup no longer asks for `shrinkResources false`: release builds can shrink resources, and an app that set it for an older version can remove it. Resources you name only in your config (`app.notification.smallIcon`, `largeIcon`, `layout`) need a keep file in your app, and a release build that shrinks resources may leave out the SDK's debug sounds. See help/INSTALL-ANDROID.md (WO-200)
* [Changed][Android] The plugin's ProGuard rules no longer keep the SDK's `R` classes. Keeping them kept every SDK resource, so a release build that shrinks resources could not leave out the debug sounds (WO-200)

## 9.8.0 &mdash; 2026-11-18

* [Changed][iOS] Requires TSLocationManager 4.9.0. TSLocationManager 4.9.0 requires TSBackgroundFetch 4.2.1 or any later 4.x, and iOS 15: your app's iOS deployment target must be 15.0 or later. CocoaPods: `~> 4.9.0` (was `~> 4.8.0`). Swift Package Manager: `.upToNextMinor(from: "4.9.0")` (was 4.8.0), transistor-background-fetch `from: "4.2.1"` (was 4.0.5), and the package's iOS minimum is 15 (was 14), which Xcode 26 needs to build against TSLocationManager 4.9.0. The plugin can now be used together with @transistorsoft/capacitor-background-fetch 8.2.0 and later, which requires TSBackgroundFetch 4.2. After upgrading: with CocoaPods, run `pod update TSLocationManager TSBackgroundFetch` (`pod install` alone keeps the versions in `Podfile.lock`); with Swift Package Manager, update your packages. Use one package manager for both plugins (WO-194)

* [Changed][iOS] The podspec's iOS minimum is 15.0 (was 13.0). Xcode 27 refuses any deployment target below
  15.0 as an error; Capacitor 8 already lifts every pod to 15.0 in `assertDeploymentTarget`, so an app on
  Capacitor 8 builds as before.

## 9.7.2 &mdash; 2026-10-29

* [Fixed][Android] An ANR at launch ("Input dispatching timed out") on a device where the SDK takes a long time to
  load its stored configuration. The plugin built the SDK on the main thread as the app started, and waited there
  for the configuration to load, for as long as that took. It now builds it on the plugin's own thread, ahead of the
  app's first call, so nothing the app calls runs before it. Requires tslocationmanager 4.7.8 or later: an older
  `ext.tslocationmanagerVersion` in your app's root `build.gradle` is raised to 4.7.8, with a warning in the build.

## 9.7.1 &mdash; 2026-10-26

* [Changed] `removeGeofences([])` now removes no geofence. An empty list used to remove every geofence, as
  `removeGeofences()` with no argument does, so a call whose list turned out empty, for example one filtered
  down to nothing, deleted them all. `removeGeofences()` with no argument, with `undefined` or with `null`,
  still removes every geofence. If your code passes `[]` to remove them all, call `removeGeofences()`
  instead. The same holds for a command your server returns: `["removeGeofences"]` removes every geofence and
  `["removeGeofences", []]` removes none. An argument that is not a list now rejects and removes nothing; it
  used to remove every geofence. (WO-055)
* [Changed][Android] `removeGeofence(identifier)` and `removeGeofences(identifiers)` now reject with
  `deleted X of Y geofences` when an identifier is not found, after removing the ones that were found, as on
  iOS. Android used to resolve `true`. Code that removes an identifier that may not exist must catch the
  rejection. (WO-054)
* [Fixed] `removeListeners()` no longer silences an active `watchPosition`. It removed every listener the plugin
  holds, including the one a watch delivers its locations through, so the watch delivered nothing more, and on
  Android the plugin then stopped the watch at its next location. It now removes only the subscriptions made with
  the `on*` methods and leaves a watch running, as React Native, Cordova and Flutter do. If your app relied on
  `removeListeners()` to end a watch, call `remove()` on the subscription `watchPosition()` returned. (WO-097)
* [Changed][Android] The plugin takes `tslocationmanager` `4.7.+` by default again, where 9.6.1 through 9.7.0
  pinned an exact version. An app that sets no `ext.tslocationmanagerVersion` of its own now picks up each native
  patch release at its next build, as it already does on iOS (`TSLocationManager` `~> 4.8.0`). An app that sets
  its own version keeps it.

## 9.7.0 &mdash; 2026-10-09

* [Added] The configuration the SDK stores on the device is now encrypted. `http.headers`, `http.params`,
  `persistence.extras`, the `authorization` tokens and the rest of your config were stored as plain text in
  the app's private storage (`SharedPreferences` on Android, `NSUserDefaults` on iOS). They are now stored
  encrypted with AES-256-GCM, under a key held in the Android Keystore or the iOS Keychain. The key stays on
  the device and is not included in a backup. Only the SDK's runtime state (`enabled`, `isMoving`,
  `trackingMode` and the like) stays in plain text. There is no new option and nothing to change in your app:
  a config stored by an earlier version is read as before and stored encrypted the first time the app runs on
  this version. If the Keystore or Keychain cannot be used at that moment, the stored config is left as it is
  and converted at a later launch. Not covered: the SDK's SQLite database of recorded locations is not
  encrypted, and values you put in `persistence.extras` are copied into every location recorded there. (#406)
  (WO-134)
* [Changed] A stored config that cannot be decrypted is left untouched, and the SDK waits for your app. That
  is the case after a backup is restored onto another device, because the key is not in the backup; on
  Android, after the app is reinstalled and its data restored, because uninstalling deletes the key; and after
  a Keystore or Keychain error. The SDK then starts stopped, on its default config, and treats the launch as a
  first launch, so `ready()` applies the config you give it whatever `reset` says, and tracking resumes if it
  was on when the config was stored. After a restore onto a new phone, tracking therefore resumes the first
  time the app is opened and calls `ready()`; anything the app had set afterwards with `setConfig()` has to be
  set again. Until `ready()` is called, nothing is recorded and nothing stored is overwritten. (WO-134)
* [Changed] An earlier version of the plugin cannot read the encrypted config. If an app is rolled back to
  one, the SDK runs on its default config, and background tracking stops, until the app is next opened and
  calls `ready()`; on Android tracking is also switched off, so the app must call `start()` again. An app that
  calls `ready()` with `reset: false` must call it once with `reset: true`, or its config is not applied.
  (WO-134)
* [Changed][iOS] An app that deletes its own generic-password Keychain items, for example a logout routine
  that clears the Keychain, deletes the SDK's key with them (its service is
  `com.transistorsoft.tslocationmanager.config`). The SDK stores the key again the next time the config
  changes. If the app is terminated before that, its next launch finds a config it cannot decrypt, which is
  handled as described above. (WO-134)
* [Fixed][iOS] The values of `http.headers` are now masked in the SDK's log, as they already were on Android.
  With `logger.logLevel` at debug or above (the default is off) the SDK logs its config at launch; the
  `authorization` tokens were masked there and the header values were not, so an `Authorization` header or an
  API key ended up in a log that may be emailed or attached to a support request. The header names are still
  shown, with the first five characters of a longer value. The debug line logged after a token refresh no
  longer includes the server's response, which carried the new access and refresh tokens. (WO-134)
* [Fixed][Android] Setting `app.notification` or `geolocation.filter` to the values they already have is no
  longer treated as a change. A `setConfig()` that supplied either of them with unchanged content, or a
  `ready()` with an unchanged config, wrote the whole config to storage again every time, so an app that
  refreshes its notification text on every location wrote the config on every location, whether or not the
  text differed. A group now counts as changed only when one of its settings does.
* [iOS] Minimum `TSLocationManager` is now 4.8.0 (pinned `~> 4.8.0`, CocoaPods and Swift Package Manager).
  Besides the encrypted config, it brings what 4.7.3 added: `destroyLocations` as a command of the response
  RPC, so a server can make a device delete its queued locations, for example with
  `[["stop"], ["destroyLocations"]]` (send it only to app versions that have it: an earlier iOS version runs
  no further RPC command until the app restarts); the RPC commands in a `401` response are now run, where iOS
  read them only after a successful token refresh and a second `401`; a command the SDK does not know,
  `setOdometer`, `resetOdometer` or a command given an argument of the wrong type no longer stops every RPC
  command after it, and a malformed command can no longer crash the app; and `destroyLog`, documented as an
  RPC command, now deletes the log.
* [Android] Minimum `tslocationmanager` is now 4.7.0. The plugin pins that version, and raises an older
  `ext.tslocationmanagerVersion` to it with a build warning. Besides the encrypted config, it brings what
  4.6.3 and 4.6.4 added: `destroyLocations` as a command of the response RPC; `startSchedule`, `stopSchedule`,
  `setOdometer` and `resetOdometer` sent as RPC commands no longer stop every command after them;
  `http.timeout` now sets all four of the HTTP client's limits and applies as soon as it changes, where a
  request with `http.timeout` above 10000 still failed with `status: 0` after 10 s without data; and the
  motion-activity subscription is re-registered about once an hour while the device is stationary, so one that
  Play Services has stopped delivering is restored without waiting for the next trip (#407).

## 9.6.2 &mdash; 2026-10-06

* [Fixed][Android] The build no longer fails on Android Gradle Plugin 9 with `Could not get unknown property
  'applicationVariants'`. `android/app.gradle`, which an app applied from its `android/app/build.gradle` as a
  setup step before 9.0, used an API that Android Gradle Plugin 9 removed. The script is now empty: it was
  meant to strip the SDK's debug sound files from release builds, which it no longer did. The
  `apply from: ".../app.gradle"` line can be removed from the app (#410).
* [Fixed][Android] The plugin's `android/build.gradle` no longer references `proguard-android.txt`, which
  Android Gradle Plugin 9 rejects (#410).

## 9.6.1 &mdash; 2026-10-05

* [Fixed][Android] `addGeofences()` no longer occupies Capacitor's plugin thread while it builds the
  geofences. The plugin built every geofence, computing each polygon's enclosing circle, on the one thread
  Capacitor runs every plugin method on, so adding thousands of polygons in one call held every other
  plugin call until they were built. They are now built on the SDK's background thread. (WO-107)
* [iOS] Minimum `TSLocationManager` is now 4.7.2 (pinned `~> 4.7.2`, CocoaPods and Swift Package Manager).
  Among its fixes: `stop()` now releases the location monitoring that an earlier run of the app left
  registered with iOS, which kept waking a stopped app; `preventSuspend` no longer stops a few minutes into
  the background; and `persistence.maxRecordsToPersist`, `maxDaysToPersist` or `persistMode` set to a string
  that is not a whole number takes the setting's default, where iOS read it as `0`.
* [Android] Minimum `tslocationmanager` is now 4.6.2. The plugin pins that version in place of `4.6.+`, and
  raises an older `ext.tslocationmanagerVersion` to it with a build warning. Among its fixes: a location the
  SDK has already processed is no longer handed to it again after Android kills the app's process; the SDK's
  foreground services no longer do work on the main thread for every location, which Android could report as
  the app not responding; `stop()` no longer blocks the main thread for longer the more geofences are
  stored; and a stationary-geofence EXIT is accepted whenever its location is provably outside the region,
  however poor that location's accuracy (#407).

## 9.6.0 &mdash; 2026-09-27

* [Types] Requires `@transistorsoft/background-geolocation-types` 5.3.8. `GeoConfig` declares
  `locationTimeout`, the time in seconds `getCurrentPosition()` waits for a location when the call
  passes no `timeout` of its own (default `60`), so `geolocation: {locationTimeout: 30}` now compiles.
  `Coords.floor` is typed `number | null`: iOS sends `null` when it reports no floor. Under
  `strictNullChecks`, code that assigns `floor` to a `number | undefined` no longer compiles; test
  `floor != null` rather than `floor !== undefined`.
* [Docs] `getCurrentPosition()`'s `timeout` defaults to `geolocation.locationTimeout`, `60` seconds
  unless you change it, not `30` as documented. The key is now declared, so
  `geolocation: {locationTimeout: 30}` compiles (it failed with *TS2353*), and the migration guide's
  mapping table lists the flat `locationTimeout`, which moves to `geolocation`. (WO-072)
* [Docs] `Location.age` is in seconds, with millisecond precision (e.g. `1.234`), not milliseconds
  as documented. Every SDK has reported seconds since this major version; before it, `age` was an
  integer number of milliseconds. The migration guide now says so under Breaking Changes. (WO-065)
* [Fixed] `findOrCreateTransistorAuthorizationToken(orgname, username)` and
  `destroyTransistorAuthorizationToken()` without a url now use `https://tracker.transistorsoft.com`,
  as on the other Background Geolocation SDKs. The default was `http://`, which Android 9+ and iOS
  refuse unless the app allows cleartext traffic or arbitrary loads, so registration failed, the call
  resolved a `DUMMY_TOKEN`, and locations were never uploaded to the demo server. A token already
  registered over http is kept, because tokens are cached by host. A url you pass is used as given. (WO-063)
* [Fixed] `BackgroundGeolocation.ActivityType`, `Event`, `LocationRequest` and `NotificationPriority`
  now exist at runtime, like the other eleven enum objects. They type-checked but were `undefined`, so
  `BackgroundGeolocation.NotificationPriority.High` threw a `TypeError`, and with `require()` a
  destructured `const { Event } = require('@transistorsoft/capacitor-background-geolocation')` was
  `undefined` too. The `EVENT_*`, `NOTIFICATION_PRIORITY_*`, `ACTIVITY_TYPE_*` and
  `LOCATION_AUTHORIZATION_*` constants are unchanged. (WO-052)
* [Fixed] `transistorAuthorizationToken` has done nothing since 9.0.0. `ready()`, `reset(config)` and
  `setConfig()` passed it to the native SDK untouched, and the native SDK does not know the key, so
  `http.url` and `authorization` were never set and no location was uploaded to the demo server. The
  token now sets `http.url` and `authorization` again, as it did in 8.x and as it does on React Native.
  (WO-048)
* [Fixed][iOS] `startSchedule()` and `stopSchedule()` now call the SDK on the main thread, as `start()`
  and `ready()` already do. They ran on Capacitor's plugin queue, so starting inside an open schedule
  window started tracking off the main thread. From TSLocationManager 4.7.1, the
  scheduler runs only on the main thread; called from the plugin queue, both methods would resolve a
  `State` read before the scheduler had started or stopped. (WO-043)
* [Fixed][iOS] `ready()` and `reset(config)` now apply your configuration as one change. The
  configuration was reset silently and yours re-applied against the defaults. That had two effects.
  Settings you had not changed were reported as changed on every launch, and each launch parsed your
  `schedule` a second time on another thread. A setting your new configuration left out went back to
  its default without the SDK being told: remove `schedule` from your config and the scheduler stayed
  flagged as enabled, then resumed by itself when a later version added a schedule back. The SDK now
  hears only real changes, including a return to the default. Requires TSLocationManager 4.7.1. (WO-039)
* [Fixed][iOS] `reset()` with no configuration now notifies the SDK of the defaults it restores, and
  saves them at once. They were applied silently, so the SDK went on acting on your previous settings,
  and they were saved only when the app next went to the background. (WO-039)
* [Changed] `changePace()` now resolves the `State` its TypeScript declaration has always promised
  (`Promise<State>`). It previously resolved nothing at all on both platforms — the promise settled
  with `undefined` — so no existing code can be reading a field off it. If you want the flag,
  `state.isMoving` is it. (WO-033)
* [Fixed] `registerHeadlessTask()` exists, as a no-op that logs a warning (as on Cordova). The
  TypeScript types declare it for every SDK, but Capacitor did not implement it, so calling it threw
  `registerHeadlessTask is not a function`. Capacitor has no JavaScript runtime while the app is
  terminated, so the callback is never run. On Android, receive headless events in a native
  `BackgroundGeolocationHeadlessTask` class in your app's package instead — see
  [Android Headless Mode](https://github.com/transistorsoft/capacitor-background-geolocation/wiki/Android-Headless-Mode).
  iOS has no headless state: it relaunches your app in the background.

### Android

* [Fixed][Android] Recreating the app's Activity for a configuration change is no longer treated as
  app termination. The default Capacitor `android:configChanges` omit `fontWeightAdjustment` and
  `fontScale`, so toggling Bold text or changing the system font size destroys and recreates
  `MainActivity`. The SDK treated that as termination: with `stopOnTerminate: true` (the default)
  tracking turned off while the app stayed on screen, the reloaded app's `ready()` reported
  `enabled: false`, and events went to the headless task until the app next came back to the
  foreground. A recreation now only stops an active `watchPosition`, whose WebView is gone; a real
  destroy still terminates as before. Requires `tslocationmanager` 4.6.0, which carries the matching
  native fixes.
* [Fixed][Android] Calling `reset(config)` while tracking could open the "Allow all the time"
  background-location dialog for a `WhenInUse` app, the motion-permission dialog for an app with
  `disableMotionActivityUpdates: true`, or switch `useSignificantChangesOnly` off and back on —
  even when the configuration had not changed. The configuration was reset to the defaults and yours
  re-applied in two steps, and the SDK acted on the defaults in between. `reset(config)` and
  `ready()` now apply your configuration as one change, so settings whose value has not changed are
  no longer switched to the default and back. This also keeps the recreation fix above from exposing
  the reloaded app's `ready()` to the same problem.
* [Fixed][Android] `ready()` on a later launch no longer switches a running scheduler off. Resetting
  the configuration briefly applied the empty default `schedule`, which stopped the scheduler and
  could start tracking outside the schedule window until your app called `startSchedule()` again.
  The scheduler now stays on.
* [Fixed][Android] Calling `reset()`, `ready()` or `setConfig()` without a configuration, or
  `addGeofence()` / `addGeofences()` without an argument, crashed the app with a
  `NullPointerException` instead of rejecting. `reset()` and `ready()` now use the default
  configuration (as on iOS), `setConfig()` applies nothing, and the geofence methods reject. Only
  JavaScript callers could reach this: the TypeScript signatures require the argument.

* [Fixed] `destroyLocations()`, `destroyLocation()`, `addGeofence()`, `addGeofences()`,
  `removeGeofence()` and `removeGeofences()` resolve `true`, as their TypeScript declarations
  say and as React Native and Flutter always have; they resolved `undefined`. Nothing needs
  changing in your code. (WO-028)
* [Types] Requires `@transistorsoft/background-geolocation-types` 5.3.5. Its declarations catch up
  with what every SDK already resolves: `setOdometer()`/`resetOdometer()` are `Promise<Location>`,
  `startSchedule()`/`stopSchedule()` `Promise<State>`, `destroyLocations()`/`destroyLocation()`
  `Promise<boolean>`, and `reset()`'s `Config` is optional. (WO-028, WO-035, WO-036) It adds
  `Event.NotificationAction`. `EVENT_NOTIFICATIONACTION` and `onNotificationAction()` now take the
  event name from it instead of a hardcoded string. The name is unchanged: `'notificationaction'`.
  `GeoConfig` no longer declares `stopOnStationary` or `disableStopDetection`: no SDK ever read them
  under `geolocation`, so set them under `activity`. `State` no longer declares `reset` or
  `transistorAuthorizationToken`, which are inputs no SDK reports back, and `Location.geofence` is a
  `GeofenceTrigger` (`{identifier, action, timestamp, extras?}`), the summary every SDK sends.
  TypeScript code that set either key under `geolocation`, or read `location.geofence.location`, no
  longer compiles.

### Native SDK versions

* [iOS] Pin `TSLocationManager ~> 4.7.1` — `-[TSConfig resetWithDictionary:]` (WO-039) and the scheduler fixes (WO-038, WO-041, WO-043, WO-044)
* [Android] Pin `tslocationmanager 4.6.+`

## 9.5.0 &mdash; 2026-09-07

* [Added] `requestPermission(permission?)` accepts an optional `Permission.Location` /
  `Permission.Motion` selector — request location and motion separately, each independently
  awaitable, instead of the all-at-once dialog storm. The no-argument form keeps requesting
  everything the configuration requires (see the iOS note below for the one behavioural change).
  Reach the enum through the class static: `BackgroundGeolocation.Permission.Location`. Requires
  `@transistorsoft/background-geolocation-types` 5.3.1 and the native SDKs below. (WO-007)
* [Fixed] Named value imports (`import { Permission, AuthorizationStatus, LogLevel, ... }`) now
  exist at runtime for ESM consumers. `index.d.ts` has always re-exported the shared types
  package, but the runtime module exported only the default class, so Vite/webpack builds failed
  with *"does not provide an export named ..."*. `require()` consumers are unaffected —
  `module.exports` is still the `BackgroundGeolocation` class. (WO-007)
* [Added] `AuthorizationStatus.DeniedAlways` — the motion permission was permanently denied; only
  the device's Settings app can restore it (Android: after two user denials; iOS: a single motion
  denial is already permanent). Reported by `requestPermission(Permission.Motion)`; it never
  appears in `providerchange` events. (WO-007/WO-014)

* [Fixed] Upgrading the plugin from 4.x to 5.x silently discarded the persisted v4-era
  configuration, so a device updated over-the-air came back unconfigured and stopped tracking. The
  v4 config is now imported on the first launch after the upgrade — `enabled`, `trackingMode`,
  `schedulerEnabled`, the odometer and the full config (`url`, `headers`, `params`, `schedule`,
  `authorization`, …) are all carried over. The import is a strict no-op when v5 state already
  exists, and the original v4 archive is preserved for rollback. On iOS, a license-locked App Store
  build backs the archive up but does not import it. (WO-001)

### iOS

* [Changed][iOS] `requestPermission()` (no argument) now also requests the Motion & Fitness
  permission after the location flow resolves, matching Android, where it always has. The motion
  prompt therefore moves from `start()` to `requestPermission()` for apps that pre-request — the
  total number of dialogs is unchanged, and the call still resolves with the *location*
  authorization status. Ensure `NSMotionUsageDescription` is present in `Info.plist` (it has always
  been required for `start()`); the SDK skips the motion step when that key is absent, or when
  `disableMotionActivityUpdates` is `true`. (WO-007)
* [Fixed][iOS] Location tracks were snapped to roads regardless of the configured `activityType`.
  The SDK hardcoded `AutomotiveNavigation` when the tracking manager initialized and applied the
  configured value only when it later *changed*, so every steady-state launch tracked as automotive
  navigation. Apps that never configure `activityType` now get the documented default (`Other`, no
  road-snapping), and the configured value is re-asserted each time tracking engages. (WO-009)
* [Fixed][iOS] Changing `useSignificantChangesOnly`, or switching from location tracking to
  geofences-only, delivered a phantom geofence ENTER for a geofence the device had never left, plus
  a spurious `enabledchange` pair. Both were implemented as a full internal stop/start, and that
  teardown stopped geofence monitoring — which resets each geofence's entry state, so the restart
  re-fired `geofenceInitialTriggerEntry`. Each now re-engages only the location-update mechanism. A
  real `stop()` still resets entry state, as before. (WO-012)
* [Fixed][iOS] The odometer could jump by the distance to a long-abandoned location — e.g. +7.9 km
  on a device that had not moved — after any `stop()`/`start()` or tracking-mode round trip, and
  could book an entire untracked journey (stop at home, drive, start at work) as travelled distance.
  Resetting the odometer clears its reference point, but the next `motionchange` then substituted a
  stale reference from elsewhere in the SDK. A reset now means what it says: the first fix after it
  establishes a new reference and accumulates nothing. (WO-012)
* [Fixed][iOS] A successful `motionchange` now advances the SDK's last-known location. It was
  written only by the location-update stream, so a parked device — updates off, no
  significant-change deliveries — could hold a last-known position hours old and arbitrarily distant
  for the life of the process, which fed the stationary-region placement used at app terminate.
  (WO-012)
* [Fixed][iOS] The `motionchange` event now reports the odometer including the leg it just recorded.
  It was emitted before that leg was added, so breaking out of a stationary region — the largest
  single step the odometer takes — delivered a `motionchange` carrying the previous total, leaving
  your app's last-known odometer a full leg behind. (WO-012)

### Android

* [Fixed][Android] Toggling `useSignificantChangesOnly` at runtime delivered a phantom geofence
  ENTER for a geofence the device was parked inside, plus a spurious `enabledchange` pair. Both
  directions of the transition routed through a full stop, whose teardown resets each geofence's
  entry state — so the re-registration that followed re-fired the initial-trigger ENTER. Each
  direction now sheds only what the mechanism change actually requires. A real `stop()` still resets
  entry state, as before. (WO-012)
* [Fixed][Android] A permission request that the OS cancelled — which happens whenever another
  permission request is already in flight — was reported to your app as **granted**. All permission
  requests are now serialized through an app-global queue, and a cancelled request is re-dispatched
  instead of resolving. (WO-007)
* [Fixed][Android] Two overlapping permission requests resolved against each other: the second
  caller's permission list was silently discarded and its callback answered with the first request's
  result. Each caller now resolves against its own request. (WO-007)
* [Fixed][Android] A duplicate permission request queued behind an identical one re-showed the
  dialog the user had just dismissed. Because Android permanently denies a permission after two
  denials, a single user "deny" could consume both strikes and leave the permission permanently
  denied. Duplicate requests now coalesce onto one OS result. (WO-007)
* [Fixed][Android] Rotating the device while a permission dialog was open — or finishing the hosting
  Activity — lost the result and wedged every later permission request for the life of the process.
  The permission host now survives configuration changes, and a watchdog releases the queue if a
  result never arrives. (WO-007)
* [Fixed][Android] Cancelling the `backgroundPermissionRationale` dialog revealed a second,
  identical dialog behind it whenever more than one SDK flow requested background permission at once
  (for example an app calling `start()` and `requestPermission()` together). Concurrent flows now
  coalesce onto a single rationale dialog. (WO-008)
* [Fixed][Android] A `backgroundPermissionRationale` dismissed without a button press — the app
  backgrounded, an incoming call — orphaned the flow waiting on it, so `requestPermission()` never
  settled. The flow now always completes. Unlike pressing Cancel, an accidental dismissal does not
  suppress the rationale for later attempts. (WO-008)

### Native SDK versions

* [iOS] Pin `TSLocationManager ~> 4.6.0` (CocoaPods)
* [iOS] Pin `native-background-geolocation from: 4.6.0` (Swift Package Manager)
* [Android] Pin `tslocationmanager 4.5.+`

## [9.4.0] &mdash; 2026-08-30

### iOS

* [Fixed][iOS] A **polygon** geofence stopped producing ENTER/EXIT events after the app was
  terminated and relaunched while the device stayed inside the geofence's containing circle.
  iOS keeps monitored regions registered across app termination, so on relaunch the SDK skipped
  re-registering them — and with that, skipped the check that starts the polygon hit-tester. A
  device that left the polygon and came back while the app was not running would never receive
  the ENTER, and no further events for that geofence until it physically left the containing
  circle and returned. The hit-tester is now re-engaged from any location the SDK receives,
  independently of region re-registration.
* [Fixed][iOS] An engaged polygon geofence held continuous full-accuracy GPS for as long as the
  device remained inside it — indefinitely on a device sitting still — because iOS never invokes
  its own `didPauseLocationUpdates` for this kind of background session. The SDK now detects
  stationarity itself and releases location updates while the device is parked, resuming
  automatically once it moves. Geofence monitoring is unaffected: the polygon stays monitored
  and its containing-region EXIT still fires.
* [Fixed][iOS] The `polygon-geofencing` entitlement could be dropped when a license validated
  through the semver grace path, silently downgrading polygons to their enclosing circle on
  App Store builds that hold the add-on.
* [Fixed][iOS] `watchPosition()` stopped delivering after 60 seconds instead of streaming until
  `stopWatchPosition()`. The underlying request carried a default timeout that terminated the
  stream; a watch now runs until you stop it.
* [Fixed][iOS] A crash in `watchPosition()` when a stream was torn down while it was emitting a
  location (eg calling `stopWatchPosition()` from inside the watch callback).
* [Fixed][iOS] `getCurrentPosition()` rejected with a `408` timeout even when the SDK held a
  perfectly usable recent fix, and worse, cleared that cached fix on the way out — so the next
  call started from nothing. On timeout the request now resolves with the freshest cached fix
  that satisfies the caller's `maximumAge`, and the cache is left intact. A fix that fails your
  stated accuracy or staleness thresholds is still never returned as if it had passed.
* [Fixed][iOS] Tracking could wedge in the *stationary* state with no stationary region armed,
  after the `motionchange` location-request failed (typically a location-services outage or a
  denied authorization). In that state the device would never detect movement again until the
  app was restarted. The failed request is now cleared so the retry can proceed, and several
  passive recovery paths that were gated behind it can heal the state.

### Android

* [Fixed][Android] Geofences, tracking and the stationary region were not re-armed after a device
  reboot with `startOnBoot: true`, leaving the SDK silently inert until the app was next opened.
* [Fixed][Android] `NullPointerException` on Android 7 devices when reading location `extras`
  (an AOSP `Bundle` race, fixed by the OS in API 26). Extras are now materialized at ingestion.
* [Fixed][Android] `ForegroundServiceDidNotStartInTime` crashes, seen most often on Motorola
  devices: a service stop racing an in-flight launch, and a stale foreground-service latch that
  caused restricted apps to be killed on their next launch. The service now promotes on every
  launch and its stop path is launch-aware.
* [Fixed][Android] Three classes of recoverable exception crashed the host app instead of
  degrading: database write failures, geofence delivery errors, and last-chance cleanup that
  could swallow the real crash report before it was filed.
* [Fixed][Android] Several geofence defects: a failed deregistration during a geofence re-add
  left the fence unmonitored; `entry_state`, `hits` and `state_updated_at` were dropped when
  geofences were loaded by proximity; and the coalescing queue could stall, leaving buffered
  re-evaluations unprocessed.
* [Fixed][Android] Missed geofence EXIT events. Every internally-flowing location is now audited
  against the stationary anchor, stationary exits are verified rather than assumed, and a
  watchdog re-registers fences when the motion API goes silent — a failure mode on devices whose
  vendors throttle activity recognition.
* [Fixed][Android] `desiredAccuracy` could oscillate between the CoreLocation and Android value
  domains: `useCLLocationAccuracy` was not preserved across `reset()`, so a CoreLocation-style
  value (`-1`, `-2`, …) could reach `LocationRequest.setPriority()` untranslated and crash on
  `play-services-location` v21+.

### Native SDK versions

* [iOS] Pin `TSLocationManager ~> 4.5.0`
* [Android] Pin `tslocationmanager 4.5.+`

## [9.3.0] &mdash; 2026-07-24

* [Fixed] `insertLocation()` now works — the supplied record is inserted as-given (import-as-is) and the returned Promise resolves with the inserted record's `uuid`. It was previously unimplemented on iOS (the call never resolved) and on Android stored a record with an empty `uuid` (so `destroyLocation()` couldn't remove it) and an unvalidated timestamp. Timestamps are now normalized (ISO-8601 or epoch), and a `uuid` is generated when you don't provide one.
* [Fixed][iOS] A location arriving with a future timestamp (device clock skew) could poison the internal last-location comparator, causing every subsequent location to be rejected until the app was restarted (stalled odometer, no location updates). Future-stamped fixes are now tolerated and the comparator self-heals. Android is unaffected.

### 🛡️ Reduced Foreground-Service Usage (Android)

Geofencing and activity recognition (motion detection) no longer require a foreground service. These modes now run without a persistent notification — ahead of Google Play's **August 2026** policy that removes geofencing as an approved foreground-service `location` use-case.

- **Run without foreground-service permissions.** You can remove `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_LOCATION` from your manifest. When absent, continuous location degrades gracefully to the OS significant-changes path (best-effort) instead of failing to start.
- **Quieter by default.** Geofence-only and motion-only apps no longer show an ongoing notification.
- **Opt back in via config** for apps that still need classic foreground-service delivery.

Continuous high-frequency tracking (`trackingMode: LOCATION`) still uses a foreground service where permitted.

* [Added] `getLocations(query)` — paged, queryable reads of the location database. Pass a `LocationQuery` (`{ limit, offset, page, order }`) to fetch a bounded slice instead of loading the entire table; the no-argument `getLocations()` is unchanged. Fixes out-of-memory / `TransactionTooLargeException` crashes when reading a database holding several thousand records. Pair with `getCount()` to drive paging.
* [iOS] Pin `TSLocationManager ~> 4.3.0`
* [Android] Pin `tslocationmanager 4.3.+`

## [9.2.0] &mdash; 2026-06-22
* [Added] New event `onLocationFilter` — fires when the tracking location-filter **rejects** a location (eg: horizontal accuracy worse than `LocationFilter.trackingAccuracyThreshold`, or a GPS spike under the `Conservative` policy: implausible implied-speed / statistical outlier). Rejected locations are **not** delivered to `onLocation`, so this is the only way to observe and adapt to them. The event provides the rejected `location`, a normalized `reason` (`"low-accuracy"` | `"implied-speed"` | `"outlier-capped"`), `accuracy`, and `trackingAccuracyThreshold`.
* [iOS] Pin `TSLocationManager ~> 4.2.0`
* [Android] Pin `tslocationmanager 4.2.+`

## [9.1.1] &mdash; 2026-04-10
* [Added] New config option `PersistenceConfig.timestampFormat` — set to `"epoch"` to receive `timestamp` and `recorded_at` as epoch milliseconds (`number`) instead of the default ISO-8601 UTC strings.
* [Fixed][Android] `getCurrentPosition` timeout (408) with approximate (COARSE-only) location permission. With only approximate location granted, the SDK now resolves immediately with the first available location instead of waiting for samples that won't arrive.

## [9.1.0] &mdash; 2026-04-06

### 🚀 Zero Third-Party Native Logging Dependencies

The native `TSLocationManager` SDK no longer depends on **any** third-party logging frameworks on either platform:

- **[iOS]** Removed `CocoaLumberjack` — replaced with a custom, zero-dependency SQLite-backed logger using `os_log` for console output.
- **[Android]** Removed `slf4j` / `logback-android` — replaced with a custom SQLite-backed logger using the native Android `Log` API.

This eliminates a long-standing source of dependency conflicts for apps that use these popular logging libraries at different versions. The SDK's logging behavior, output format, and `emailLog` / `uploadLog` functionality remain identical.

* [iOS] Pin `TSLocationManager ~> 4.1.0`
* [Android] Pin `tslocationmanager 4.1.+`

## [9.0.2] &mdash; 2026-03-26
* Fix SPM package to reference `BackgroundGeolocation` rather than `TSLocationManager`.

## [9.0.1] &mdash; 2026-03-23
- Update Capacitor dependencies to v8

## [9.0.0] &mdash; 2026-03-22 — **[BREAKING]** See [Migration Guide](help/MIGRATION-GUIDE-9.0.0.md)

### 🔑 New License Key Format — **Breaking Change**
- v9 introduces a new **JWT-based license key** format. **v8 and older license keys will not work.**
- Login to the [Customer Dashboard](https://www.transistorsoft.com/shop/customers) and retrieve your new key from the **"New"** license tab.
- **iOS now requires a license key** — previous versions only required a key on Android.
- Add-on product entitlements (eg: [`polygon-geofencing`](https://shop.transistorsoft.com/collections/frontpage/products/polygon-geofencing), `firebase`) are now **encoded into the JWT key** — separate add-on license keys are no longer required or accepted.

### 📦 Native Dependencies — No Local Files Required
- **[Android]** Native SDK is now imported directly from **Maven Central** — no local `.aar` files or custom `maven url` entries required in `android/build.gradle`.
- **[iOS]** Native SDK is imported via **CocoaPods** and **Swift Package Manager** — no manual framework linking required.

### ⚙️ New Compound Config Format
- Introduces a new grouped **Compound Config** structure, replacing the legacy flat config. Legacy flat config remains supported but is deprecated.
- See [Migration Guide](help/MIGRATION-GUIDE-9.0.0.md) for full mapping of flat → compound keys.

### 🆕 New Features
- **`LocationFilter`** — powerful new API for filtering and transforming location data before HTTP upload and persistence.  See [API Docs](https://transistorsoft.github.io/capacitor-background-geolocation/latest).
- **Completely rebuilt TypeScript API** — shared, strongly-typed interfaces via [`@transistorsoft/background-geolocation-types`](https://github.com/transistorsoft/background-geolocation-types), providing full IntelliSense support across all platform SDKs.


## 8.0.1 &mdash; 2025-01-14
* [Android] Implement spurious geofence exit detection..  Google Play Services seems to have a bug where
 geofence exit events fire even while the device is still inside the geofence, causing the SDK to constantly enter the *m
oving* state, draining the battery

## 8.0.0 &mdash; 2026-01-12
* Capacitor 8 support

## 7.2.5 &mdash; 2025-11-29
* [Android] Rebuild with Android ELF alignment

## 7.2.4 &mdash; 2025-11-08
* [Android] pin `tslocationmanager` at `3.+` in preparation for next release..

## 7.2.3 &mdash; 2025-10-03
* [iOS] Fix bug in iOS polygon geofences not recognizing `vertices`.  (thanks @kobusbeets)

## 7.2.2 &mdash; 2025-09-08
* [Android] remove huawei from android gradle dependencies

## 7.2.1 &mdash; 2025-09-08
* [iOS] Forgot to update `files` section in `package.json` -- that's why the plugin was broken in `7.1.0`.  The location of ios source-files had changed and the new files were not uploaded to npm.

## 7.2.0 &mdash; 2025-09-08
* [Android] Drop Huawei HMS support -- they failed to release their SDKs with Android 16KB page size support.
* [iOS] Fix broken podfile for SPM support.

## 7.1.0 &mdash; 2025-08-01
* [iOS] Implement Swift Package Manager

## 7.0.5 &mdash; 2025-07-07
* [Android] Implement behaviour for `locationAuthorizationRequest: "Any"` to not continue showing `backgroundPermissionRationale` after user clicks `[CANCEL]` button.
* [Android] Rebuild `tslocationmanager` with AGP >= 8.5.1 (16KB page size support)

## 7.0.4 &mdash; 2025-06-16
* [Android] Fix issue with polygon geofencing where `identifier` consists of long strings, such as `aaaa-bbbb-cccccccc-dddd-eeeee
eeeeeee`.
* [Android] Fix edge-case where polygons can fail to fire after the containing geofence is exited.  This could happen if the containing geofence was exited without trigger an onMotionChange event.
* [iOS] Fix edge-case where polygon could fail to fire EXIT event after launching from terminated state when the containing geofence is exit causes background app restart.
* [Android] Support 16KB page sizes
* [iOS] Fix `ProviderChangeEvent.enabled` not showing the result of global *Privacy -> Location Services -> Enabled* switch
* [Android] Fix `java.util.ConcurrentModificationException at com.transistorsoft.locationmanager.location.SingleLocationRequest.getBestLocation`.

## 7.0.3 &mdash; 2025-02-13
* [Android] Re-compile library with JDK 17
* [Android] Fix `ConcurrentModificationException` in `StopTimeoutEvaluator`.

## 7.0.2 &mdash; 2025-02-07
* Update `peerDependencies` in `package.json`.

## 7.0.1 &mdash; 2025-02-06
* Upgrade to Capacitor 7

## 6.1.5 &mdash; 2024-12-03
* [Android] Remove Android Setup Step for `proguard-rules.pro`.  The plugin is able to automatically apply its `proguard-rules`.

## 6.1.4 &mdash; 2024-11-12
* [Android] Remove enforcement of minimum Geofence radius `150`
* [Android] Fix issue with `TSLocationManagerActivity` (responsible for showing location permission / authorization dialogs).  Minimizing the app with an active permission dialog would cause the app's `MainActivity` to terminate on some devices.

## 6.1.3 &mdash; 2024-11-08
* [Android] Fix reported "screen flickering" issue on some devices when SDK requests permissions.
* [Android] Address Android synchronization issue with `TSLocation.toMap`.
* [iOS] Address crash in `TSConfig` due to "uncaught exception NSInvalidArgumentException"
* [Android] Change `foregroundServiceType` on `LocationRequestService` from `shortService` -> `location`.
* [iOS] Address inconsistent location-tracking performance on iOS.

## [6.1.2] &mdash; 2024-10-23
* [iOS] Fix bug with `triggerActivites` preventing motion-triggering in iOS simulator with simulated location.

## [6.1.1] &mdash; 2024-10-21
* [Android] Implement `Service.onTimeout` to handle `foregroundServiceType="shortService"` timeouts.
* [iOS] Add new `Config.activityType` `ACTIVITY_TYPE_AIRBORNE`.
* [iOS] Implement `Config.triggerActivities` for iOS.
* [Android] Guard against `NullPointerException` receiving a null location in `PolygonGeofenceService` event.
* [Android] Address possible leak of `Activity` reference when terminating the app.  Ensure internal reference to `Activity` is nullified when app is terminated.
* [Android] Add improvements to Android geofencing-only mode with `goefenceModeHighAccuracy: true` where motion-activity updates disabled.
* [Android] Add error-checking in polygon-geofencing to handle a possible `NullPointerException`.
* [iOS] Fix broken linking to Settings screen in `locationAuthorizationAlert` on iOS 18.

## [6.1.0] &mdash; 2024-09-04
* [iOS] Fix bug in iOS *Polygon Geofencing* when running in geofences-only mode (`.startGeofences`).  iOS would mistakenly turn off location updates exactly 3 samples into the containing circular geofence of a polygon.
* Implement `notifyOnDwell` for polygon-geofences.

## [6.0.3] &mdash; 2024-06-30
* Fix `uploadLog` method.  Javascript layer was mistakenly executing `emailLog` instead.

## [6.0.2] &mdash; 2024-06-12
* [Android] Remove permission `FOREGROUND_SERVICE_HEALTH`.  It turns out that this permission is no longer required whe
n the `ActivityRecognitionServivce` is defined with a `foregroundServiceType="shortservice"`, instead of `"health"`, which allows a background
-launched foreground-service to stay active for up to 3 minutes, which is sufficient for the `ActivityRecognitionServic
e`, which typically stays activated only for a few milliseconds.
* [Android] Fix "Multiple geofence events triggered for a single geofence registration when registered individually".

## [6.0.1]  &mdash; 2024-05-14
* [Android] Fix bug in .getCurrentPosition not returning or throwing an error in a condition where Network OFF and GPS ON.

## [6.0.0] &mdash; 2024-04-26
* Ugrade to Capacitor v6.

## 5.4.2 &mdash; 2024-04-22
* [iOS] Code-sign `TSLocationManager.xcframework` with new Apple Organization (*9224-2932 Quebec Inc*) certificate.

## 5.4.1 &mdash; 2024-03-28
* [iOS] Add `PrivacyInfo` -> `TSLocationManager.xcframework`.
* [iOS] codesign `TSLocationManager.xcframework`.

## 5.4.0 &mdash; 2024-03-19
* [iOS] Implement new [iOS Privacy Manifest](https://developer.apple.com/documentation/bundleresources/privacy_manifest_files?language=objc)
* Add property `AuthorizationEvent.status`, provding the HTTP status code from the `refreshUrl`.

## 5.3.2 &mdash; 2024-03-18
* [iOS] Fix bug in iOS scheduler, triggering ON incorrectly.  For example, given a `schedule: ['1 00:00-23:59'], the plugin was trigging on for `DAY 2`.

## 5.3.1 &mdash; 2024-03-15
* [iOS] Fix bug in polygon-geofencing:  monitoredIdentifiers not being cleared when `.removeGeofences()` is called, can result in null-pointer exception.
* [Android] Change `foregroundServiceType` of the SDK's `GeofencingService` definition in its `AndroidManifest` from `shortService` -> `location`.

## 5.3.0 &mdash; 2024-02-27
* [iOS] Modify behaviour of stop-detection system to NOT turn off location-services but merely adjust desiredAccuracy as high as possible.  There were problems reported using `locationAuthorizationRequest: 'WhenInUse'` with recent versions of iOS where the stop-detection system could put the app to sleep during tracking if the motion API reported the device became momentarily stationary.

## 5.2.4  &mdash; 2023-11-16
* [Android] Fix problem with polygon-geofencing license-validation not working in DEBUG builds when configured with pro
duct flavors.

## 5.2.3 &mdash; 2023-11-06
* [Android] HMS geolocation event does not provide a timestamp for the triggering location!!  Use System current time.
* [Android] Guard against Geofence SQLite query returning null in `GeofencingService`.
* [Android] Fix `ConcurrentModificationException` in `SingleLocationRequest.getBestLocation`

## 5.2.2 &mdash; 2023-10-12
* [Android] Fix `IllegalStateException` calling addGeofences when number of geofences exceeds platform maximum (100).

## 5.2.1 &mdash; 2023-10-02
* [iOS] Fix "*Duplicate symbol error DummyPods_TSLocationManager*".
* [Android] Fix timeout issue in `.watchPosition`.

## 5.2.0 &mdash; 2023-09-29

* **Polygon Geofencing**:  The Background Geolocation SDK now supports *Polygon Geofences* (Geofences of any shape).  For more information, see API docs [`Geofence.vertices`](https://transistorsoft.github.io/capacitor-background-geolocation/interfaces/geofence.html#vertices).  ℹ️ __*Polygon Geofencing*__ is [sold as a separate add-on](https://shop.transistorsoft.com/products/polygon-geofencing) (fully functional in *DEBUG* builds).

![](https://dl.dropbox.com/scl/fi/sboshfvar0h41azmb4tyv/polygon-geofencing-parc-outremont-400.png?rlkey=d2s0n3zbzu72e7s2gch9kxd4a&dl=1)
![](https://dl.dropbox.com/scl/fi/xz48myvjnpp8ko0l2tufg/polygon-geofencing-parc-lafontaine-400.png?rlkey=sf20ns959uj0a0fq0atmj55bz&dl=1)

* Remove `backup_rules.xml` from `AndroidManifest.xml` &mdash; it's causing conflicts with other plugins.
* [Android] Add proguard-rule for compilation of the android library to prevent from obfuscating the `BuildConfig` class to `a.a.class`, conflicting with other libraries.

## 5.1.4 &mdash; 2023-09-11
* [Android] Add proguard-rule for compilation of the android library to prevent from obfuscating the `BuildConfig` class to `a.a.class`, conflicting with other libraries.

## 5.1.3 &mdash; 2023-09-05
* [Android] Performance enhancements and error-checking.
* [Typescript] Add missing `LocationError` value `3`;

## 5.1.2 &mdash; 2023-08-24

* [Android] Fix memory-leak in `.startBackgroundTask`:  If a `Task` timed-out and is "FORCE KILLED", it was never removed from a `List<Task>`.
* [Android] Fix `Exception NullPointerException:at com.transistorsoft.locationmanager.util.BackgroundTaskWorker.onStopped`

## 5.1.1 &mdash; 2023-08-23
* [Android] :warning: If you have the following elements defined in your __`AndroidManifest.xml`__, __DELETE__ them:
```diff
-       <service android:name="com.transistorsoft.locationmanager.service.TrackingService" android:foregroundServiceType="location" />
-       <service android:name="com.transistorsoft.locationmanager.service.LocationRequestService" android:foregroundServiceType="location" />
```
* [Android] Modify Foreground-service management to use `stopSelfResult(startId)` instead of `stopSelf()`.  This could improve reports of Android ANR
`Context.startForeground`.
* [Android] Re-factor getCurrentPosition to prefer more recent location vs more accuracy (within limits)
* [Android] Android 14 (API 34) support:  Android 14 is more strict with scheduling `AlarmManager` "exact alarms" (which the plugin does take advantage of).  If you wish the plugin to use `AlarmManager` "exact alarms" in your app, you must now explicitly define that permission in your own `AndroidManifest`:
```xml
<manifest>
    <uses-permission android:minSdkVersion="34" android:name="android.permission.USE_EXACT_ALARM" />
</manifest>
```

* [Android] Android 14 (API 34) support:  Re-factor BackgroundTaskService to use `WorkManager` instead of a foreground-service.
* [Android] Android 14 (API 34) support: Due to new runtime permission requirements on `AlarmManager` exact alarms (`android.permission.SCHEDULE_EXACT_ALARM`), the plugin can no longer rely upon launching a foreground-service using an exact alarm.  Instead, the plugin will create a geofence around the current position (configured with `initialTriggerEntry`) to hopefully immediately launch a foreground-service to handle the fake geofence event, since Android allows foreground-service launches due to Geofencing events.
* [Android] Android 14 (API 34) support:  All foreground-services now require an `android:foregroundServiceType` in the plugin's `AndroidManifest` (handled automatically by the plugin).
* [Android] Android 14 (API 34) support: Fix error "*One of RECEIVER_EXPORTED or RECEIVER_NOT_EXPORTED should be specified*" in `DeviceSettings.startMonitoringPowerSaveChanges`.
* [Android] Add sanity-check for invalid `Geofence` arguments (eg: invalid latitude/longitude).
* [Android] Add safety-checks in ForegroundService stop-handling.  There was a report of a *reproducible* crash while aggressively calling `.getCurrentPosition` in a `Timer` (eg: every second).
* [Android] Demote `HeartbeatService` from a Foreground Service to `AlarmManager` ONESHOT.  :warning: In your `onHeartbeat` event, if you intend to perform any kind of asynchronous function, you should wrap it inside `BackgroundGeolocation.startBackgroundTask` in order to prevents the OS from suspending your app before your task is complete:

```javascript
BacckgroundGeolocation.onHeartbeat(async (event) => {
  console.log("[onHeartbeat] $event");
  // First register a background-task.
  const taskId = await BackgroundGeolocation.startBackgroundTask();
  try {
    // Now you're free to perform long-running tasks, such as getCurrentPosition()
    const location = await BackgroundGeolocation.getCurrentPosition({
      samples: 3,
      timeout: 30,
      extras: {
        "event": "heartbeat"
      }
    });
    console.log("[onHeartbeat] location:", $location);
  } catch(error) {
    console.log("[getCurrentPosition] ERROR:", error);
  }
  // Be sure to singal completion of your background-task:
  BackgroundGeolocation.stopBackgroundTask(taskId);
});
```

* [Android] Fix NPE iterating a `List` in `AbstractService`.
* [Android] If a `SingleLocationRequest` error occurs and at least one sample exits, prefer to resolve the request successfully rather than firing the error (eg: `getCurrentPosition`, `motionchange`, `providerchange` requests).

## 5.0.0 &mdash; 2023-05-12
* Capacitor 5 support.  For Capacitor 4, you must use `v4.x`

## 4.12.0 &mdash; 2023-05-04
* [Android] Gradle v8 now requires `namespace` attribute in gradle files.
* [iOS] iOS 16.4 made a major change to location-services, exposed only when `Config.showsBackgroundLocationIndicator` is `false` (the default).  As a result of this change, `Config.showsBackgroundLocationIndicator` will now default to `true`.

## 4.11.4 &mdash; 2023-04-19
* [Android] Upgrade `logback-android` dependency to `3.0.0` (`org.slf4j-api` to `2.0.7).

## 4.11.3 &mdash; 2023-04-12
* [Android] Fix String concatenation issue on Turkish devices where method-name composed for use with reflection is in
correctly capitalized (ie: `isMoving -> `setIsMoving` is incorrectly capitalized with Turkish capital as `setİsMoving`
.  Simply enforce `Locale.ENGLISH` when performing `String.toUpperCase(Locale.ENGLISH)`.

## 4.11.2 &mdash; 2023-04-05
* [iOS] Fix bug in TSScheduler.  When schedule was cleared via .setConfig, only the State.schedulerEnabled property was set to false, but the TSScheduler singleton contained an internal 'enabled' property which was not reset to false.  Solution was to simply call stop() method upon TSScheduler singleton.

## 4.11.1 &mdash; 2023-03-30
* [Android] Bump default `hmsLocationVersion = 6.9.0.300`.  There are reports of Google rejecting apps due to older huawei HMS dependenc
ies.
* [Android] Fix `ClassCastException` related to Motion API error

## 4.11.0 &mdash; 2023-03-29
* [Android] Introduce __Huawei HMS Support__.  Requires a separate license key [purchased here](https://shop.transistorsoft.com/collections/frontpage/products/huawei-background-geolocation).
* [iOS] Fix for iOS 16.4.  iOS 16.4 introduces changes to CoreLocation behaviour when using Config.showsBackgroundLocationIndi
cator: false.
* [Android] Added extra logic in a location error-handler to mitigate against a possible edge-case where a location-error fetching the onMotionChange position could possibly result in an infinite loop, causing a stackoverflow exception:
```
at com.transistorsoft.locationmanager.service.TrackingService.changePace(TrackingService.java:264)
at com.transistorsoft.locationmanager.service.TrackingService$c.onError(TrackingService.java:69)
at com.transistorsoft.locationmanager.location.SingleLocationRequest.onError(SingleLocationRequest.java:18)
at com.transistorsoft.locationmanager.location.SingleLocationRequest.start(SingleLocationRequest.java:71)
at com.transistorsoft.locationmanager.location.TSLocationManager.getCurrentPosition(TSLocationManager.java:3)
at com.transistorsoft.locationmanager.service.TrackingService.changePace(TrackingService.java:321)
at com.transistorsoft.locationmanager.service.TrackingService$c.onError(TrackingService.java:69)
at com.transistorsoft.locationmanager.location.SingleLocationRequest.onError(SingleLocationRequest.java:18)
at com.transistorsoft.locationmanager.location.SingleLocationRequest.start(SingleLocationRequest.java:71)
at com.transistorsoft.locationmanager.location.TSLocationManager.getCurrentPosition(TSLocationManager.java:3)
at com.transistorsoft.locationmanager.service.TrackingService.changePace(TrackingService.java:321)
at com.transistorsoft.locationmanager.service.TrackingService$c.onError(TrackingService.java:69)
at com.transistorsoft.locationmanager.location.SingleLocationRequest.onError(SingleLocationRequest.java:18)
at com.transistorsoft.locationmanager.location.SingleLocationRequest.start(SingleLocationRequest.java:71)
.
.
.
```

## 4.10.1 &mdash; 2023-03-17
* [Fixed][Android] Android plugin was missing implementation for onAuthorization event handler.

## 4.10.0 &mdash; 2023-02-01
* [Fixed][Android] Implement support for `play-services-location v21` (`ext.playServicesLocationVersion` in your `android/build.gradle`).  The plugin can now work with either `<= v20` or `>= v21`.

## 4.9.5 &mdash; 2023-01-19
* [Fixed] Fixed inconsistency in API docs with `location.activity` (`location.activity.type`) and `MotionChangeEvent` provided to `onActivityChange` (`motionActivityEvent.activity`).
* [Changed] __Android__ Update `logback-android` version.

## 4.9.4 &mdash; 2022-12-12
* [Fixed] __Android__: Catch `Fatal Exception: java.lang.IllegalArgumentException: NetworkCallback was already unregistered`
* [Fixed] __Android__ It has been discovered that the Android logger `logback-android` has not been automatically clearing all expired records (`Config.logMaxDays`) from the log database.  The `logback-android` database consists of three tables and only *one* was being cleared (see https://github.com/tony19/logback-android/pull/214), resulting in a constantly growing database (where `logLevel > LOG_LEVEL_OFF`).  This version of the plugin will alter the `logback-android` database tables with `ON DELETE CASCADE` to ensure all log-data is properly removed.
* [Added] Added two new *HTTP RPC* commands `stopSchedule` and `startSchedule` (See API docs *HTTP Guide* for more information).

## 4.9.3 &mdash; 2022-11-11
* Update peerDependencies `@capacitor/core: ^4.0.0`

## 4.9.2 &mdash; 2022-10-26
* `getCurrentPosition` options not being sent to native code.
* [Android] Fix logic error with `getCurrentPosition` not respecting `timeout`.
* [Android] `play-services:location` has [introduced a breaking change](https://developers.google.com/android/guides/releases#october_13_2022) in `v21`, breaking the plugin.  `googlePlayServicesLocationVersion` will be capped with a maximum of `v20`.  The next major release (`4.10.0`) will set a minimum required version of `v21`.

## 4.9.1 &mdash; 2022-10-14
* [iOS] Fix bug in iOS scheduler firing on days where it should not.
* [iOS] Rebuild `TSLocationManager.xcframework` with *XCode 13* (instead of *XCode 14*).

## 4.9.0 &mdash; 2022-09-29
* [iOS] Build `TSLocationManager.xcframework` with *XCode 14*.
* [Android] Add new Config `Notification.channelId` for custom customizing the `NotificationChannel` id.  Some use
rs have an existing foreground-service and `NotificationChannel` so wish to have the plugin's foreground-service
s share the same notification and channel.  This option should generally not be used.
* [Android] Add permission `android.permission.POST_NOTIFICATIONS` for Android 13 (targetSdkVersion 33).  Requ
ired to allow enabling notifications in Settings->Apps.
* [Android] Add `null` check when executing `PowerManager.isPowerSaveMode()`
* [Android] Add new Config option `Authorization.refreshHeaders` for full control over HTTP headers sent to `Author
ization.refreshUrl` when refreshing auth token.


## 4.8.3 &mdash; 2022-09-14
* [Android] Add new `Config.disableProviderChangeRecord (default false)` to allow disabling the automatical HTTP POST of the `onProviderChange` location record.  Some users do not want this automatically uploaded locatio
n whenever the state of location-services is changed (eg: Location-services disabled, Airplane mode, etc).
* [Android] Fix bug with `disableMotionActivityUpdates: true` and calling `.start()` followed immediately by `.changePace(true)`.  The SDK would fail to enter the moving state, entering the stationary state instead.

## 4.8.2 &mdash; 2022-09-06
* Add new iOS 15 `CLLocation` attribute `Location.ellipsoidal_altitude` *The altitude as a height above the World Geodetic System 1984 (WGS84) ellipsoid, measured in meters*.  Android `Location.altitude` has always returned *ellipsoidal altutude*, so both `Location.altitude` and `Location.ellipsoidal_altitude` will return the same value.

## 4.8.1 &mdash; 2022-08-08
* [Android] Fix `java.lang.IllegalArgumentException `TSProviderManager.handleProviderChangeEvent`.
* [Android] `startOnBoot: false` with `stopOnTerminate: false` could start-on-boot.
* [Android] `State.enabled` returned by calling `.stop()` returns `true` due to implementation running in a background-thread but `callback` executed immediately on the main-thread.  However, requesting `.getState()` immediately after calling `.stop` *would* return the correct value of `State.enabled`
* [Android] Fix `notification.sticky` not being respected.

## 4.8.0 &mdash; 2022-06-21
* [Android] Fix bug in `onProviderChange` event:  not properly detecting when location-services disabled.
* [Android] __Android 12__:  Guard `Context.startForegroundService` with `try / catch`: the plugin will now catch exception `ForegroundServiceStartNotAllowedException` and automatically retry with an `AlarmManager` *oneShot* event.
* [Android] __Android 12__: Refactor foreground-service management for Android 12:  A way has been found to restore the traditional behaviour of foreground-services, allowing them to stop when no longer required (eg: where the plugin is in the stationary state).
* [Android] Refactor application life-cycle management.  Remove deprecated permission `android.permission.GET_TASKS` traditionally used for detecting when the app has been terminated.  The new life-cycle mgmt system can detect Android headless-mode in a much more elegant manner.
* [Android] Better handling for `WhenInUse` behaviour:  The plugin will not allow `.changePace(true)` to be executed when the app is in the background (since Android forbids location-services to initiated in the background with `WhenInUse`).
* [Android] Refactor `useSignificantChangesOnly` behaviour.  Will use a default `motionTriggerDelay` with minimum 60000ms, minimum `distanceFilter: 250` and enforced `stopTimeout: 20`.
* [iOS] iOS 15 has finally implemented *Mock Location Detection*.  `location.mock` will now be present for iOS when the location is mocked, just like Android.

## 4.7.2 &mdash; 2022-05-27
* [Android] Fix bug in Android 12 support for executing `.start()` in background while terminated.  Used `JobScheduler` ONESHOT instead of `AlarmManager`.
* [Android] Plugin could be placed into an infinite loop requesting motionchange position in some cases.
* [Android] Address `ConcurrentModificationException` in `onPermissionGranted`.

## 4.7.1 &mdash; 2022-05-11
* [Android] If on device reboot location-services fails to provide a location (eg: timeout, airplane mode), the plugin would rely on motion API events to try again.  This is a problem if the motion api is disabled.  Instead, the SDK will keep trying to retrieve a location.
* [Android] Android 12 support for `ForegroundServiceStartNotAllowedException`:  immediately launch the SDK's `TrackingService` as soon as `.start()` executes.  If a location-timeout occurs while fetching the onMotionChange position after device reboot with `startOnBoot: true`, the `ForegroundServiceStartNotAllowedException` could be raised.
* [Android] Add two new attributes `android:enabled` and `android:permission` to the SDK's built-in `BootReceiver`:
```xml
<receiver android:name="com.transistorsoft.locationmanager.BootReceiver" android:enabled="true" android:exported="false" android:permission="android.permission.RECEIVE_BOOT_COMPLETED">
```

## 4.7.0 &mdash; 2022-05-09
* [Android] Android 12 support for executing `.start()` and `.getCurrentPosition()` while the plugin is disabled and in the background.  This is a bypass of new Android 12 restrictions for starting foreground-services in the background by taking advantage of AlarmManager.
```
Fatal Exception: android.app.ForegroundServiceStartNotAllowedException: startForegroundService() not allowed due to mAllowStartForeground false: service
```

* [Android] Added two new `androidx.lifecycle` dependencies to plugin's `build.gradle`, in addition to corresponding `ext` vars `ext.lifeCycleRunTimeVersion` and `ext.lifeCycleRuntimeVersion`
- `"androidx.lifecycle:lifecycle-runtime"`
- `"androidx.lifecycle:lifecycle-extensions"`

## 4.6.0 &mdash; 2022-04-29
* [Android] Add a few extra manufacturer-specific `Intent` for `DeviceSettings.showPowerManager()`.
* [Android] Remove references to deprectated `jcenter` from SDK's gradle files and Setup guide.
* [Android] Minimum `compileSdkVersion 31` is now required.
* [Android] Now that a minimum `targetSdkVersion 29` is required to release an Android app to *Play Store*, the SDK's `AndroidManifest` now automatically applies `android:foregroundServiceType="location"` to all required `Service` declarations.  You no longer need to manually provide overrides in your own `AndroidManifest`, ie:
```diff
<manifest>
    <application>
-       <service android:name="com.transistorsoft.locationmanager.service.TrackingService" android:foregroundServiceType="location" />
-       <service android:name="com.transistorsoft.locationmanager.service.LocationRequestService" android:foregroundServiceType="location" />
    </application>
</manifest>
```

## 4.5.0 &mdash; 2022-03-30
* [Android] Upgrade `android-permissions` dependency from 0.1.8 -> 2.1.6.
* [iOS] Rebuild `TSLocationManager.xcframework` with XCode 13.3

## 4.4.6 &mdash; 2022-03-21
* [Fixed] method deviceSettings.isIgnoringBatteryOptimizations had a syntax error in JS API.

## 4.4.5 &mdash; 2022-02-16
* [Android] While testing adding 20k geofences, the Logger can cause an `OutOfMemory` error.  Define a dedicated thread executor `Executors.newFixedThreadPool(2)` for posting log messages in background.
* [iOS] remote event-listeners in onAppTerminate to prevent onEnabledChange event being fired in a dying app configured for `stopOnTerminate: true`

## 4.4.4 &mdash; 2022-01-19
* [Fixed][iOS] Regression bug in iOS SAS authorization strategy
* [Fixed][Android] Android logger defaulting to LOG_LEVEL_VERBOSE when initially launched configured for LOG_LEVEL_OFF

## 4.4.3 &mdash; 2021-12-07
* [Fixed][Android] Minor fix for Android method stopSchedule -- was not sending State to callback.

## 4.4.2 &mdash; 2021-11-05
* [Fixed][iOS] Minor fix to iOS reset:false behaviour.  When .ready() was called a 2nd time, the plugin would apply the config anyway, bypassing reset:false.

## 4.4.1 &mdash; 2021-11-03
* [Changed][Android] Minnor change to Move Android plugin's registration of event-listeners into the .ready method instead of Capacitor plugin init stage.
 
## 4.4.0 &mdash; 2021-10-29
* [Added] New `Authorization.strategy "SAS"` (alternative to default `JWT`).
* [Changed] **Deprecated** `BackgroundGeolocation.removeListener`.  All event-handlers now return a `Subscription` instance containing a `.remove()` method.  You will keep track of your own `subscription` instances and call `.remove()` upon them when you wish to remove an event listener.  Eg:

```javascript
/// OLD
const onLocation = (location) => {
    console.log('[onLocation');
}
BackgroundGeolocation.onLocation(onLocation);
...
// deprecated: removeListener
BackgroundGeolocation.removeListener('location', onLocation);

/// NEW:  capture returned subscription instance.
const onLocationSubscription = BackgroundGeolocation.onLocation(onLocation);
...
// Removing an event-listener.
onLocationSubscription.remove();
```

## 4.3.0 &mdash; 2021-09-13

* [Added][Android] Implement new Android 12 "reduced accuracy" mechanism `requestTemporaryFullAccuracy`.
* [Fixed][iOS] `Authorization.refreshPayload refreshToken` was not performing a String replace on the `{refreshToken}` template, instead over-writing the entire string.  Eg:  if provided with `'refresh_token': 'Bearer {refreshToken}`, `Bearer ` would be over-written and replaced with only the refresh-token.
* [Fixed][Android] Fixed crash reported by Huawei device, where verticalAccuracy returns NaN.
* [Added] Null-check identifier !== null in getGeofence, hasGeofence, removeGeofence

## [4.2.2] &mdash; 2021-08-23
* [Fixed][iOS] add config change listeners for `heartbeatInterval` and `preventSuspend` to dynamically update interval when changed with `setConfig`.
* [Fixed] Method `stopSchedule` was not implemented.
* [Fixed] Method `getGeofence` was not implemented.

## [4.2.1] &mdash; 2021-08-03
* [Changed][Android] Revert default `okHttpVersion` back to `3.12.13`.  `4.x` requires `minSdkVersion 21` (*Android 5*).

## [4.2.0] &mdash; 2021-08-02
* [Changed][Android] Update Android default `okhttp` version to `4.9.1`.
* [Changed][Android] Update Android `eventbus` to `3.2.0`.
* [Changed][Android] Update Android `android-permissions` to import from *MavenCentral* instead of deprecated `jCenter`.
* [Changed][iOS] Re-compile iOS `TSLocationManager` using XCode 12.4 instead of `12.5.1`.
* [Fixed][Android] Fix an edge-case requesting motion permission.  If `getCurrentPosition()` is executed before `.start()`, the Android SDK fails to request motion permission.

## [0.0.13] &mdash; 2021-06-11
* [Fixed][iOS] Reports 2 reports of iOS crash `NSInvalidArgumentException (TSLocation.m line 178)` with iOS 14
.x.  Wrap JSON serialization in @try/@catch block.  iOS JSON serialization docs state the supplied NSError err
or ref should report problems but it seems this is only "sometimes" now.

## [0.0.12] &mdash; 2021-06-08
- [Fixed] Implement `watchPosition`

## [0.0.11] &mdash; 2021-06-07
- [Fixed] iOS.  Small change to TSLocationManager to ignore onResume events when .ready() not yet called.  This was causing the plugin to start itself before ready is called.  Could result in missed events.

## [0.0.10] &mdash; 2021-06-06
- Fixed iOS .podspec.  Was still referencing TSBackgroundFetch.xcframework, which was removed from this repo now that capacitor-background-fetch exitsts.

## [0.0.9] &mdash; 2021-06-03
- Add `EVENT_` constants to `BackgroundGeolocation` class, eg: `BackgroundGeolocation.EVENT_LOCATION`.
- Fix Android example.  Was not configuring background-fetch

## [0.0.8] &mdash; 2021-06-02
- Update Setup Instructions for `@transistorsoft/capacitor-background-fetch`.

## [0.0.4] &mdash; 2021-06-02
- Fix package.json to include ios/TSLocationManager.xcframework, android/libs when publishing to npm.

## [0.0.3] &mdash; 2021-05-31
- Fix Podfile name in package.json

## [0.0.2] &mdash; 2021-05-31
- Working beta version for both iOS / Android.

