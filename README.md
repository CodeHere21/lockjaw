# Lockjaw: website blocker

A website blocker for Android. Turn blocking on, add the sites you want blocked (or whole
categories like Shopping or Social media), and turning it off again needs your password.

- **Your sites:** type `ebay.com`, `amazon`, or paste a link. Subdomains (`m.ebay.com`) are blocked too.
- **Categories:** Shopping, Social media, Video and streaming, News, Gambling, Adult. Tap one to see its sites.
- **Password:** chosen on first launch. Needed to turn blocking off, remove a site, turn a category off,
  or turn off uninstall protection. Adding things never needs it.
- **Uninstall protection** (optional): Lockjaw can't be uninstalled until you turn this off in the app.
- **Always-on VPN** (optional): Android restarts Lockjaw automatically and blocks internet without it.

Everything stays on your phone. There is no server, account, ads, or tracking.

## Why "Lockjaw"?

A lockjaw grip clamps shut and holds on. Once you switch blocking on, Lockjaw bites down on the sites
you've chosen and won't let go until you enter your password. Adding sites or turning blocking on is
instant. Letting go takes a deliberate choice, which is exactly the moment of pause that breaks an impulse.

## How it works

Lockjaw uses Android's VPN feature locally, without any VPN server. It routes only DNS lookups (the step
where your phone asks "where is ebay.com?") into the app. Lookups for blocked sites get a "no such site"
answer; all other lookups go to your normal DNS server, and all other traffic goes straight out as usual.

Because only DNS lookups pass through Lockjaw, browsing speed and battery use aren't noticeably affected.
Only one VPN app can be active at a time, so Lockjaw can't run alongside another VPN.

## If a blocked site still opens

- **Chrome:** Settings > Privacy and security > Use secure DNS: turn it off.
- **Android:** Settings > Network & internet > Private DNS: set it to Off or Automatic.
- Close and reopen the browser; it may remember the site's address for a minute.

It blocks whole sites, not parts of them. On your own phone a determined person can always get around it
(safe mode, a factory reset). The goal is to add enough friction to beat the impulse.

## Install

1. Get `app-debug.apk` from the latest run on the [Actions tab](../../actions) (the `lockjaw-apk` artifact)
   or from a release.
2. Open it on your phone and allow installing from that source when Android asks.
3. Open Lockjaw, choose a password, add sites, and turn blocking on. Android asks once to allow the VPN.

If you forget your password, the only way out is to turn off uninstall protection in Android's
device admin settings and uninstall the app, which deletes your list.

## Build it yourself

Needs JDK 17+ and the Android SDK (platform 36).

```
./gradlew testDebugUnitTest assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

Built with Kotlin and Jetpack Compose. Supports Android 8.0 and newer.
