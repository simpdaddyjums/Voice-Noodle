# Voice Noodle

Guitar Hero for your voice. Colorful notes fall toward a toy piano, and you sing each one as it lands. Your voice draws a noodle on the screen that bends as your pitch moves, so you can see how close you are.

Built with Kotlin and Compose Multiplatform for Mac and Windows, and set up so Android and iOS can be added later. It uses the Note Noodle design system: every note keeps its own color, the shapes are round, and the motion is springy.

## How you play

- **Random notes.** 24 do re mi notes. They start one step apart, then jump further apart as the round goes on.
- **Songs.** Nine public domain songs with piano: Twinkle Twinkle, Mary Had a Little Lamb, Hot Cross Buns, Ode to Joy, Frère Jacques, Row Your Boat, London Bridge, Old MacDonald and Jingle Bells. There's also a scale warm-up.
- **Free singing.** No falling notes, just your voice, the noodle and the pitch meter.

What helps you sing in tune:

- **Live feedback.** The meter says things like "20 cents low. Go a little higher."
- **Any octave counts.** It works for high and low voices.
- **Wait for me.** The song holds each note until you sing it in tune.
- **Results.** At the end you see which notes you tend to sing high or low.

Space (or Esc) pauses a round.

## Run it

You need JDK 17 or newer. On this Mac it's in `~/android-toolchain/jdk`.

```bash
export JAVA_HOME=~/android-toolchain/jdk/Contents/Home
./gradlew :composeApp:run
```

The first time, macOS asks whether the app may use the microphone. Say yes. If you said no, turn it on in System Settings → Privacy & Security → Microphone.

Run the tests:

```bash
./gradlew :composeApp:desktopTest
```

## Make installers

Installers have to be built on the system they're for.

| Where | Command | You get |
| --- | --- | --- |
| Mac | `./gradlew :composeApp:packageDmg` | `composeApp/build/compose/binaries/main/dmg/Voice Noodle-1.0.0.dmg` |
| Windows | `gradlew.bat :composeApp:packageMsi` (or `packageExe`) | `composeApp\build\compose\binaries\main\msi\` |

On Windows you need a JDK 17+ and the [WiX Toolset 3](https://wixtoolset.org/) for the `.msi`. The Mac build isn't signed yet, so the first time, right-click the app and choose Open.

## How it's put together

```
composeApp/src/
  commonMain/          everything shared by every platform
    music/             notes, keys and scales, the song book
    game/              charts, the random round, the engine, results
    audio/             pitch detection (YIN), the toy piano synth
    platform/          the few things each platform provides
    ui/theme/          Note Noodle colors and type
    ui/components/     buttons, the stage (falling notes, noodle, piano), the meter
    ui/screens/        Home, Songs, Play, Free singing, Results, Settings
  desktopMain/         microphone, speaker and settings for Mac and Windows
  commonTest/          tests for pitch detection, songs and scoring
```

The game engine, pitch detection and piano synth are plain Kotlin with no platform calls, so they run the same everywhere and are covered by tests.

### Add a song

Songs live in `music/Songs.kt` as short strings. Notes are `NAME+OCTAVE/BEATS`, rests are `R/BEATS`, and `|` bar lines are just there to make the tune easy to read:

```kotlin
Song(
    id = "hotcross", title = "Hot Cross Buns", about = "Mi re do, the shortest song there is",
    bpm = 100, key = Key.C_MAJOR,
    notes = SongText.melody("E4/1 D4/1 C4/2 | E4/1 D4/1 C4/2 | ..."),
    chords = SongText.chords("C/2 G/1 C/1 | ..."),
)
```

The song test checks that every song fills whole bars and that its chords cover the tune.

### Add a key or scale

Everything is in C major for now, but songs, the random round and the do re mi names all go through `Key` in `music/Notes.kt`. A new key is a new value, such as `Key("G major", tonic = 7, scale = Scale.MAJOR)`, and solfege follows it (movable do).

### Add Android or iOS

1. Add the target in `composeApp/build.gradle.kts` (`androidTarget()` or `iosArm64()`).
2. Implement `Microphone`, `Speaker` and `Storage` from `platform/Platform.kt` for that platform (for example AudioRecord and AudioTrack on Android, or AVAudioEngine on iOS).
3. Call `App(services)` from the platform's entry point.

Everything else is shared.

## Credits

The design system, fonts (Baloo 2 and Poppins, both SIL Open Font License) and colors come from Note Noodle. The songs are traditional or public domain melodies.
