# The Last Bastion: install guide (Windows)
For players who have never used Prism Launcher. Set-up takes about 30 minutes, most of it waiting for downloads.

## What you need
- A Minecraft Java Edition account (Microsoft login). Bedrock or console does not work.
- A PC with 16 GB RAM or more (the game gets 8 GB, 12 GB is better) and about 10 GB free disk space.
- Internet. You do not install Java yourself: Prism downloads Java 21 for you.
- The file `LastBastion-instance.zip` from the host (do not unzip it).

## 1. Install Prism Launcher
1. Open https://prismlauncher.org/download and choose Windows, then the "Installer" version.
2. Run the installer and keep the default options. Start Prism Launcher.
3. In the first-run window pick your language and click "Next". If it offers Java, accept the download.
4. Click "Add Account" (top right, or the profile icon), then "Microsoft account". Log in in the browser and copy the code if asked.

## 2. Import the pack
1. In Prism click "Add Instance".
2. Choose "Import" in the left list.
3. Click "Browse", select `LastBastion-instance.zip`, then click "OK".
4. Wait until "Last Bastion" appears in the main window. It has no mods yet, that is normal.

## 3. Set the memory
1. Right-click "Last Bastion" and choose "Edit" (or select it and click "Edit Instance").
2. Click "Settings" in the left list.
3. Tick "Memory", set "Maximum memory allocation" to 8192 MiB (12288 MiB if you have 24 GB RAM or more). Leave "Minimum" at 512.
4. Close the window.

## 4. First start (10 to 20 minutes)
1. Select "Last Bastion" and click "Launch".
2. A small "packwiz" window downloads about 100 mods, config files and shader packs. Wait until it closes. Do not click "Cancel".
3. Minecraft then starts. The first start to the main menu takes 5 to 10 minutes. Later starts take 2 to 3 minutes.
4. If a Java window asks to download Java 21, click "Download".

## 5. Join the server
1. On the main menu click "Multiplayer", then "Add Server".
2. Type any name and `<SERVER ADDRESS>` as "Server Address". Click "Done".
3. Double-click the server. You arrive in the hall: read the rules panel and press the accept button.
4. Type `/rules` in chat any time to read the rules again.

## Keys that matter
The pack sets them on a new install, so that no two mods share a key. Change them in "Options", "Controls", "Key Binds".
- Atlas (map): `,` (comma).
- Combat roll: the key left of `1` (`` ` `` or `^`, depends on your keyboard).
- Voice chat menu (also groups): `.` (period). Mute microphone: `M`. Push-to-talk: Caps Lock, switched on in the voice chat menu.
- Race and skill menu (Tensura): `B`. Skills in slots: `Z`, `X`, `C`. Next mode of a skill: `K`. Race ability: `J`. Dodge: `H`. Name a monster: `N`.
- Spells (Iron's): spell wheel `R`, cast `V`. Curios: `G`.
- Quiver: hold `O`. Create toolboxes nearby: hold right `Alt`.
- Land claims menu: `'` (apostrophe, next to Enter on a US keyboard). On another keyboard look it up under "Open Parties and Claims".

## Updates
Every start of "Last Bastion" checks for new mods and updates them. Always start the game from Prism and wait for the "packwiz" window. If the server says "mod mismatch", just restart the game once.

## Shaders (optional)
Shaders cost a lot of FPS. Try without first.
1. In game press "Esc", then "Options", "Video Settings", "Shader Packs".
2. Click one pack (Photon is the favourite; "MakeUp Ultra Fast" suits weak PCs) and click "Apply".
3. Turn them off by choosing "(off)".

## When something goes wrong
1. Crash or black screen: close the game, start it again once. A first start that was stopped half way finishes on the second try.
2. Error "403" or "rate limit" in the packwiz window: wait one hour and start again.
3. Mods did not update: right-click "Last Bastion", choose "Folder", delete the `mods` folder, then start the game. It downloads everything again.
4. Still broken: right-click "Last Bastion", "Edit", "Minecraft Log". Click "Copy" and send the text to the host. Do not send screenshots of the whole window.
5. Low FPS or short freezes: lower the render distance to 8 and make sure the memory is set (step 3).

## Open points (not verified)
- The exact name of the zip file, and that Prism keeps the pre-launch command when importing it.
- Whether the first-run window shows a Java download; Prism may fetch Java 21 only at the first launch.
- Mod count and download time (100 mods and 10 to 20 minutes are estimates).
- Voice chat keys (V, M, G) and the Tensura menu key (B) are the mods' own defaults, not read from the pack. Only the atlas and roll keys are set by the pack (`pack/options.txt`).
- Memory advice (8 to 12 GB): the pack's freeze test with 12 GB and generational ZGC is not finished (STATUS).
- `<SERVER ADDRESS>` is not known yet.
