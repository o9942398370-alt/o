# Development and Release Status

Last reviewed: 2026-12-08

## Current Identity

- **Package ID reported in the recovered manifest:** `dev.servers.app`
- **Version reported in the manifest:** `0.0.0`, version code 0
- **Separate value reported in BuildConfig:** `0.2.2`, version code 22
- The discrepancy between these version values has not yet been investigated or resolved.
- The current app name is temporary, and a name change is planned for a future update.

## Quality of Initial Versions

The initial versions are preliminary and incomplete. Some features may be missing, unfinished, experimental, or may not work correctly on certain Android versions and devices.

The development goal is to resolve known issues progressively in future updates and complete unfinished features. This goal does not guarantee a specific release date.

## Source Code Status

**The complete application source code is not currently present in this repository.**

The recovered information comes from JADX output. Decompiled output is not the original project source. Preparing buildable source requires the following work:

1. Add all recovered `sources/` and `resources/` directories to the project.
2. Reconstruct the Android project structure and Gradle configuration, and identify dependencies.
3. Review and repair code affected by decompilation artifacts.
4. Build the application and test its main features on target devices.
5. Document a reproducible build process and verify its results.

At this stage, no successful build or reproducible build is claimed.

## F-Droid Readiness

This project is not represented as an application that has been accepted into or published in the official F-Droid catalogue. Before any official submission, the complete source, a valid open-source license, an independent and reproducible build, and the applicable requirements must be reviewed.

## Protection of Confidential Information

Keystore files, private keys, passwords, access tokens, and files containing credentials must not be added to this repository. APK-signing information must be kept outside the public repository in a secure environment.
