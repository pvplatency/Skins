<p>
  <a href="https://modrinth.com/mod/fabric-api"><img alt="Requires Fabric API" height="40" src="https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/compact/requires/fabric-api_vector.svg"></a>
</p>

# Skins

**Store and edit and switch** your Minecraft skins inside the game. On servers with Skins installed changes apply live for everyone without relogging.

<p align="center">
  <img width="49%" src="https://cdn.modrinth.com/data/cached_images/17d9bb58a9895c3479d3bc8fddbdb58a184bb8fb.jpeg" alt="Grid view with spotlight panel and search box">
  <img width="49%" src="https://cdn.modrinth.com/data/cached_images/8c15b11d77f4f382c5956df2ef34314bcdca0df7.jpeg" alt="Focus view with filmstrip">
</p>

> Needs a real Minecraft: Java Edition account to upload to Mojang. Offline and local-only mode stay client-side only.

### Sources

- **Username**
- **UUID**
- **Image URL**
- **Local PNG** (drag and drop supported)
- **Texture identifier**

---

### Menus

Open Skins from the icon beside Friends on the title screen or from the preview widget on the title and pause menus. On first launch your current skin is saved automatically.

<p align="center">
  <img width="49%" src="https://cdn.modrinth.com/data/cached_images/8c5a48c9956bc5633a009441f404736dd829c072.jpeg" alt="Title screen with Skins icon and preview widget">
  <img width="49%" src="https://cdn.modrinth.com/data/cached_images/09348777348ec7b3162862a4227148f7df9bcc08.jpeg" alt="Pause menu with Skins preview widget">
</p>

### Browsing

- Filter by name in **Grid** view or switch to **Focus** view for a large preview with a bottom strip
- Toggle **Reorder** to drag skins into any order
- Right-click any card for **Apply** / **Edit** / **Copy** / **Delete** or double-click to apply
- Step through skins with arrow keys and press `Enter` to apply
- Selection and search and scroll stay saved between opens

### Edit Skin

<p align="center">
  <img width="80%" src="https://cdn.modrinth.com/data/cached_images/8e06415e65157fd04ad567a2b6338a62de8194fd.jpeg" alt="Edit Skin window">
</p>

Pick a source and model (`Classic` / `Slim`) and optional hotkey (up to 9 quick-switch slots) from one screen. Drag a `.png` file straight onto the window to load it.

### Settings

<p align="center">
  <img width="80%" src="https://cdn.modrinth.com/data/cached_images/031f2856302b4bd6a789cd8bf6b90cc504ff819d.jpeg" alt="Skins settings screen">
</p>

Configured through **YetAnotherConfigLib (YACL)** across **Interface** / **Controls** / **Previews** / **Account & Alerts**.

---

### Building

Targets Fabric across Minecraft `26.1` through `26.4.1` via Stonecutter (requires Java 25 and system Gradle):

```sh
gradle chiseledBuild --no-daemon
```

Output jars are written to `versions/<mc>/build/libs/skins-<version>+<mc>-fabric.jar`.

---

### FAQ

<details>
  <summary>Why does it say local only?</summary>
  Offline mode or <b>Local Only Mode</b> skips Mojang uploads. Sign in with a real account and leave Local Only Mode off for the green check icon.
</details>

<details>
  <summary>Do servers need this mod?</summary>
  Only for instant swaps without relogging. On vanilla servers rejoin so other players see your updated skin.
</details>

<small>
Idea inspired by <a href="https://modrinth.com/mod/skinshuffle">Skin Shuffle</a> by <a href="https://modrinth.com/user/IMB11">IMB11</a>, go check out the OG!!
</small>
