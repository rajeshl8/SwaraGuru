
SwaraGuru — All-In-One Download (Android Native + Web PWA)
==========================================================

This zip contains two fully working projects:

1) SwaraGuru-Android  (Kotlin + Jetpack Compose)
   - Calibrate Sa (shruti), record a phrase (Mohanam), detect swaras, simple scoring.

   How to run (Mac + Android Studio):
   ----------------------------------
   1. Install Android Studio.
   2. Open this folder: SwaraGuru-Android/
   3. Let Gradle sync.
   4. Run on an emulator or Android phone (enable mic). Grant "Record Audio".

2) swaraguru-web  (React + TypeScript PWA)
   - Same flow in browser. Works on Chrome/Safari. Installable as PWA on iOS/Android.

   How to run locally:
   -------------------
   1. Open Terminal, cd into swaraguru-web/
   2. Run:
        npm install
        npm run dev
      Then open the printed http://localhost:5173 URL and allow microphone.
   3. iOS mic requires HTTPS for non-local hosts; localhost is fine for dev.

   Build for deploy:
   -----------------
        npm run build
        (Outputs to dist/ — deploy to Netlify/Vercel or any static host with HTTPS)

Notes & Tips
------------
- Use a quiet room and sing close to the mic.
- First, calibrate Sa (hum Sa–Pa–Sa ~10s), then practice the Mohanam phrase.
- Detected swaras will be shown; score is a simple DTW-lite alignment.
- Upgrade path: swap autocorrelation with CREPE-tiny (TFLite/TFJS) for more robust pitch.

Have fun! 🎶
