# Asset licenses

| Asset | Source | License |
|---|---|---|
| 3D trainer (mannequin geometry, poses, 36 motions) | Original, procedurally generated in code (`engine/trainer`) | Project-owned |
| App icon (kettlebell with "X") | Original vector drawable | Project-owned |
| Exercise texts (RU/EN/IT) | Original text written for this project; methodology sources are cited as general references only, no text copied | Project-owned |
| Icons in UI | Material Symbols via `androidx.compose.material:material-icons-extended` | Apache 2.0 |
| Fonts | System default (Roboto on Android) | Apache 2.0 (system) |
| Voice | Android on-device TextToSpeech engine of the user's device | Device/OS provided, not bundled |
| Sounds | Android `ToneGenerator` system tones | OS provided, not bundled |

No third-party images, videos, music or 3D models are bundled. Libraries: AndroidX, Jetpack Compose, Kotlin, kotlinx.coroutines, kotlinx.serialization (Apache 2.0); test-only Robolectric (MIT), Roborazzi (Apache 2.0), JUnit (EPL 1.0).
