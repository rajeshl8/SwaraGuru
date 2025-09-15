# SwaraGuru (Android) — MVP Prototype
A kid-friendly Indian classical practice companion. This MVP lets you:
- Calibrate Shruti (Sa) from mic
- Record one phrase (Mohanam Geetham phrase)
- Detect swaras from your singing and score against target swaras
Built with Android (Kotlin + Jetpack Compose) and AudioRecord for PCM mic input. Pitch detection uses a simple autocorrelation algorithm.
## How to Run (Android Studio)
1. Open Android Studio → New Project → Empty Activity (Compose) → Name `SwaraGuru` → Finish.
2. Replace project files with the ones in this zip (settings.gradle, build.gradle, app/build.gradle.kts, app/src/**).
3. Let Gradle sync.
4. Run on a device or emulator (enable mic).
### Permissions
Allow **Record Audio** when prompted.
## App Flow
- Home → Calibrate Sa → Start → hum Sa–Pa–Sa → Stop & Save.
- Home → Practice Phrase 1 → Record → sing `S R2 G3 R2 S` → Stop → see score & hints.
## Upgrade Path
Swap autocorr with TFLite CREPE-tiny; add tāla/metronome; more ragas & phrases; teacher mode.
