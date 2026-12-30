# MobileDesk

A desktop web browser for an Android phone held upright, driven like a laptop. The top of the
screen is a desktop-style browser (Mozilla GeckoView, the engine of Firefox): tabs, an address
bar, a desktop user agent and a desktop-sized page with a mouse pointer. The bottom of the
screen never changes: a pointer pad and a full desktop keyboard. Android's own keyboard is never
needed.

Pages see a desktop: a standard desktop width (1280 CSS pixels on a 1080-pixel-wide phone), a
mouse that hovers, right-clicks and wheels, and a keyboard with Ctrl, Alt, Shift, Meta, Esc,
function keys and arrows, so desktop sites and their shortcuts work as on a computer.

## Features

- **Browser**: tabs (tab strip, Ctrl+T/W/Tab, Ctrl+Shift+T), windows (Ctrl+N, Ctrl+Alt+←/→),
  address bar (Ctrl+L), find (Ctrl+F, F3), page zoom (Ctrl+plus/minus/0), back and forward
  (Alt+←/→), reload (F5), full screen (F11), right-click menu (open in new tab, save, copy
  link/image, search), copy and paste (Ctrl+C/X/V), downloads to Downloads/MobileDesk, uploads,
  page dialogs, sign-in prompts, DRM (asks first), HTTPS-only with an error page, Firefox's
  certificate warning with "Accept the Risk and Continue", tracking
  protection, site isolation. Windows and tabs are restored when the app starts again. A tab
  whose page process crashed or was ended by Android (e.g. short of memory) shows ⚠ in the tab
  strip and reopens where it was when shown, reloaded or selected; the tab on screen reopens
  by itself, at most once every 30 seconds so a page that keeps crashing waits for Reload.
- **Extensions**: Firefox extensions from addons.mozilla.org. "Add to Firefox" (or any link
  to a signed `.xpi`) asks first, Firefox-style, listing what the extension may do (Enter
  cancels; Add takes clicks after a moment); updates that want more permissions, and
  extensions asking for optional ones, ask the same way. Their buttons sit at the right of
  the address bar, with their badge, tooltip and popup (Esc or a click beside it closes it);
  beyond three, the rest go in a puzzle-piece menu. Address-bar (page action) buttons show
  there too while the extension shows them. ⚙ → Extensions lists them with a switch,
  Options (in a tab), Remove (after asking), "Get extensions" and "Check for updates"
  (also done by itself once a day). uBlock Origin comes preinstalled as the ad blocker;
  it can be turned off or removed like any other, and stays removed.
- **Link addresses**: pointing at a link (or, with the pointer off the page, reaching it with Tab) shows its address at the
  bottom left of the page, as desktop browsers do, to spot fake links: the site's own name
  (the registrable domain, e.g. **evil.net** in `login.example.com.evil.net`, or after an `@`)
  in bold, international hosts in their `xn--` form so look-alike letters show, other
  addresses (`javascript:`, `mailto:`, `data:`, `file:`) as they are. Long addresses lose the
  middle of their path, never the site's name. It moves to the right while the pointer is
  under it; ⚙ "Show link addresses" turns it off. The registrable domain is found from a
  built-in list of shared suffixes (co.uk, github.io and the like), not the full public
  suffix list.
- **Bookmarks and history**: Ctrl+D or the star beside the address bookmarks the page (filled
  while it is bookmarked) or removes it. The library button next to it, Ctrl+Shift+O and Ctrl+H
  open the bookmarks and history pages: search, open (middle- or Ctrl+click for a new tab),
  edit a bookmark's name, address and folder (one level), delete; import and export bookmarks
  files as Firefox and Chrome write them (`bookmarks.html`), through Android's file picker.
  History is grouped by day, with delete and "clear last hour / today / all"; 90 days are
  kept, and visited links show as visited. Typing in the address bar lists matching
  bookmarks and history (most visited and recent first; ↓ ↑ Enter, or click). New tabs show
  top sites and recent bookmarks.
