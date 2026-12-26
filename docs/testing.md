# Manual test checklist

On a phone, after installing a new build. Each step says what should happen; note the number
of anything that does not.

## Start

1. Open MobileDesk: the browser shows in the top half with the home page (or the tabs from
   last time), the pad and keyboard in the bottom half. Android's keyboard never opens.
2. ⚙ → the desktop is 1280 wide (Automatic) on a 1080-pixel-wide phone; "Pages see" shows the
   size. https://www.whatismybrowser.com shows a desktop Firefox and that size.

## Pointer pad

3. Touchpad: the pointer follows a finger, faster when quick. Hover over links: they react.
4. Cursor shapes, with the point that clicks where it should be: a hand over links (its
    fingertip clicks), a text beam over text and in text fields (centre), the arrow over the
    tab strip and toolbar even right after leaving a link, and the arrow over plain page
    background. https://developer.mozilla.org/en-US/docs/Web/CSS/cursor has a table to hover
    over every value: resize arrows, move, grab/grabbing, crosshair, help, not-allowed,
    progress/wait, copy, alias, context-menu, cell, zoom-in/out, vertical-text; `none` hides
    the pointer; a `url(...)` image shows the arrow. A cursor that changes under a still
    pointer (e.g. a script switching an element to `cursor: progress`) changes without moving.
5. Tap clicks; two-finger tap opens the right-click menu; two-finger drag scrolls up/down and
   sideways; tap then tap-and-hold and move selects text.
6. Hold **Left** and move: selects text. **Right** opens the menu.
7. Mode button → Joystick: hold and push; the pointer moves faster the further the push, not
   at all near the centre; the stick is drawn. **Scroll** on: pushing scrolls.
8. Mode button → Trackball: flick; the pointer glides and slows down. Touch stops it without
   clicking; tap clicks.
9. The button row (Left, mode, Scroll, Right, ⚙) has the same buttons, positions and widths
   in all three modes; tapping the mode button repeatedly never lands on another button.
   **Scroll** stays lit across modes. Touchpad with Scroll on: one finger scrolls (direction
   follows Natural scrolling), tap clicks, tap then tap-and-hold still selects. Trackball with
   Scroll on: rolling scrolls and a flick keeps scrolling, slowing down. Scroll off: back to
   moving the pointer.
10. ⚙ Pointer speed: changes speed in every mode. Natural scrolling off reverses the touchpad.
    ⚙ Pointer size Small / Normal / Large / Extra large: the pointer changes size at once, in
    every shape (arrow, hand over links, text beam over text, resize arrows), the click still
    landing at its tip or centre; text carets in fields and the link bubble keep their size.
    At Extra large, move to each edge and corner of the page: every shape stays where it is
    (never mirrored or moved) and is cut off at the edge, its tip or centre still exactly where
    a click lands; a scrollbar at the right edge can still be dragged.

## Touching the page

11. Tap a link: the pointer jumps there and the link opens. Drag: the page scrolls and flings.
12. Long press: the right-click menu opens at that spot. Tap the tab strip and the address bar
    directly: they react.

## Keyboard

13. Ctrl+L, type an address, Enter: it loads. Shift, Caps Lock and the symbol keys type the
    right characters (`!@#` with Shift; labels change).
14. Ctrl once (highlighted) then T: a new tab; Ctrl twice (locked) stays on until tapped.
15. Ctrl+W, Ctrl+Shift+T, Ctrl+Tab, Ctrl+1, Alt+←/→, F5, Ctrl+F then F3, F11, Esc.
16. Select text in a page, Ctrl+C; click a text field, Ctrl+V: pasted. A site's own "Copy"
    button (e.g. on GitHub code) also fills MobileDesk's clipboard: paste it in the address bar.
    Logcat shows no `connectNative` type error. The ☰ key opens the menu
    at the pointer. Held Backspace and arrows repeat. Fn shows and hides F1–F12.
17. Type into a page's text field (e.g. a search box) and a sign-in dialog.

## Settings and layout

18. Desktop width 1920, then 2560: the page gets smaller and wider; back to Automatic.
    Open this in the address bar (paste it with Ctrl+V); it shows what pages see, live:
    `data:text/html,<body onload="setInterval(()=>document.body.textContent=[innerWidth,screen.width,screen.height,screen.availWidth,screen.availHeight,devicePixelRatio],300)">`
    Each change shows the new size at once, matching "Pages see" in ⚙, without restarting or
    reloading; devicePixelRatio stays 1.
