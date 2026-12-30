# Changelog

## 2.0.1 (2026-12-30)

- Fixed: **Close** in "Close Spyglass?" did nothing on TVs with a newer built-in web view. Pressing Back once more still
  closed it
- Tested on a real Android TV for the first time, a Sony BRAVIA with Android TV 14

## 2.0 (2026-12-30)

First public release. Earlier versions were private.

- One app for Fire TV, Android TV and Google TV
- Asks for your Spyglass address on first start, checks it, and refuses plain `http://` outside your home network
- Hold Back, or press Menu, to reload, change the server or close
- Play opens the title in Jellyfin for Android TV, and trailers open in YouTube. No page is ever opened in a browser
- A clear screen when the server can't be reached, with Try again and Change server