- **Private windows**: Ctrl+Shift+P, the mask button beside the tab strip's +, a right-click on
  the + (New tab, New window, New private window) or the library button's menu opens a private window, as
  in desktop Firefox: a purple tab strip and toolbar with a mask at the left. Its tabs (Ctrl+T)
  and the links opened from it stay private; nothing from it is saved (see Privacy).
- **Links from other apps**: MobileDesk is a browser Android can offer for web links and set
  as the default (⚙ → "Set as default browser"). A link, shared link or text, a web search or
  "Search with MobileDesk" on selected text opens in a new tab of the window shown, also on a
  cold start, after the saved tabs are back. Only http and https addresses are opened; other
  text is searched for, so other apps cannot run `javascript:` or `data:` addresses or open
  files.
- **Desktop size**: the width defaults to the standard desktop width (1280, 1920, 2560 or 3840)
  nearest the browser area's width in phone pixels; the height follows the area's shape.
  Settings pick another width and a display scale (100–200%), which enlarges everything as a
  desktop's display scaling does. Pages see a changed size at once (`screen.width`/`height`,
  `availWidth`/`availHeight`), without reloading. `devicePixelRatio` is always 1: scaling
  makes the desktop fewer pixels wide rather than its pixels denser. Pages lay out exactly as
  wide as the window (`innerWidth` = `screen.width`), as on desktop Firefox, even below the
  980 pixels mobile browsers assume: meta viewport tags are ignored.
- **Pointer pad**, in three modes, switched by the mode button on the pad or in settings:
  - *Touchpad*: the pointer follows the finger, faster when it moves fast. Tap to click, tap
    with two fingers to right-click, drag with two fingers to scroll (both ways), tap then tap
    and hold to drag (select text, move things).
  - *Joystick*: hold and push away from where the finger went down; the pointer moves as fast
    as the push is far, after a small dead zone. Tap to click, tap then hold to drag.
  - *Trackball*: roll the pointer with the finger and flick to send it gliding; it slows down by
    friction. Touch to stop it, tap to click.
  - The same button row in every mode, so buttons stay put when the mode changes: **Left**,
    the mode button, **Scroll**, **Right**, ▾ (layout) and ⚙. Hold Left and move to drag. **Scroll** is a
    toggle, kept across modes: one finger scrolls on the touchpad, the ball scrolls (a flick
    scrolls on), and pushing the joystick scrolls; taps still click. Pointer speed, natural
    scrolling and the pointer's size (Small, Normal, Large, Extra large) are settings.
- **Keyboard**: a full US desktop layout. Ctrl, Alt, Shift and Meta are sticky: tap once for
  the next key, twice quickly to lock. Caps Lock, Esc, Tab, Enter, Backspace, Insert, Delete,
  Home, End, Page Up/Down, arrows, a menu key (right-clicks at the pointer), Fn, which shows
  the F1–F12 row, and ▾, which hides the keyboard. Held keys repeat. A connected Bluetooth or USB keyboard and mouse work too.
- **Touching the page**: a tap moves the pointer there and clicks; a drag scrolls the page like
  a finger on a touchscreen (with fling); a long press right-clicks.
- **Layout**: portrait only, in three layouts that ▾ (on the pad's button row, and beside Fn
  on the keyboard) goes through: *Full* (pad and keyboard), *Pad only* (the browser takes the
  keyboard's place) and *Browser only* (the whole screen but a thin ▴ strip at the bottom, which
  brings the pad and keyboard back, and touching the page still taps, scrolls and
  right-clicks). The choice is kept; with a hardware keyboard connected there is a separate
  choice, Pad only at first. Pages see the browser's new size at once. With the keyboard, the
  browser takes half the screen by default; settings change that between 30% and 75%. The screen stays on while
  MobileDesk is shown (a setting turns that off).