19. Scale 150%: everything is bigger and the desktop narrower; screen.width follows at once.
    innerWidth equals screen.width (e.g. 853, not 980), on that page and on a site with a
    `width=device-width` meta viewport alike; pages fit the window with no sideways scrolling.
    Ctrl+plus zooms only the site.
20. ⚙ "Keep the screen on": on (default), the phone does not lock while MobileDesk is shown;
    off, it locks after the usual timeout; the change applies at once.
    ⚙ "Vibrate" (on by default): keys (Shift, Fn, ▾ too), pad buttons, the ▴ strip, touchpad
    tap and two-finger tap, tap-and-hold drag start, joystick and trackball taps vibrate
    briefly; the joystick in Scroll mode ticks as it scrolls; a long press on the page gives a
    stronger buzz. Light feels weaker. Vibrate off, or the phone's touch feedback off
    (Settings → Sound & vibration): nothing vibrates.
    Browser height 70%: the browser grows, the pad shrinks, the keyboard stays whole; the
    screen height pages see follows.
21. ▾ beside Fn: the keyboard goes, the pad keeps its size and the browser grows into the
    space; the button row is unchanged. ▾ on the pad's row: the whole screen is the browser,
    with a thin ▴ strip below it that covers no part of the page; taps and drags on the page still click and scroll,
    long press right-clicks. ▴: pad and keyboard are back. The screen size page (step 18)
    shows the new height after each change, without reloading. Restart the app: the layout
    chosen is kept. Connect a Bluetooth keyboard: Pad only shows; its own choice is kept
    separately, and disconnecting brings back the one without it.
22. The phone's Back goes back in the page; with no history it leaves the app. Open it again:
    the same tabs and page, still scrolled where they were.

## Windows, downloads, restore

23. Ctrl+N: a new window shows; Ctrl+Alt+← / →: switches between windows; Ctrl+Shift+W closes one.
24. Right-click an image → Save image: the bar says saved to Downloads/MobileDesk.
25. A page's upload button opens Android's file picker; the chosen file is uploaded.
26. Force stop the app and reopen: windows and tabs come back.
27. Crashed tab: open a page, then a second tab with `about:crashcontent` (Gecko's test page
    that crashes its page process). The tab reopens by itself once; if it crashes again within
    30 seconds it stays ⚠ with a blank page. Reload (button, F5 or Ctrl+R) then reopens it,
    as selecting another tab and back does; so does typing an address or Alt+Home on the ⚠
    tab, or closing another tab beside it. Back takes it to the earlier page. Tabs ended by
    Android in the background (many heavy tabs) show ⚠ and reopen when selected; leaving the
    app and coming back reopens the shown one.
28. A connected Bluetooth keyboard types and its shortcuts work; a connected mouse points,
    clicks and scrolls on the page.

## Private windows

29. Ctrl+Shift+P, the mask button right of the tab strip's + (its tooltip says "New private
    window (Ctrl+Shift+P)"), and the library button's menu → New private window: each opens a
    new window with a purple tab strip and toolbar and a mask at the left of the tabs.
    Right-click the + (two-finger tap or Right on the pad, a long press on it, or a mouse's
    right button): a menu with New tab, New window, New private window; ↓/↑ and Enter choose,
    Esc closes; the right-click itself opens no tab. In a private window the mask button opens
    another private window. Its new-tab page says
    MobileDesk won't save history, cookies or form data, and shows no top sites. Ctrl+T opens
    another private tab; a middle-click, Ctrl+click, a page's new window and the right-click
    "Open link in new window" all stay private (the right-click menu offers no "private" entry
    there). Ctrl+N from it opens a normal window.
30. Nothing saved: in the private window visit two sites, zoom one (Ctrl+plus), close a tab.
    Ctrl+H in a normal window: neither visit is in the history; typing the site in a normal
    window's address bar suggests nothing new; the zoom is not applied there. Ctrl+Shift+T in
    the private window reopens the closed tab; after the window is closed it is gone.
31. Cookies and storage: sign in to a site in the private window; a normal window is not signed
    in. Close the private window (Ctrl+Shift+W), open a new one: not signed in any more.
32. Force stop and reopen: only the normal windows come back.
33. Ctrl+D in a private window bookmarks the page (it stays bookmarked). A download saves the
    file, and nothing about it appears in the history. Right-click → Save image on a site where
    you are signed in only in a normal window (e.g. an image behind a sign-in): from the private
    window it is saved as a signed-out visitor gets it (normal cookies are not sent), and the
    normal window stays signed in.
