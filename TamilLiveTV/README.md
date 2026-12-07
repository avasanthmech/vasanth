# Tamil Live TV — native Android (Kotlin · Jetpack Compose · Material 3 · Room)

Native rewrite of `Tamil_Live_TV_v13.apk` (which was a WebView wrapper around HTML/JS).
No HTML/JS/CSS ships inside the app any more — the only web content it uses are the **TV playlist links**
(`data/repo/ChannelRepository.kt → TvLinks`).

## Open & build
1. Android Studio Ladybug (2024.2) or newer → *Open* this folder → let Gradle sync (JDK 17).
2. *Build ▸ Build APK(s)* (debug) or *Generate Signed Bundle / APK* (release). Min SDK 26.
   `applicationId` is `com.tamillive.tv`, same as the old APK. Uninstall the old WebView APK first (different signing key).

## Structure
```
app/src/main/java/com/tamillive/tv
├─ TamilTvApp.kt            Application + manual DI container (AppContainer)
├─ MainActivity.kt          edge-to-edge, Picture-in-Picture, lifecycle
├─ data
│  ├─ local                 Room: ChannelEntity, PlaylistEntity, DAOs, AppDatabase
│  ├─ remote/M3uParser.kt   M3U parser (incl. Referer / User-Agent headers)
│  └─ repo                  ChannelRepository, SettingsRepository (DataStore), LinkChecker
├─ player/PlayerController  Media3 ExoPlayer: HLS/DASH, retry, alternate-stream fallback, quality cap, buffer modes
└─ ui
   ├─ theme                 Material 3 light/dark, brand gradient
   ├─ nav/AppRoot.kt        NavHost, bottom bar, mini player, splash, goodbye
   ├─ components            ChannelCard, dialogs (animated About), sheets, MiniPlayer
   └─ screens               Home, Favorites, Search, Settings, Player, Splash
```

## Features
- Premium dark/light Material 3 UI, animated splash, mini player, animated About Us (VK Android Developers), goodbye screen on exit
- Languages row, category chips, channel cards with favorite star, long-press menu (play, favorite, VLC, copy, share, delete)
- Favorites + Recently watched, global search, resume last channel
- Room database: channels, favorites, history, deleted/failed flags, custom channels, extra playlists
- **Stream options**: quality (Auto / actual levels of the stream), video size (Fit / Fill / Stretch), buffering (Fast / Balanced / Stable),
  other sources of the same channel, auto-switch on failure, audio-only, sleep timer, Picture-in-Picture, fullscreen
- Channels that need Referer / User-Agent now play natively
- Settings: theme, default language, default stream options, add playlist link, add channel, load all languages, link checker, restore deleted, clear data

Add your own TV links in the app: *Settings ▸ TV links ▸ Add playlist / Add channel*.
