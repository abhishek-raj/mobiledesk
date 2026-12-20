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
20. Browser height 70%: the browser grows, the pad shrinks, the keyboard stays whole; the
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

## Links from other apps

29. ⚙ → "Set as default browser": Android asks; choose MobileDesk. ⚙ then says it is the
    default. A link in another app (e.g. a message) opens in a new, selected tab of the window
    shown; the other tabs stay.
30. Over adb, with MobileDesk running and after force-stopping it (cold start: the saved tabs
    come back, plus the new one):
    `adb shell am start -a android.intent.action.VIEW -d https://example.com dev.rajab.mobiledesk`
    Shared text: `adb shell am start -a android.intent.action.SEND -t text/plain --es android.intent.extra.TEXT "see https://example.org/x." dev.rajab.mobiledesk`
    opens https://example.org/x; with `--es android.intent.extra.TEXT "hello world"` it searches.
    Refused, nothing opens: `adb shell am start -a android.intent.action.VIEW -d "javascript:alert(1)" -n dev.rajab.mobiledesk/.ui.MainActivity`
    (and `file:///sdcard/x.html`, `content://...`).
31. Share a link from another app's share menu to MobileDesk; select text in another app →
    "Search with MobileDesk" searches it.
32. Open a link, leave with Home, reopen MobileDesk from Recents: no
    extra tab is opened.

## Extensions

33. First start (or after clearing the app's data), with the internet on: within a few
    seconds ⚙ → Extensions lists uBlock Origin 1.77.4, and its button appears at the right
    of the address bar. No permission question is shown for it.
34. https://d3ward.github.io/toolz/adblock (or https://adblock-tester.com) scores high; the
    uBlock Origin button's badge counts what was blocked on the page, per tab.
35. The button opens uBlock Origin's popup under it, for the page shown: the power button
    turns blocking off for that site, the gear opens the dashboard in a new tab. Esc, a click
    beside the popup, or the button again closes it.
36. https://addons.mozilla.org/firefox/addon/darkreader/ → "Add to Firefox": a dialog "Add
    Dark Reader?" with its icon and permissions (all websites, ...). Enter cancels it; Add is
    greyed for a second, then adds it. Its button appears; its popup turns pages dark.
37. Add an extension whose button has no popup but which has an options page (many "search by
    image" or "open in ..." extensions): clicking its button runs its action (no popup);
    ⚙ → Extensions → Options opens its options page in a tab.
38. With four or more extensions with buttons: two show, then a puzzle-piece button whose menu
    lists the rest (with badges); choosing one opens its popup.
39. ⚙ → Extensions: switch one off (its button goes, its effect stops after a reload) and on
    again (settings kept); Remove asks first, then removes it. Remove uBlock Origin, force
    stop and reopen: it is not installed again (add it from addons.mozilla.org to get it back).
40. "Check for updates" says all are up to date (or how many were updated).
41. A link to a file that is not an extension, or an unsigned .xpi: the unsigned one shows
    "Could not add … Only extensions signed by Mozilla …" once (not twice); other files
    download as before. An .xpi link over plain http is refused ("only from secure (https)
    addresses"). After removing uBlock Origin, its "Add to Firefox" on addons.mozilla.org asks
    like any other extension.
42. Force stop and reopen: extensions are still there and as switched, nothing asks again.
43. The built-in extension still works: middle-click / Ctrl+click a link opens a new tab;
    Ctrl+plus zooms; right-click on the page shows the menu; Ctrl+C/V in a page.
