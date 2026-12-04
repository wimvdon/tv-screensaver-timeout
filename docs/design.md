# Design of Screensaver Timeout

This app's own design choices. They apply to this app only (see CLAUDE.md, "Decisions stay in this repository"). Everything not covered here follows Material 3 (the material-design-3-ui skill).

- Icon: a crescent moon on its own, gradient `#B388FF` → `#7C4DFF` → `#4527A0`, on plain white
  (adaptive-icon background and TV banner), centred in the adaptive-icon canvas. Seed `#7C4DFF` for
  the palette (the gradient's middle stop). The TV banner shows the same crescent on white, scaled
  so the proportion to the banner is the same as in the launcher icon. The app has no logo
  inside the screens, so there are no plates anywhere.
- An Android TV app: always dark (one fixed scheme, no Theme or Dynamic color settings) and drawn
  with TV Material, so the remote's focus scales and highlights items.
- One screen, laid out like a settings list: the time choices as list items with a radio button,
  then Keep this setting (switch) and Restore. 48 × 27 dp page padding for TV overscan.
- Setup needed (no permission): the setup state replaces the screen, with the ADB command in a
  monospace box, **Check again** as the main button and **Open settings** as the alternative.
- Icons are Material's paths as vector drawables, as there is no icon library.