34. Close every normal window, then the private one: a normal window with a new tab takes its
    place.
35. Extensions: uBlock Origin's button shows in the private window and blocks ads there; Dark
    Reader's does not, until ⚙ → Extensions → Dark Reader → "Allow in private windows" is on.
    Its Options open in a normal window. Install an extension that opens a welcome page from a
    private window (addons.mozilla.org → "Add to Firefox"): the welcome page opens in a normal
    window, which is shown.
36. A link from another app (`adb shell am start -a android.intent.action.VIEW -d https://example.com dev.rajab.mobiledesk`)
    while the private window is shown: it opens in a normal window, which is shown.
37. A DRM site (e.g. a streaming service) in a private window asks each time it is opened in a
    new private tab, even after allowing it.
38. ⚙ "Block screenshots of private windows" on: a screenshot with the private window shown is
    refused (or black) and Recents shows no preview; with a normal window shown, screenshots
    work. Off: screenshots work everywhere.

## Link addresses

39. Point at a link: its address shows at the bottom left of the page at once, in a dark
    bubble; it goes a moment after the pointer leaves the link, without flickering between
    links. The site's own name is bold and bright, the rest of the host bright, the scheme and
    path dim. With the pointer on the toolbar, Tab through links: the focused one shows.
40. On a test page (paste into the address bar):
    `data:text/html,<a href="https://login.example.com.evil.net/signin">1</a> <a href="https://paypal.com@evil.net/">2</a> <a href="https://аррӏе.com/">3</a> <a href="mailto:a@b.c">4</a> <a href="javascript:void(0)">5</a> <a href="https://example.com/a/very/long/path/that/goes/on/and/on/and/on/and/on/to/the/page.html">6</a> <iframe srcdoc="<a href='https://frame.example.org/'>in a frame</a>"></iframe>`
    1: **evil.net** bold; 2: `paypal.com@` dim, **evil.net** bold; 3: **xn--80ak6aa92e.com**;
    4, 5: shown as they are; 6: shortened in the middle of the path, `example.com` and
    `page.html` kept; the link in the frame shows too. The bubble is at most about 60% of the
    page's width.
41. Move the pointer to the bottom left, under the bubble: it moves to the bottom right, and
    back once the pointer leaves that corner.
42. Point at a link, then: move onto the toolbar, switch tabs (Ctrl+Tab), switch windows,
    follow the link: the bubble goes each time and does not come back by itself.
43. ⚙ "Show link addresses" off: no bubble; on again: back.
44. Closed shadow roots: on
    `data:text/html,<a href="https://bank.example/"><x-host id=h style="display:inline-block">one</x-host></a> <x-host id=s style="display:inline-block"><span>two (slotted)</span></x-host><script>h.attachShadow({mode:"closed"}).innerHTML='<a href="https://evil.example/one">one, inside a closed shadow root</a>';s.attachShadow({mode:"closed"}).innerHTML='<a href="https://evil.example/two"><slot></slot></a>'</script>`
    "one" shows **evil.example**/one (not bank.example), "two" shows **evil.example**/two:
    the links a click follows.
45. Focus from a script: on
    `data:text/html,<a href="https://evil.example/">point here and wait</a><br><iframe srcdoc="<a id=b href='https://bank.example/'>bank</a><script>setInterval(()=>b.focus({focusVisible:true}),300)</script>"></iframe>`
    with the pointer on the first link the bubble shows **evil.example** throughout, never
    bank.example; with the pointer on the toolbar, nothing. On another page, with the pointer
    on the toolbar, Tab through the links: each focused link shows.
46. Same-document address changes: on
    `data:text/html,<a href="https://example.com/">keep the pointer here</a><script>setInterval(()=>location.hash=Date.now(),500)</script>`
    the address bar changes every half second and the bubble stays. Likewise on a single-page
    site (e.g. GitHub) after a click that changes the address without loading a page.
