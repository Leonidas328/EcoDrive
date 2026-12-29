# EcoDrive — Demo & QA Playbook

Use this guide to demo all 3 surfaces (**Phone**, **Android Auto**, **Wear OS**) in under 3 minutes without needing to drive.

---

## 1. Phone App Demo (Fastest — 60 seconds)
1. Download the latest `EcoDrive-v*-phone-debug.apk` from [GitHub Releases](https://github.com/Leonidas328/EcoDrive/releases) (or build with `./gradlew :app:assembleDebug`).
2. Install on your phone or AVD (`adb install -r app-debug.apk`).
3. Launch **EcoDrive** — **`DEMO`** pill is active by default.
4. Tap **Start Drive**:
   - Watch `PrecisionEcoDial` ramp smoothly from `24 km/h` → `~85 km/h`.
   - Observe the live **Smoothness Curve** sparkline populate with cubic Bézier samples.
   - At ~22 seconds (`phase == 44`), the simulator triggers a **Harsh Brake** event (`-3.6 m/s²`) → dial flashes coral, combo dips, and a coral event dot appears on the sparkline.
5. Tap **End Drive** → verify your new score, XP, and `PB` tag appear under **Driver → Recent Drives** and your rank updates on **Board**.

---

## 2. Android Auto Desktop Head Unit (DHU)
1. On your phone, install full **Android Auto** → **Settings → tap Version 10×** → unlock **Developer mode**.
2. Open **⋮ → Developer settings → check Unknown sources**.
3. Open **⋮ → Start head unit server**.
4. Connect via USB / emulator and run:
   ```powershell
   & "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" forward tcp:5277 tcp:5277
   & "$env:LOCALAPPDATA\Android\Sdk\extras\google\auto\desktop-head-unit.exe"
   ```
5. Open **EcoDrive** on the virtual car screen:
   - Verify the matte OLED cluster renders inside `stableArea`.
   - Tap **START**, **BOARD** (verify single filter button cycles `ALL → CREW → GHOSTS`), and **FINISH** (verify `RunSummaryScreen` shows XP & breakdown).

---

## 3. Wear OS Watch Demo
1. Install `EcoDrive-v*-wear-debug.apk` on a paired Wear OS 3+ watch or paired Wear OS emulator.
2. Open **EcoDrive** on the watch and swipe across all 3 pages:
   - **Page 1**: Round Eco-Boost dial mirroring score, speed, rank, and combo.
   - **Page 2**: Rival gap delta + **Start Drive / End Drive** remote + **Demo / GPS** toggle.
   - **Page 3**: Mini **Top 3** podium.
3. Tap **Start Drive** on the watch and confirm the phone starts within ~250–300 ms.
4. Add the **EcoDrive Rank** Tile from the watch tile carousel and confirm tapping it launches the app.

---

## 4. Pre-Release QA Checklist
- [ ] `./gradlew :app:testDebugUnitTest :wear:testDebugUnitTest` passes
- [ ] `./gradlew :app:lintDebug :wear:lintDebug` reports 0 errors
- [ ] `./gradlew :app:assembleDebug :wear:assembleDebug` succeeds
- [ ] Demo Drive starts, logs harsh brake marker, finishes, and persists across app restart
- [ ] Target rival selection on **Board** updates `GhostChaseStrip` on **Drive**