- **Haptic feedback**: a short vibration for on-screen keys (modifiers, Fn and ▾ too), the pad's
  buttons, taps that click or right-click on the pad, the start of a tap-drag, and each step the
  joystick scrolls; a stronger one for a long press that right-clicks the page. ⚙ turns it off
  or makes it lighter; the phone's own touch feedback setting applies as well. The ⚙
  button on the pad opens the settings.

## How it works

The browser's windows are Android `Presentation`s on one private `VirtualDisplay` of the
desktop's size at 160 dpi, so one Android pixel is one CSS pixel; only the window shown is
visible there. The virtual display renders straight into the browser area's `SurfaceView`,
whose buffer has the desktop's size and which Android's compositor scales to fit: no frames are
copied by the app. The pointer is drawn over it by the app, in the shape the page asks for
(hand, text beam, resize arrows, grab, progress, not-allowed, crosshair, zoom and more): Gecko
sets a pointer icon on its view, and after each pointer event the window's views are asked
which icon shows there, as Android does for a real mouse, so the browser's own bars keep the
arrow. Every shape scales with the pointer size setting and is always drawn at the point that
clicks; at the browser area's edges it is cut off, as desktop pointers are at the screen's.

Input reaches the window the way Android delivers a real mouse, keyboard and touchscreen:
button presses and drags as mouse touch events, hover and the wheel as generic motion events
(fractional wheel steps for smooth scrolling), finger drags on the page as touchscreen events,
and key events with their meta state to the focused view. The browser's own shortcuts are
handled before the page sees the key. The window never takes Android's input focus, so
Android's keyboard never opens.

The browser's own pages (new tab, bookmarks, history) are HTML pages in the built-in
extension (`assets/mobiledesk/extension/pages`), so they work like any page with the pointer
and keyboard; they ask the app for bookmarks and history over the extension's native
messaging, which only they may use for that. Bookmarks and history are in a small SQLite
database (`Places`), read and written on a background thread; Gecko's history delegate
records top-level visits to http(s) pages (no redirects or errors) and answers `:visited`.

Code layout (`app/src/main/java/dev/rajab/mobiledesk`):

| Package | What |
|---|---|
| `browser/` | GeckoView runtime, windows, tabs, toolbar, dialogs, downloads, the built-in extension's host side, extensions (install dialogs, toolbar buttons, popups, bundled uBlock Origin), bookmarks and history (`Places`, address suggestions) |
| `screen/` | `VirtualScreen` (the virtual display), `WindowInput` (events into a window), `BrowserHost` (which window the phone shows, the desktop size) |
| `input/` | Pointer pad gestures (touchpad, joystick, trackball), the keyboard layout, sticky modifiers, key repeat |
| `display/` | Desktop size choice, the pointer and its shapes |
| `settings/` | Settings and their storage |
| `ui/` | The activity and its Compose screens |

## Build and install

Download `mobiledesk-VERSION.apk` from
[Releases](https://github.com/abhishek-raj/mobiledesk/releases). It runs on arm64 phones
(Android 10 or newer), because GeckoView is the arm64-only build. Releases all have the same
signature, so a newer one installs over an older one and keeps its tabs and settings.

To publish one, raise `versionCode` and `versionName` in `app/build.gradle.kts`, commit, then
push a tag with the same version: `git tag v0.1.0 && git push origin v0.1.0`.
[GitHub Actions](.github/workflows/release.yml) builds, tests, signs and publishes it.

Every push is also [built and tested](.github/workflows/build.yml), with the debug APK attached
to the run. Debug APKs have a different throwaway signature each time and cannot replace a
release. Building needs SDK platform `android-37.2`.

```bash
./gradlew testDebugUnitTest assembleDebug   # app/build/outputs/apk/debug/app-debug.apk
```

### Building on the phone (Termux)

```bash
pkg install git
git clone <this repository> mobiledesk && cd mobiledesk
bash scripts/setup-termux.sh     # SDK tools, platform, build tools, Termux's native aapt2
./gradlew --no-daemon assembleDebug
termux-open app/build/outputs/apk/debug/app-debug.apk   # opens the package installer
```

On phones with little memory, run one Gradle build at a time with `--no-daemon`.

## Tests

```bash
./gradlew testDebugUnitTest   # JVM unit tests, no device needed
```

What needs a phone is in the manual checklist, [docs/testing.md](docs/testing.md).

## Security

The browser is Mozilla's prebuilt GeckoView (`org.mozilla.geckoview:geckoview-arm64-v8a`,
release channel), used unmodified: content processes in Android's isolated sandbox, site
isolation (`fissionEnabled`), Firefox's TLS checks, HTTPS-only with an error page offering to
continue, tracking protection (Standard plus cryptominers and fingerprinters), Total Cookie
Protection and Safe Browsing. `DesktopProfile` only changes preferences that make pages treat
the screen as a desktop (pointer capabilities, touch events off, meta viewport off, classic
scrollbars, density, screen size, no mobile auto-zoom); none relaxes a security check. To change the screen size
while running, `org.mozilla.gecko.MobileDeskScreen` calls the same Gecko-internal screen
refresh that Android display changes trigger.

