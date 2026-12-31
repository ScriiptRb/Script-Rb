# IMBA Launcher

Android Minecraft Java launcher project.

## Base
This project currently uses the upstream PojavLauncher source at `PojavLauncherTeam/PojavLauncher`, branch `v3_openjdk`.
The first CI workflow verifies that the upstream Android project can be built and publishes a debug APK artifact.

## Planned IMBA layer
- Material 3-inspired interface with the layout shown in the supplied references
- Winter/New Year theme, snow and seasonal decorative accessories
- Launcher home, instance/content management, settings and account screens
- Local offline profiles for single-player and servers that explicitly allow offline-mode
- Keep the original Pojav runtime, rendering and compatibility functionality

Offline profiles do not bypass Microsoft authentication or grant access to online-mode servers.

## Build
Open **Actions → IMBA Launcher Android APK → Run workflow**. The resulting debug APK is available under the run's **Artifacts** section.

## Licensing
PojavLauncher is licensed under LGPL-3.0. Preserve upstream license notices and comply with the license when distributing modified builds.
