# Ghostar AutoFish

A client-side Fabric auto-fishing mod for Minecraft **26.3**: auto-cast, splash detection, junk/enchant filtering, chest deposit or **DonutSMP `/sell` auto-selling**, anti-AFK, auto-eat, low-durability rod swapping and fishing stats. Not required on the server.

> An auto-fishing mod independently developed by Ghostar: auto-cast, splash detection, item/enchant filtering, chest deposit, Donut auto-selling and AH listing. MIT licensed.

[中文 README](README.md)

## Features

| Feature | Description |
| --- | --- |
| Fishing loop | Casts the first rod automatically on enable; listens for the bobber splash sound and reels in when it lands within 2 blocks of your bobber, recasts after 0.75s |
| Bobber watchdog | If no splash within the configured time (default 50s; 30/50/90/off), reels in and recasts instead of waiting forever |
| Human delay | Randomized reel-in (0.25–0.7s) and recast (0.75–1.2s) delays |
| Item filter | Per-item KEEP/DROP (non-keep) and PING/MUTE for all 21 fishing loot items; 11 junk items are non-keep by default (including water bottles — only water-filled bottles count, other potions are never thrown or sold). Non-keep items are thrown away when Donut sell is off, and kept in the inventory to be sold when it is on |
| Enchant keep levels | Minimum keep level per enchantment for books/rods/bows (default: Mending, Unbreaking III); reads enchantment registry ids from data components, so it is **accurate in any client language**; protected items are never dropped or auto-sold |
| Ping | Sound + on-screen message when a marked item is caught |
| Chest deposit | At ≤1 free slot, finds the nearest chest/trapped chest/barrel within 2 blocks, opens it, deposits loot, restores your view; stops with a message if no chest is found instead of looping |
| **Donut auto sell** | When enabled, non-keep items are no longer thrown away but accumulate; a full inventory triggers `/sell` instead of a chest: sends the command, shift-clicks only the non-keep items into the sell GUI, clicks the bottom-right sell slot, then keeps fishing. Items not marked non-keep are never sold; rods and protected enchanted items are never sold either |
| **Donut AH listing** | Bows/rods can be set to a third state, AUCTION (Donut must be on): when caught, the item is equipped and listed via `/ah bow` / `/ah fishing_rod`, pricing off the first listing whose enchantments are at least as good as ours (all ours present at no lower level; better/extra is fine; durability and Vanishing ignored; listings are never left-clicked, paging via the bottom-right slot), then `/ah sell <price - undercut>` (undercut configurable, default 3k; at m-level prices the undercut is in m, default 0.1m, price floored like 1.2m). Caught rods are listed no matter how many enchantments they have; the only rod never listed is the one currently in use. Before fishing, the best-enchanted rod in the inventory is picked as the current rod and equipped (Luck of the Sea, Lure and Mending count equally per level; Unbreaking and Vanishing Curse score nothing either way; ties broken by remaining durability; nearly-broken rods are skipped). A better caught rod becomes the new current rod, and the rod it replaces is listed instead. A bow set to AUCTION in the main hand when pressing V is listed the same way. Caught bows/rods queue for listing whenever auto-fishing is on, with no short post-reel window to miss (lag or a full inventory delaying pickup no longer skips them), and the best rod is re-checked before every cast so a failed listing never leaves you fishing with the junk rod; an open inventory screen is closed automatically before sending /ah; listing shows on-screen progress (pricing/not found/GUI did not open), listing sequence: stop casting, wait 0.5s, handle the screen (backpack items are swapped with the inventory screen open, hotbar items by closing it and switching slots), wait 0.5s, equip the caught item, wait 0.5s, close the screen and sell; afterwards the previous rod is re-equipped and fishing resumes; retries once after 10s if the AH GUI does not open, commands sent unattended (plain sending gets dropped after closing a screen), and the rod being sold is never used for fishing |
| Anti-AFK | Every 60s turns ±5° and jumps if on ground |
| Auto eat | Below 14 hunger, reels in, eats hotbar food for 2s, re-equips the rod |
| Low-durability protection | At ≤2 rod durability left, swaps to a spare rod or stops — never fishes a rod to breaking (on by default) |
| Low-health protection | Disconnects below 3 hearts |
| No focus pause | Disables pause-on-lost-focus while enabled; restored on every stop path |
| Stats | Uptime, casts/hooks, fish/treasure/junk, XP estimate, hook rate and treasure rate, with reset |
| Bilingual UI | Switch Chinese/English in Settings (English by default), independent of the game language; menus, messages, item and enchantment names all follow |

## Keys

| Key | Action |
| --- | --- |
| `V` | Toggle AutoFish |
| `B` | Open menu (filter / settings / stats) |