Every site permission request (camera, microphone, location, notifications) is refused except
DRM playback, which is asked first; the app asks Android for no permission but the internet.
Downloads go through MediaStore to Downloads/MobileDesk. Saved tabs (addresses, titles and
Gecko's session state) stay in app-private storage. The bundled extension
(`app/src/main/assets/mobiledesk/extension`) handles middle/Ctrl+click on links, the page menu,
page zoom, copy and paste and the hovered link's address, and clears certificate exceptions
for ⚙ (its only privileged part, see below), reacting only to the user's own
input (events a page makes up are ignored). The link shown is the one a click would follow:
found from the innermost element under the pointer, inside closed shadow roots too, and up
through slots and shadow hosts as the click goes, but never a link around a frame (the frame's
own document reports its links); reported again when its address or the
page's `<base>` changes, and when the button goes down. A link focused with the keyboard
counts only right after a Tab or arrow key in that frame (not a script's `focus()`), and only
shows while the pointer is off the page: it never stands in for the link under the pointer.
Reports carry their time, so only the latest counts; the app applies at most 20 a second per
tab, and forgets them when another page loads, the tab or window changes, or the pointer
leaves the page (not on `pushState` or `#anchor` changes).

Extensions install only when signed by Mozilla (Gecko's release-channel rule), only from https
addresses, and only after
the user agrees to the permissions shown, in a dialog of the browser's own that a page
cannot press for them: Enter cancels and Add ignores clicks for a second. They get no access
to private browsing (MobileDesk has none). When the browser starts, at most once a day,
Gecko asks addons.mozilla.org for updates; one that wants more permissions asks first.

uBlock Origin (`app/src/main/assets/ublock/ublock-origin.xpi`) is the release Mozilla signed
on addons.mozilla.org, byte for byte (version and SHA-256 below); Gecko checks that signature
when installing it. MobileDesk's own install of it, and its updates, go without asking; offered
by a page, it asks like any other.
To bundle a newer release: download it from
https://addons.mozilla.org/firefox/addon/ublock-origin/, replace the file, and update
`Extensions.BUNDLED_VERSION` and the line below.

Bundled: uBlock Origin 1.77.4,
SHA-256 `5ffd52b863d5a02a639423e90252f7a7f8866c5599e360970f4d1f69dfc4b74a`.

Certificate errors show Firefox's warning (`app/src/main/assets/mobiledesk/error.html`): "Go
back" first, and "Advanced…" with the reason (unknown issuer, self-signed, expired or not yet
valid, wrong host name, revoked), the NSS error code and the certificate (issued to and by,
validity, names, SHA-256 fingerprint). The details come from Gecko
(`document.getFailedCertSecurityInfo()`, which Gecko gives error pages; GeckoView's
`onLoadError` carries no certificate), never from the page's address, and are shown only as
text. "Accept the Risk and Continue" is offered only for errors Gecko lets the user override
(`ERROR_SECURITY_BAD_CERT`); it calls Gecko's `document.addCertException()`, which remembers that
certificate for that host and port, permanently in normal windows and in memory in private ones.
Sites that require a secure connection (HSTS or key pinning, `ERROR_BAD_HSTS_CERT`), other TLS
failures (protocol, cipher, revoked certificates), HTTPS-only refusals and Safe Browsing blocks
offer no way past. ⚙ "Clear certificate exceptions" forgets them all: GeckoView's
`StorageController` has no flag for them short of clearing everything, so the built-in
extension does it through a privileged experiment API (`extension/certs/api.js`, allowed only
to built-in extensions), which calls Gecko's certificate override service as Firefox's own
data clearing does, and drops open connections.

Mozilla ships a GeckoView release every four weeks, with fixes in between; keeping the version in
`gradle/libs.versions.toml` current is the main security task.
[A daily workflow](.github/workflows/geckoview.yml) opens a pull request for each new version, and
[Dependabot](.github/dependabot.yml) does so for the other libraries.

## Privacy

A private window's tabs are GeckoView private sessions: Gecko keeps their cookies, cache,
site storage and site permissions in memory, and drops them when the last private tab closes
(closing a private window closes all its tabs; closing the last window replaces it with a
normal one). MobileDesk writes nothing from them either:

- private windows are not saved, so they are not restored, and their crashed tabs reopen from
  memory only;
- no visits or page titles go into the history; links still show as visited from the normal
  history, and the address bar still suggests existing bookmarks and history;
- zoom levels and closed tabs (Ctrl+Shift+T) are kept in memory and go with the window;
- DRM is asked for each time; other site permissions are refused as in normal windows;
- certificate exceptions ("Accept the Risk and Continue") are temporary and go with the last
  private tab;
- extensions are off in private windows unless allowed there (⚙ → Extensions → "Allow in
  private windows"); uBlock Origin is allowed, once, and can be turned off like any other;
- links from other apps open in a normal window.

What the user saves on purpose is kept: bookmarks (Ctrl+D, the star) and downloaded files,
which leave no entry in any history; "Save link / image" fetches them with the private
window's cookies and cache. Extension tabs (welcome pages and the like) of extensions not
allowed in private windows open in a normal window. The new-tab page shows a short note and no top sites.
⚙ "Block screenshots of private windows" (off by default) keeps screenshots, screen recording
and the Recents preview out while a private window is shown.

## Known limitations

- Pages' own cursor images (`cursor: url(...)`) show as the arrow, and the progress cursor's
  spinner does not turn. Gecko reports `wait` and `progress` alike, as an arrow with a spinner.
- The keyboard is a US layout without dead keys, accents, word suggestions or voice input.
- Android lets the app read the clipboard only while it has focus; text copied in another app
  reaches the browser once MobileDesk is in front again.
- Extensions made for desktop Firefox may partly work: GeckoView has no sidebar, developer
  tools, bookmarks or history APIs, and its menus API is not open to apps, so extensions'
  right-click menu entries are not shown.
- No site permission settings or date pickers yet; a site allowed DRM cannot be disallowed
  again short of clearing the app's data.

## License

MobileDesk is licensed under the [Apache License 2.0](LICENSE). It is based on LinkDesk and
uses Mozilla [GeckoView](https://mozilla.github.io/geckoview/) (MPL-2.0, unmodified) and
AndroidX/Jetpack Compose (Apache-2.0).

The APK also carries [uBlock Origin](https://github.com/gorhill/uBlock) by Raymond Hill and
contributors, unmodified, as a separate program alongside MobileDesk (an aggregate): it is
licensed under the GNU General Public License v3.0 (`LICENSE.txt` inside the `.xpi`), and its
source code for the bundled version is at https://github.com/gorhill/uBlock/tree/1.77.4. The
GPL covers uBlock Origin only, not MobileDesk's own code.
