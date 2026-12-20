# Riftwing

An on-rails canyon flyer for Android phones. Nothing to hunt, everything to dodge: steer a small ship past pillars, beams, gates, spinners and narrow slots while the canyon speeds up.

## How to play

- **Left stick** steers up, down and sideways.
- **Right stick**: up to boost, down to brake, sideways to roll onto a wingtip.
- **Tilt**: tap TILT during a run to steer by tilting the phone. The left side of the screen then becomes a ROLL button: tap for a short roll, or hold to stay on edge. Recenter and invert-Y are in the pause menu.
- Magenta slots are too narrow to pass flat, so roll through them.
- Close calls and gold rings build a combo. Mines are the only thing to shoot, and the blaster fires itself when one is lined up.
- Three shields, and one comes back at each new sector.

## Getting the APK

Every push to `main` runs the **Build APK** workflow, which builds the app and attaches `Riftwing.apk` to a new release.

1. On your phone, open this repository's **Releases** page and download `Riftwing.apk` from the newest release.
2. Open the file. Android will ask you to allow installs from your browser or file manager the first time.

The app works offline, asks for no permissions and no internet access. Your best score and settings stay on the phone.

## Signing and updates

Android only installs an update over an existing app when both are signed with the same key.

The app's signing key is `signing/riftwing.p12`. The file is locked with a password that is not in the repository: it is the Actions secret `RIFTWING_KEYSTORE_PASSWORD` (Settings, Secrets and variables, Actions). With that secret in place, every build is signed with the same key and installs over the last one, keeping the best score.

Without the secret, for example in a fork, the build still works but comes out as a separate app called **Riftwing preview** (`Riftwing-preview.apk`), signed with a temporary key. It sits beside the real app and cannot update it.

## Layout

| Path | What it is |
| --- | --- |
| `app/src/main/assets/index.html` | the whole game: drawing, input, sound |
| `app/src/main/assets/three.min.js`, `fonts.css`, `fonts/` | the 3D library and typeface, bundled so nothing loads from the network |
| `app/src/main/java/` | a small Android activity that shows the game full screen, feeds it the tilt sensor and holds the screen still during a run |
| `tools/check-assets.js` | checks the game files are complete and offline, run with `node tools/check-assets.js` |
| `.github/workflows/build.yml` | the build |

To try a change without building, open `app/src/main/assets/index.html` in a browser. Tilt there depends on the browser; in the app it comes from the phone's accelerometer.

## Credits

- [three.js](https://threejs.org) r128, MIT License.
- Chakra Petch typeface, SIL Open Font License 1.1 (`app/src/main/assets/fonts/OFL.txt`).
