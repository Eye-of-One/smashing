# Smashing!

A RuneLite plugin that plays a random "Smashing!" voice clip when you use a pickaxe special attack and shows how many times you have used that special.

## Features

- Plays one of 30 included short WAV clips in a shuffled rotation. Every clip plays once per cycle, with no immediate repeat across cycles.
- Shows a compact five-second "Smashing!" popup with your running total centered below it.
- Saves totals per RuneScape profile when available; otherwise uses a session-only fallback.
- Filters to your own player and requires the special-energy drop and matching overhead text.
- No external services, downloads or additional dependencies.

Enable the plugin in RuneLite's plugin list once installed. The counter starts at zero and does not include historical specials.

## Optional audio override

The included audio works without configuration. To use your own audio that you are entitled to use, place PCM WAV files under RuneLite's `plugin-data/smashing/` folder, named `smashing.wav` and optionally `smashing-2.wav` through `smashing-30.wav`. Each must be under 2 MiB. If any eligible local files exist, the local set replaces the bundled rotation; removing the local files restores the bundled set.

## Development

Java 17 or later is recommended for development; Java source targets release 11. The supplied Gradle build targets the RuneLite 1.13.10 API used for local testing. Use the Gradle wrapper from RuneLite's official example-plugin template to run `gradlew check` and `gradlew build`. Plugin Hub's standard build supplies its own Gradle configuration.

The test mains cover the detector, counter persistence, overlay, randomized playback, local overrides, the event handlers, and the format of the packaged recordings. The original local-file version was tested in-game; the classpath playback path in this candidate was tested against mocked audio dispatch and resource decoding, not a fresh in-game client.

## Audio attribution

See [AUDIO-NOTICE.md](AUDIO-NOTICE.md). The voice recordings are third-party media and are not part of the source-code license.

## Code licensing

Original plugin source code is licensed under BSD 2-Clause. See [LICENSE](LICENSE).

