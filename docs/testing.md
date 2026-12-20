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
4. Tap clicks; two-finger tap opens the right-click menu; two-finger drag scrolls up/down and
   sideways; tap then tap-and-hold and move selects text.
5. Hold **Left** and move: selects text. **Right** opens the menu.
6. Mode button → Joystick: hold and push; the pointer moves faster the further the push, not
   at all near the centre; the stick is drawn. **Scroll** on: pushing scrolls.
7. Mode button → Trackball: flick; the pointer glides and slows down. Touch stops it without
   clicking; tap clicks.
8. The button row (Left, mode, Scroll, Right, ⚙) has the same buttons, positions and widths
   in all three modes; tapping the mode button repeatedly never lands on another button.
   **Scroll** stays lit across modes. Touchpad with Scroll on: one finger scrolls (direction
   follows Natural scrolling), tap clicks, tap then tap-and-hold still selects. Trackball with
   Scroll on: rolling scrolls and a flick keeps scrolling, slowing down. Scroll off: back to
   moving the pointer.
9. ⚙ Pointer speed: changes speed in every mode. Natural scrolling off reverses the touchpad.

## Touching the page

10. Tap a link: the pointer jumps there and the link opens. Drag: the page scrolls and flings.
11. Long press: the right-click menu opens at that spot. Tap the tab strip and the address bar
    directly: they react.

## Keyboard

12. Ctrl+L, type an address, Enter: it loads. Shift, Caps Lock and the symbol keys type the
    right characters (`!@#` with Shift; labels change).
13. Ctrl once (highlighted) then T: a new tab; Ctrl twice (locked) stays on until tapped.
14. Ctrl+W, Ctrl+Shift+T, Ctrl+Tab, Ctrl+1, Alt+←/→, F5, Ctrl+F then F3, F11, Esc.
15. Select text in a page, Ctrl+C; click a text field, Ctrl+V: pasted. The ☰ key opens the menu
    at the pointer. Held Backspace and arrows repeat. Fn shows and hides F1–F12.
16. Type into a page's text field (e.g. a search box) and a sign-in dialog.

## Settings and layout

17. Desktop width 1920, then 2560: the page gets smaller and wider; back to Automatic.
    Open this in the address bar (paste it with Ctrl+V); it shows what pages see, live:
    `data:text/html,<body onload="setInterval(()=>document.body.textContent=[screen.width,screen.height,screen.availWidth,screen.availHeight,devicePixelRatio],300)">`
    Each change shows the new size at once, matching "Pages see" in ⚙, without restarting or
    reloading; devicePixelRatio stays 1.
18. Scale 150%: everything is bigger and the desktop narrower; screen.width follows at once.
    Ctrl+plus zooms only the site.
19. Browser height 70%: the browser grows, the pad shrinks, the keyboard stays whole; the
    screen height pages see follows.
20. The phone's Back goes back in the page; with no history it leaves the app. Open it again:
    the same tabs and page, still scrolled where they were.

## Windows, downloads, restore

21. Ctrl+N: a new window shows; Ctrl+Alt+← / →: switches between windows; Ctrl+Shift+W closes one.
22. Right-click an image → Save image: the bar says saved to Downloads/MobileDesk.
23. A page's upload button opens Android's file picker; the chosen file is uploaded.
24. Force stop the app and reopen: windows and tabs come back.
25. A connected Bluetooth keyboard types and its shortcuts work; a connected mouse points,
    clicks and scrolls on the page.
