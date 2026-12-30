# Spyglass for TV

[Spyglass](https://github.com/laith-droid/spyglass-for-jellyfin) on your TV: one app for Fire TV, Android TV and Google TV.
Browse, request within your storage budget, and start what's already on the server in the Jellyfin app.

You need a Spyglass server (1.18.0 or later) first. This app has no movies or shows of its own.

![Home: a large picture of the chosen title above rows of posters](docs/images/home.png)

<p>
  <img src="docs/images/title.png" width="49%" alt="A title page with Play, the gold anchor and the seasons">
  <img src="docs/images/address.png" width="49%" alt="First start: enter the address of your Spyglass">
</p>
<sub>Every title and poster shown is made up for the demo.</sub>

## Install

The app isn't in an app store. You install the APK yourself.

1. Download the APK from [Releases](https://github.com/laith-droid/spyglass-for-tv/releases).
2. On the TV, turn on developer options and **ADB debugging** (Android TV: **USB** or **network debugging**).
3. On a computer with [adb](https://developer.android.com/tools/adb):

   ```
   adb connect <your TV's address>
   adb install spyglass-tv-2.0.apk
   ```

4. Turn debugging off again when you're done.
5. Open Spyglass on the TV and enter the address you use on your phone. Your Jellyfin Admin can tell you what it is.

Then sign in with Quick Connect or your Jellyfin password. To play titles, install **Jellyfin for Android TV** too.

**Update** with `adb install -r` and the new APK. You stay signed in.

## Where it runs

| Device | State |
| --- | --- |
| Fire TV with Fire OS 7 or 8 | Tested on a Fire TV Cube and a Fire TV Stick 4K |
| Android TV and Google TV, Android 8 or later | Tested on an Android 14 emulator, not on a real device yet |
| Fire TV with Vega OS | Doesn't work: Vega OS doesn't run Android apps |

## Good to know

- **Hold Back** (or press **Menu**) to reload, change the server or close the app.
- **Address:** `https://` everywhere. Plain `http://` works only for a server in your home network.
- **Play** opens the title's page in the Jellyfin app. Trailers open in the YouTube app.
- **Private server?** If you reach Spyglass through a VPN such as Tailscale, the TV needs it too.
- **Privacy:** the app talks only to the server you enter. It has no ads, tracking or accounts of its own.

## Something's wrong

| You see | Try |
| --- | --- |
| "Spyglass can't be reached" | Check that the TV is online, and connected to your VPN if you use one. Then choose **Try again**. |
| "There is no Spyglass at that address" | Something else answered. Check the address and the port. |
| "Use the https:// address" | Plain `http://` is refused outside your home network. |
| Play says Jellyfin isn't installed | Install Jellyfin for Android TV from the TV's app store. |

## Build it yourself

The app is a window onto Spyglass's own TV mode, so most new features arrive with a server update. The app adds the address
screen, the Back button, the menu, and the hand-off to Jellyfin.

With JDK 17, Gradle 8.9 and Android SDK 34:

```
gradle :app:testDebugUnitTest :app:lintRelease :app:assembleRelease
```

Without a `keystore.properties` (see `keystore.properties.example`), the build is signed with your computer's debug key. It
can't update an app that was signed with another key.

**Test it on an emulator** (Linux with Docker and `/dev/kvm`): `ci/emulator/run.sh <work folder> <spyglass source>` builds
everything in containers, then goes from the address screen to a title and back with only the remote's keys.

## License

[AGPL-3.0](LICENSE), like Spyglass itself. Not affiliated with Jellyfin, Amazon or Google.
