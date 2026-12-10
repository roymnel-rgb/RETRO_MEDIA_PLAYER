# Retro Media Player

An offline native Android player with a silver cassette-deck faceplate and two analogue VU meters. The meters use the same rectification, −14 dBFS sine reference, and damped needle response as Stereo Deck.

## First build

Use Open music to select local files through Android's document picker. Use Play, Previous, Next and the seek bar on the main deck. Playback keeps the display awake while the deck is visible. The current player is foreground-only. Test with MP3, FLAC, M4A and Opus on a phone before treating those formats as verified.

The Android debug APK workflow builds with JDK 17, Gradle 8.9 and Android SDK 35. Download its APK artifact from a successful Actions run.

## Release checklist

| Area | Required behavior still to implement or verify |
| --- | --- |
| Offline playback | MP3, FLAC, M4A, Opus, WMA, APE, DSF and AIFF fixtures; gapless transitions; speaker, wired, USB and Bluetooth routes; background playback and lock-screen controls; Android Auto; audio-focus behavior and pause-on-mute |
| Library and stats | Browse folders, albums and artists; folder.jpg artwork; favorites; editable playlists; Recently Played, Most Played and Not Played |
| Queues | Independently resumable queues for folders, albums, artists and playlists; play next, add to queues and advanced shuffle |
| Equalizer | 3, 5, 10, 15 and 31 bands; separate presets per output device; preamp headroom |
| Lyrics | Local LRC creation, editing, import and playback sync; A–B looping on timed lyric lines |
| Playback tools | Manual A–B repeat, bookmarks with notes, sleep timer and audio cutter |
| Selection and files | Persistent cross-list multi-select, select all/range/invert, repeated batch actions, share, copy and move; save changed tags and embedded artwork into supported audio files |
| Backup and restore | Restore local queues, playlists, stats, bookmarks and preferences; handle files whose URI or access has changed |
| Release checks | No ads or Internet permission; APK size tracked; portrait and landscape transport visible; real-phone regression tests for audio, meters and screen awake |

Track C64 SID and Amiga MOD/XM as separate decoder work after the local playback path is verified.