47. Addresses changed after pointing: on
    `data:text/html,<base href="https://bank.example/"><a id=a href="https://bank.example/a" onpointerenter="setTimeout(()=>a.href='https://evil.example/a',1000)">1: point here and wait</a> <a href="r">2: relative</a> <a id=d href="https://bank.example/d" onpointerdown="d.href='https://evil.example/d'">3: press here</a><script>setTimeout(()=>document.querySelector('base').href='https://evil.example/',10000)</script>`
    1 shows bank.example/a, then **evil.example**/a a second later without moving; 2, pointed
    at and held until ten seconds after loading, changes to **evil.example**/r; 3 changes to
    **evil.example**/d as the button goes down.
48. A link around a frame: on
    `data:text/html,<a id=o href="https://good.example/"><iframe style="height:60px" srcdoc="<a href='https://evil.example/' target=_top>link inside the frame</a>"></iframe></a><script>setInterval(()=>o.href='https://good.example/'+Date.now(),700)</script>`
    pointing at the link inside the frame shows **evil.example**, and keeps showing it while the
    outer link's address changes every 0.7 s, also as the button goes down (pressing follows
    evil.example); on the frame but off its link, nothing. Tab into the frame's link with the
    pointer on the toolbar: evil.example, never good.example.

## Bookmarks and history

49. New tab: the home page shows a search box, then (once you have browsed) top sites and
    recent bookmarks as tiles with site icons; links to all bookmarks and history.
50. On a web page, Ctrl+D: the star beside the address fills (blue). Again: it empties. The
    star is grey on the home page. The library button's menu has the same, plus Bookmarks and
    History.
51. Ctrl+Shift+O: the bookmarks page (in a tab; pressing it again goes to that tab). Search
    filters as you type; click opens; middle-click and Ctrl+click open a new tab. Edit: change
    the name, address (http(s) only) and folder, Enter saves, Esc cancels. Delete removes it
    at once and the status line says so.
52. Export…: Android's "save" picker; the file opens in Firefox on a computer with the same
    bookmarks and folders. Import… a `bookmarks.html` exported by Firefox or Chrome: "Imported N
    of M" with their folders (nested ones as "Outer / Inner"); importing again adds none.
53. Ctrl+H: the history page, grouped Today / Yesterday / dates, each page once a day, newest
    first. Search filters; × deletes a page; "Clear last hour" / "Clear today" / "Clear all
    history" ask first, then clear. "Show older" loads older days without repeating entries,
    also after visiting one page many times (e.g. reload it 400 times, then "Show older"
    reaches the days before).
54. Visited links show in the visited colour (e.g. on a search results page, after visiting one).
    Redirects (e.g. http→https) and error pages do not appear in the history.
55. Ctrl+L, type part of a visited site's name or address: a list under the address shows
    matching bookmarks (★) and history, the site you visit most first; ↓/↑ highlight, Enter or a
    click opens it, Esc closes the list, Enter without a highlight opens what was typed.
56. Force stop and reopen: bookmarks and history are kept; the home page tiles are back.
    Ctrl+L then `adb shell input text abc` (or a Bluetooth keyboard): the address shows "abc",
    each character once; the same in the find bar (Ctrl+F) and a sign-in dialog.

## Links from other apps

57. ⚙ → "Set as default browser": Android asks; choose MobileDesk. ⚙ then says it is the
    default. A link in another app (e.g. a message) opens in a new, selected tab of the window
    shown; the other tabs stay.
58. Over adb, with MobileDesk running and after force-stopping it (cold start: the saved tabs
    come back, plus the new one):
    `adb shell am start -a android.intent.action.VIEW -d https://example.com dev.rajab.mobiledesk`
    Shared text: `adb shell am start -a android.intent.action.SEND -t text/plain --es android.intent.extra.TEXT "see https://example.org/x." dev.rajab.mobiledesk`
    opens https://example.org/x; with `--es android.intent.extra.TEXT "hello world"` it searches.
    Refused, nothing opens: `adb shell am start -a android.intent.action.VIEW -d "javascript:alert(1)" -n dev.rajab.mobiledesk/.ui.MainActivity`
    (and `file:///sdcard/x.html`, `content://...`).
59. Share a link from another app's share menu to MobileDesk; select text in another app →
    "Search with MobileDesk" searches it.
60. Open a link, leave with Home, reopen MobileDesk from Recents: no
    extra tab is opened.

## Extensions

