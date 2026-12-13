![Many Cursor Trails](https://raw.githubusercontent.com/malithedeveloper/ManyCursorTrails/main/docs/banner.png)

**A smooth trail behind your cursor in every menu.**
Ribbons, pixel blocks, dots, dashes and sprites, with particles and click effects. Client side only.

![The Rainbow preset on the title screen](https://raw.githubusercontent.com/malithedeveloper/ManyCursorTrails/main/docs/title.png)

---

## Features

- **Five styles:** ribbon, pixels, dots, dashes and sprites. Edges are soft and curves stay round, even at low frame rates.
- **14 presets** to start from, among them Diamond, Redstone, Ender, Blaze, Rainbow and Soul fire.
- **154 settings** for length, width, color, gradients, waves, randomness, particles and click ripples.
- **Basic and Advanced mode:** the settings most people change, or all of them on ten pages.
- **Save your looks** to files, or share one as a single line of text.
- **Your own particle:** drop a PNG into `config/manycursortrails/particles`.
- **Hide it from recordings:** turn the trail off while OBS or another recorder runs, or on Windows keep it on screen for you only.
- Works on the title screen, inventories, chat, the pause menu and screens added by other mods.

## Presets

![The 14 presets](https://raw.githubusercontent.com/malithedeveloper/ManyCursorTrails/main/docs/presets.jpg)

## Settings

Press **F9** in any menu, or use the Config button in the mod list (Mod Menu on Fabric). Rest the mouse on the **?** next to a setting to see what it does.

![Basic settings](https://raw.githubusercontent.com/malithedeveloper/ManyCursorTrails/main/docs/settings-basic.png)

![Advanced settings, Particles page](https://raw.githubusercontent.com/malithedeveloper/ManyCursorTrails/main/docs/settings-advanced.png)

## Recording and streaming

**In recordings** on the General page decides what recordings and streams show:

- **Visible:** the trail, the way you see it.
- **Off while recording:** no trail, for you too, while a recording or streaming program runs: OBS, Streamlabs, XSplit, Twitch Studio, PRISM Live Studio, vMix, Bandicam, Fraps, Dxtory, Camtasia, Medal and the common Linux recorders. Add other programs by name to `recorder_programs` in `config/manycursortrails.json`. NVIDIA, AMD and Xbox Game Bar recording cannot be noticed.
- **Only you:** you see the trail, recordings and streams do not. Needs Windows 10 version 2004 or newer and Minecraft 1.12 or newer, and works best in a window or borderless window.

## Custom cursor mods

The trail follows custom cursors from mods such as Minecraft Cursor. If a cursor's tip sits elsewhere, move the trail with Offset X and Offset Y on the Compatibility page.

![The trail behind the Minecraft Cursor pointer](https://raw.githubusercontent.com/malithedeveloper/ManyCursorTrails/main/docs/cursor-mod.png)

## Versions

- **Fabric:** 1.16.4 to 26.4, needs [Fabric API](https://www.curseforge.com/minecraft/mc-mods/fabric-api)
- **NeoForge:** 1.20.3 to 26.4
- **Forge:** 1.7.10, 1.8.9, 1.9.4, 1.10.2, 1.11.2, 1.12 to 1.12.2, and 1.14.4 to 26.4

Windows, Linux and macOS. Not needed on servers.

---

[Source code on GitHub](https://github.com/malithedeveloper/ManyCursorTrails) | [Report a bug](https://github.com/malithedeveloper/ManyCursorTrails/issues) | MIT License
