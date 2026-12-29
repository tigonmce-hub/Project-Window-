# Project Window

**A Windows 11-inspired desktop experience for Android.**

Project Window is a free Android launcher project focused on recreating the essential Windows 11 desktop experience with real Android integrations.

## Current implementation — 0.2.0

- Android HOME/launcher intent filter.
- Windows-inspired desktop and translucent taskbar.
- Functional Start panel populated from launchable Android apps.
- App search by visible app name or package name.
- Launch installed Android apps from Start and Search.
- File Explorer based on Android's Storage Access Framework.
- Persisted user-selected folder access.
- Browse folders and open files through Android content providers.
- Create folders in the selected directory.
- Basic Settings panel and desktop appearance toggle.
- Escape key closes the active panel.
- GitHub Actions debug APK workflow.

## Platform model

This is a launcher and desktop shell running on Android, not a Windows OS port. Android controls app process lifecycle, system settings, notification shade, external app windowing, and protected storage areas. The launcher uses public Android APIs and asks the user to select storage locations.

## Build

The GitHub Actions workflow builds a debug APK on pushes to main and manual workflow dispatches. Check the Actions tab for the result and APK artifact.

## Roadmap

1. Refine desktop interactions and persistent icon placement.
2. Add app icons, task switching, and richer context menus.
3. Expand file operations (copy, move, rename, delete, share).
4. Add file search and recent locations.
5. Add settings persistence, accessibility options, and input shortcuts.
6. Evaluate optional Shizuku integration only for capabilities unavailable through standard Android APIs.

## Assets and licensing

The current wallpaper and interface iconography are drawn in-app and are original approximations. No proprietary Windows wallpaper, application icons, fonts, or executable code are bundled. Third-party code and assets must be reviewed for license compatibility before inclusion.