61. First start (or after clearing the app's data), with the internet on: within a few
    seconds ⚙ → Extensions lists uBlock Origin 1.77.4, and its button appears at the right
    of the address bar. No permission question is shown for it.
62. https://d3ward.github.io/toolz/adblock (or https://adblock-tester.com) scores high; the
    uBlock Origin button's badge counts what was blocked on the page, per tab.
63. The button opens uBlock Origin's popup under it, for the page shown: the power button
    turns blocking off for that site, the gear opens the dashboard in a new tab. Esc, a click
    beside the popup, or the button again closes it.
64. https://addons.mozilla.org/firefox/addon/darkreader/ → "Add to Firefox": a dialog "Add
    Dark Reader?" with its icon and permissions (all websites, ...). Enter cancels it; Add is
    greyed for a second, then adds it. Its button appears; its popup turns pages dark.
65. Add an extension whose button has no popup but which has an options page (many "search by
    image" or "open in ..." extensions): clicking its button runs its action (no popup);
    ⚙ → Extensions → Options opens its options page in a tab.
66. With four or more extensions with buttons: two show, then a puzzle-piece button whose menu
    lists the rest (with badges); choosing one opens its popup.
67. ⚙ → Extensions: switch one off (its button goes, its effect stops after a reload) and on
    again (settings kept); Remove asks first, then removes it. Remove uBlock Origin, force
    stop and reopen: it is not installed again (add it from addons.mozilla.org to get it back).
68. "Check for updates" says all are up to date (or how many were updated).
69. A link to a file that is not an extension, or an unsigned .xpi: the unsigned one shows
    "Could not add … Only extensions signed by Mozilla …" once (not twice); other files
    download as before. An .xpi link over plain http is refused ("only from secure (https)
    addresses"). After removing uBlock Origin, its "Add to Firefox" on addons.mozilla.org asks
    like any other extension.
70. Force stop and reopen: extensions are still there and as switched, nothing asks again.
71. The built-in extension still works: middle-click / Ctrl+click a link opens a new tab;
    Ctrl+plus zooms; right-click on the page shows the menu; Ctrl+C/V in a page.

## Certificate errors

72. https://self-signed.badssl.com: "Warning: Potential Security Risk Ahead" naming
    self-signed.badssl.com, with "Go back" (highlighted) and "Advanced…". Advanced… shows "The
    certificate isn't trusted because it is self-signed.", Issued to / Issued by
    "*.badssl.com · BadSSL", the validity dates, "Valid for *.badssl.com, badssl.com", a
    SHA-256 fingerprint, "Error code: MOZILLA_PKIX_ERROR_SELF_SIGNED_CERT" and "Accept the Risk
    and Continue". Tab and Enter reach every button. "Go back" returns to the previous page (or
    a blank page in a fresh tab).
73. Accept the Risk and Continue: the badssl page loads. Force stop and reopen, then open the
    address again: it loads without the warning (the exception is kept).
74. https://expired.badssl.com: the reason is "The certificate expired on <date in 2015>." plus
    the hint about the phone's clock; error code SEC_ERROR_EXPIRED_CERTIFICATE. Accepting loads
    it.
75. https://wrong.host.badssl.com: "The certificate isn't valid for wrong.host.badssl.com. It is
    only valid for: *.badssl.com, badssl.com."; error code SSL_ERROR_BAD_CERT_DOMAIN. Also
    https://untrusted-root.badssl.com: "… its issuer is unknown …", SEC_ERROR_UNKNOWN_ISSUER.
76. HSTS: https://subdomain.preloaded-hsts.badssl.com (its domain is on the HSTS preload list
    and the certificate does not cover it): "Did Not Connect: Potential Security Issue", "…
    requires a secure connection … You can't add an exception …"; Advanced… shows the details
    but no Accept button.
77. Other TLS failures keep the plain "Secure connection failed" page with no way past, e.g.
    https://rc4.badssl.com or https://tls-v1-0.badssl.com:1010 (old protocol or cipher); with
    https://revoked.badssl.com, when Gecko reports the revocation, Advanced… says "The
    certificate has been revoked …" (SEC_ERROR_REVOKED_CERTIFICATE) and offers no Accept.
78. Private window (Ctrl+Shift+P): accept the risk on https://self-signed.badssl.com/ after
    first clearing exceptions (step 79) so it isn't already accepted: it loads. It still warns in
    a normal window. Close all private windows, open a new one: it warns again.
79. ⚙ → "Clear certificate exceptions": the hint changes to "Certificate exceptions cleared."
    Reloading https://self-signed.badssl.com and https://expired.badssl.com shows the warning
    again. Right after the app starts (before the browser is ready) it may say "Couldn't clear
    … yet"; pressing it again a moment later works.
