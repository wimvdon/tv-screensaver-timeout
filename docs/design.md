# Design of Screensaver Timeout

This app's own design choices. They apply to this app only (see CLAUDE.md, "Decisions stay in this repository"). Everything not covered here follows Material 3 (the material-design-3-ui skill).

- Icon: a crescent moon on its own, gradient `#B388FF` → `#7C4DFF` → `#4527A0`, on plain white
  (adaptive-icon background and TV banner), centred in the adaptive-icon canvas. Seed `#7C4DFF` for
  the palette (the gradient's middle stop). The TV banner shows the same crescent on white, scaled
  so the proportion to the banner is the same as in the launcher icon. The app has no logo
  inside the screens, so there are no plates anywhere.
- An Android TV app: always dark (one fixed scheme, no Theme or Dynamic color settings) and drawn
  with TV Material.
- The look (2026-12-04, the owner's choice after the Assistant app's settings): a bold title, an
  illustrated header card, a coloured pill for the main switch and grouped tiles, adapted to a
  TV instead of copied from a phone:
  - **Two columns** inside 48 × 27 dp of page padding for TV overscan. Left (372 dp): the app's
    name in semibold display type, the header card, the pill, and the version at the bottom.
    Right: the choices. With text set larger than 1.3× the columns become one scrolling column.
  - **Header card:** 28 dp corners on the tile tone, with a small illustration (a TV showing the
    icon's crescent, or a lock in the setup state) and the current time in large type. It is read
    out as one sentence ("The Google TV screensaver starts after 1 minute.").
  - **Pill:** Keep this setting, the app's main switch. Filled with the primary container while
    on, the tile tone while off.
  - **Grouped tiles:** the time choices are one group: tiles on the tile tone `#211F26` (one step
    above the background), 2 dp apart, 20 dp corners on the outside of the group and 4 dp between
    tiles. Section headers are in the primary colour. Restore is a tile of its own with an icon.
  - **Focus is the one accent.** The item the remote is on takes the primary colour with
    on-primary text, becomes fully round and grows to 1.03×. Nothing else on the screen uses a
    filled primary, so the focus is found at a glance from the sofa. Radio buttons and the switch
    follow the focused tile's colours.
  - Left from the choices reaches the pill; right from the pill goes to the first choice.
- Setup needed (no permission): the same page. The header card shows the lock and "Permission
  needed"; on the right one tile holds the instruction and the ADB command in a monospace box,
  with **Check again** (has the focus) and **Open settings** below it. Both buttons are tonal and
  take the primary colour when focused, like the tiles.
- Icons are Material's paths as vector drawables, as there is no icon library.