Both can be rebound under Options → Controls → Miscellaneous.

## Usage

1. Face the water you want to fish in.
2. Press `V`. The mod finds a rod (main hand or inventory) and casts automatically.
3. Press `B` for the menu: set keep/drop/ping per item; use Settings for human delay, anti-AFK, auto-eat, Donut auto sell and UI language (English by default); Stats shows the session.
4. Full inventory, pick one:
   - **Chest mode** (default): keep a chest/barrel within 2 blocks.
   - **Donut sell mode**: enable "Donut Auto Sell" in Settings; only non-keep items are sold via `/sell`, no chest needed.
5. Press `V` again to stop. Every setting change is saved immediately.

### Donut auto sell details

- Triggers at ≤1 free inventory slot (checked before casting and every 5s while fishing).
- Flow: reel in → send `/sell` → wait for the GUI → shift-click non-keep items in, one stack every 3 ticks → click the **bottom-right slot** (the sell button) → wait for the GUI to close (closes it after a timeout) → verify space was freed → keep fishing.
- Only items explicitly marked DROP (non-keep) in the filter menu are sold; anything not marked non-keep is never sold. Fishing rods are never sold (even if marked DROP), and neither are protected enchanted items.
- If the GUI never opens (5s timeout) or the inventory is still full after selling, the mod stops with an on-screen reason instead of spamming `/sell`.
- The command defaults to `sell` and can be changed via `sell_command` in the config (no slash).

## Installation

Requires Minecraft **26.3**, Fabric Loader **≥0.19.3**, [Fabric API](https://modrinth.com/mod/fabric-api), Java **≥21**. Put `ghostar-autofish-1.1.12+26.3.jar` plus Fabric API in your `mods` folder. Client-only; works in singleplayer and multiplayer.

## Config

`config/ghostar-autofish.properties`, created on first run and updated live from the GUI: `human_delay`, `anti_afk`, `auto_eat`, `stop_on_low_durability` (default `true`), `donut_sell`, `language` (`en`/`zh`, default `en`), `sell_command` (default `sell`), `watchdog_seconds` (default `50`, 0 = off), `junk_items`, `ping_items`, and `enchant.<id>` minimum keep levels (-1 = don't keep).

## Module layout

Sources live in `src/client/java/com/ghostar/autofish/`:

| Module | Responsibility |
| --- | --- |
| `GhostarAutoFishClient` | Entry point: config load, V/B keybinds, per-tick dispatch |
| `config/AutoFishConfig` | Single source of configuration; persists to the Fabric config dir on every change |
| `core/FishingController` | Fishing state machine: cast/wait/reel/recast, watchdog, auto-eat, anti-AFK, full-inventory dispatch, unified start/stop |
| `core/DepositHandler` | Chest deposit flow with explicit failure results |
| `core/DonutSellHandler` | `/sell` flow: command, move non-keep items only, click sell slot, verify |
| `core/ItemFilter` | Inventory watcher: loot stats, ping, non-keep dropping (or accumulating for sale when Donut sell is on), enchant protection |
| `core/LootCatalog` | Data: 21 loot items, categories, 39 enchantment definitions |
| `core/InventoryUtil` | Free slots, rod/food lookup, equip-to-main-hand |
| `core/Stats` | Counters; hook rate = hooks/casts, treasure rate = treasure/casts |
| `mixin/SoundMixin` | Splash-sound hook detection |
| `screen/*` | Filter, enchant, settings and stats screens |
| `assets/ghostar-autofish/lang/` | `zh_cn.json` / `en_us.json` |

## Fixes over the original

- Casts the first rod itself; bobber watchdog instead of waiting forever
- Enchant filtering by registry id instead of English tooltip text (works on Chinese clients)
- All settings persist; config lives in the Fabric config dir
- No-chest / sell failures stop with a message instead of retry loops
- Pause-on-lost-focus restored on every stop path
- Low-durability rod protection on by default
- Honest stats (casts vs hooks, hook rate vs treasure rate, reset button)
- Full zh/en localization instead of raw translation keys and mixed Dutch text

## Building

JDK 21+, standard Fabric Loom project: `./gradlew build`, output in `build/libs/`. Versions in `gradle.properties` (Minecraft 26.3 / Loader 0.19.5 / Fabric API 0.168.0+26.3).

## Disclaimer

Auto-fishing, auto-selling and anti-AFK are automation; **many servers (including DonutSMP) may prohibit them**, and instant reel-ins, container click patterns and automatic commands can be detected. Check your server's rules first; use at your own risk. Singleplayer is unaffected.

## License

[MIT](LICENSE) © 2026 Ghostar
