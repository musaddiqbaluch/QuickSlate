
# QuickSlate

<p align="center">
  <img src="https://raw.githubusercontent.com/musaddiqbaluch/QuickSlate/main/app/src/main/assets/ic_launcher.png" width="112" alt="QuickSlate app icon"/>
</p>

<p align="center">
  <strong>A lightweight Android utility toolkit powered by Quick Settings tiles.</strong>
</p>

<p align="center">
  <a href="https://github.com/musaddiqbaluch/QuickSlate/blob/main/LICENSE">
    <img src="https://img.shields.io/github/license/musaddiqbaluch/QuickSlate?style=flat-square" alt="MIT License"/>
  </a>
  <a href="https://github.com/musaddiqbaluch/QuickSlate/releases">
    <img src="https://img.shields.io/github/v/release/musaddiqbaluch/QuickSlate?style=flat-square" alt="Latest Release"/>
  </a>
  <a href="https://github.com/musaddiqbaluch/QuickSlate">
    <img src="https://img.shields.io/github/stars/musaddiqbaluch/QuickSlate?style=flat-square" alt="GitHub Stars"/>
  </a>
</p>

QuickSlate provides convenient access to essential Android settings through custom Quick Settings tiles. Instead of navigating through multiple menus, you can access supported system settings directly from your notification shade.

Designed with simplicity and efficiency in mind, QuickSlate keeps its functionality focused on shortcuts without requiring a persistent background service.

## Screenshots

<p align="center">
  <img src="https://raw.githubusercontent.com/musaddiqbaluch/QuickSlate/main/app/src/main/assets/Screenshot1.jpg" width="230" alt="QuickSlate screenshot 1"/>
  <img src="https://raw.githubusercontent.com/musaddiqbaluch/QuickSlate/main/app/src/main/assets/Screenshot2.jpg" width="230" alt="QuickSlate screenshot 2"/>
</p>

<p align="center">
  <img src="https://raw.githubusercontent.com/musaddiqbaluch/QuickSlate/main/app/src/main/assets/Screenshot3.jpg" width="230" alt="QuickSlate screenshot 3"/>
  <img src="https://raw.githubusercontent.com/musaddiqbaluch/QuickSlate/main/app/src/main/assets/Screenshot4.jpg" width="230" alt="QuickSlate screenshot 4"/>
</p>

## Features

- **Quick Settings integration:** Access supported system settings directly from the notification shade.
- **Convenient shortcuts:** Open device settings without navigating through multiple menus.
- **Shizuku support:** Provides access to additional system-level functionality through Shizuku.
- **Shizu Isolation:** Integrates the Shizu Isolation feature directly into QuickSlate, eliminating the need for a separate application.
- **Always Wake tile:** Keep your device awake using a dedicated Quick Settings tile powered by Shizuku.
- **Lightweight:** Focused functionality without unnecessary background processes.
- **Haptic feedback:** Optional touch feedback with configurable intensity.
- **Privacy-focused:** No analytics, tracking, or data collection.
- **Offline operation:** Core functionality works locally without an internet connection.

The availability of individual settings shortcuts may vary depending on the Android version, device manufacturer, and granted permissions. Features requiring Shizuku need a properly configured and authorized Shizuku service.

## Installation

1. Open the [Releases](https://github.com/musaddiqbaluch/QuickSlate/releases) page.
2. Download the latest APK.
3. Install the downloaded APK. If prompted, allow your browser or file manager to install unknown apps.
4. Open QuickSlate if needed.
5. Swipe down twice to expand the notification shade.
6. Open the Quick Settings editor using the pencil or Edit button.
7. Find the QuickSlate tiles and drag the shortcuts into your active Quick Settings panel.

Once added, the tiles can be used directly from the notification shade.

**Note:** Shizuku-dependent features require Shizuku to be installed, running, and authorized. Other QuickSlate features can be used without Shizuku where supported.

## Compatibility

- **Minimum Android version:** Android 8.0 (API 26).
- **Recommended:** Android 10 and later.
- Requires Android support for custom Quick Settings tile services.
- **Shizuku:** Required for features that rely on Shizuku-powered functionality.
- Some shortcuts may behave differently or be unavailable on certain devices due to manufacturer-specific settings implementations.

## Privacy

QuickSlate is designed to operate locally and avoid unnecessary access to user data.

- **No internet access:** The application does not require the Internet permission.
- **No tracking:** No analytics or tracking services are included.
- **No data collection:** QuickSlate does not collect or transmit personal information.
- **Offline functionality:** Its core features operate locally on the device.

## Permissions

QuickSlate requests only the permissions required by its implemented functionality. It does not request broad storage access or unnecessary access to personal data.

Shizuku authorization is required for features that use its system-level capabilities. Users remain in control of granting or revoking this authorization through Shizuku.

## Open Source License

QuickSlate is open-source software distributed under the **MIT License**.

You are free to use, study, modify, and distribute the software in accordance with the license terms.

See the [LICENSE](LICENSE) file for the complete license text.

## Source Code

The source code is available on GitHub:

[https://github.com/musaddiqbaluch/QuickSlate](https://github.com/musaddiqbaluch/QuickSlate)

## Contributions

Bug reports, suggestions, and improvements are welcome. If you encounter an issue, please open a GitHub issue with relevant details, including your Android version and device information when applicable.

---

<p align="center">
  Made with care by <a href="https://github.com/musaddiqbaluch">Musaddiq Baluch</a>
</p>
