# NEXUS Home 0.3 · standalone Android launcher

For a stock Galaxy A53 on Android 11 or later. No root, unlocked bootloader or custom firmware required.

1. Open the [latest successful Actions run](https://github.com/cooldev145/NEXUS-os/actions/workflows/check.yml) that includes the packaging step. Sign in, download the NexusHome-0.3 artifact and unzip it. Open the APK on the A53. Each test build uses a new signing key, so replacing an older test build may require switching back to your previous launcher and uninstalling Nexus Home first. This clears pins and preferences.
2. Open Nexus Home like an ordinary app. Hold a tile to pin it. Use All / Pinned to filter. Settings lets you choose the default launcher or switch back.
3. Copy a trusted standalone APK into Downloads. Tap **+ Install APK**, grant Nexus Home permission if prompted, return and pick the file. Android handles installation and asks for confirmation. After closing the installer, the grid refreshes. Only apps with a launcher activity appear. Revoke the install permission under Settings when finished.
4. Use Optics for the split-screen test and alignment grid. The launcher, system prompts and ordinary Android apps use standard flat views. Remove the headset to manage apps. Split APK bundles, XAPK, APKS and Quest-specific runtimes are unsupported.

The app uses the system document picker. It has no network or broad file access permission. The workflow tests source and verifies APK signing, not on-device behavior.

---

# NEXUS OS 0.2 · Galaxy A53 5G
Source customization for a dedicated LineageOS 24.0 a53x checkout. This archive cannot be installed in recovery. It contains no firmware, proprietary drivers, compiled Android applications or release signing keys.

## Source checks
Run python3 -B test.py from the repository root. The manual Android source check in .github/workflows/check.yml also runs bash syntax checks and javac against an Android SDK. If the workflow is missing, copy examples/check.yml to that path using a workflow-enabled account. Compilation alone cannot verify hardware operation.

## Build on Linux
Use the host preparation and vendor extraction instructions at https://lineageos.github.io/lineage_wiki/devices/a53x/build/
Use a case-sensitive filesystem, about 400 GB free and preferably 64 GB RAM. Install the listed dependencies, repo and Git LFS. Keep this kit outside the checkout.

    mkdir -p ~/android/nexus-a53x
    bash build.sh ~/android/nexus-a53x sync

The first breakfast may stop for proprietary files. Follow the linked guide to populate vendor with the matching a53x files from a compatible LineageOS build. A stock Samsung phone alone is insufficient. After extraction run from this kit again without sync.

    bash build.sh ~/android/nexus-a53x

The script appends one inheritance directive to device/samsung/a53x/lineage_a53x.mk and copies the rom directory into vendor/nexusvr. Use a disposable checkout. Check the branch and product paths against upstream before building. Do not share a development build as a signed release. No flashing commands are included.

## Check the hardware first
Keep the A53 on stock firmware for initial testing. With only the authorized A53 connected over USB and platform tools on PATH, run ./check-phone.ps1 in PowerShell. This only reads four properties. Compare the results against https://lineageos.github.io/lineage_wiki/devices/a53x/install/ before considering any changes. The reference is Samsung Android 15 and bootloader A536BXXSHFYI1 for SM-A536B. A mismatch requires review. Do not blindly downgrade. Unlocking wipes user data.

## Bench acceptance
After a successful build check for NexusHome.apk in product/app and ro.product.nexus.version=0.2 in the product properties. Keep the existing launcher as fallback. Open Nexus Home from the app drawer before choosing it as Home. Verify Settings and launcher switching. Test with the display on a desk. Slide to set lens center spacing, select a focal length, then start the stereo test. Tap to recenter. Hold to exit. Expect the ring to move opposite head rotation. Check for drift, correct axes and stable temperature. The 149.56 mm width assumes the full landscape A53 display. Neither preset is calibrated for Quest lenses. No distortion correction, positional tracking or system-wide stereo compositor. Other apps remain flat.

## Local checks
Run python3 test.py from this directory. This checks the integration logic on a synthetic product fixture and the manifest, not Android compilation or boot.

## Remote workflow
On a trusted, private x64 Linux host prepare a clean ~/android/nexus-a53x checkout through the vendor extraction stage described above. The disabled example in examples/private-build.yml requires a private repository with these files at its root and a trusted self-hosted runner on that host with the additional label nexus-a53x. No public PR triggers. Do not enable untrusted contributors or store credentials here. The workflow does not provision a host, install dependencies, upload artifacts or flash any device. Use a clean tree for this revision. Existing edits in vendor/nexusvr trigger a conflict.

## New in 0.2
Lens alignment draws a 5 mm grid and 40 mm ring at each optical center. Check spacing against a ruler on a full-width A53 display before fitting optics. Hardware shows bootloader, display, battery and sensors. Temperature is a snapshot, not continuous monitoring. Product profile is installed at /product/etc/nexus-optics.json.
Verification checks the staged home APK and profile plus OTA device metadata, payload presence and archive integrity. It records SHA-256 and the upstream manifest. This does not verify signatures, inspect payload contents, validate optical performance or establish boot safety. Use a clean output directory to avoid stale installers.
