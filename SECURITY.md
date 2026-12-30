# Security

Please report a vulnerability **privately**: open the repository's **Security** tab and choose **Report a
vulnerability**. Don't open a public issue for it. Include the version, the device, and the steps to show it.

Only the latest release gets fixes. For a problem in the server, report it to
[Spyglass](https://github.com/laith-droid/spyglass-for-jellyfin/security) instead.

## What the app is built to do

- It never continues past a bad certificate, and refuses plain `http://` for any address outside your home network.
- Links can open only two kinds of other app: Jellyfin for Android TV, and YouTube for trailers.
- Your sign-in stays on the TV and is left out of Android backups.
