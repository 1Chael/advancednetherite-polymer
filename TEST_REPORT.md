# Advanced Netherite Polymer patch test report

## Summary

- `C1` inventory: **PASS**. The original workspace has an untracked standalone `polymer-patch/` project beside a clean upstream clone at `AdvancedNetherite/`. The clone is on `main`, remote `Autovw/AdvancedNetherite`, and has no local modifications. The checked target is tag `2.4.2-26.2` and base jar `advancednetherite-fabric-2.4.2-26.2.jar`.
- `C2` upstream: **PASS**. Target source: https://github.com/Autovw/AdvancedNetherite, tag `2.4.2-26.2`. CurseForge has MCKhaose's Advanced Netherite Polymer Patch, version 5.0.0 for 1.21.11 only; no source repository or 26.2 version was listed when checked. This project is a separate 26.2 compatibility add-on, not a fork of either upstream.
- `C3` license: **PASS**. Target source reports GPL-3.0. Patch carries GPL-3.0. No target assets or code are copied into the patch; it references the installed target mod's assets at runtime. Fabric/Polymer API code is used via dependencies.
- `C4` clean build: **PASS**. Fresh staging build with Java 26 (`--release 25`), Loom 1.17.21 and Gradle 9.8.2 completed `BUILD SUCCESSFUL`. Jar: `build/libs/advancednetherite-polymer-1.0.0+26.2.jar` in this clean source checkout.
- `C5` isolated server: **PASS**. Port 25602; Minecraft 26.2, Loader 0.19.5, Fabric API 0.152.2+26.2, Advanced Netherite 2.4.2-26.2, Polymer 0.17.5+26.2. Log loaded 51 mods, `48 items, 4 blocks, 1 creative tabs`, `Self-check finished: 53 entries checked, 0 errors`, and successful pack generation. Clean shutdown. This is a headless result only.
- `C6` redaction: **PASS for the clean repository candidate**. Candidate source, filenames and jar were scanned for workstation home/user/host, real email, secrets, generated server files and build artifacts; zero personal-data hits. The commit uses the GitHub noreply identity as required by the plan. `.local`, `libs/*.jar`, `build`, `run`, logs and zips are ignored. Original working folder contains old generated logs/world data and must not be used as a publish source.
- `C7` docs: **PASS**. README, LICENSE, CHANGELOG, `.gitignore`, CREDITS and LISTING are present.
- `C8` listing: **PASS**. See LISTING.md. AI status is `LIKELY REJECTED` because user reported almost the entire project was AI-written; user directed design and execution.
- `C9` GitHub: **PASS** when pushed: private repo and fresh-history branch link to be recorded by lead after agent push.

## Polymer tasks

| Task | Status | Evidence |
|---|---|---|
| P1 Inventory | PASS | Exact target tag source and jar inspected. 48 items: 4 ingots; 16 armor pieces (helmet/chestplate/leggings/boots across iron, gold, emerald, diamond); 24 tools (axe, hoe, pickaxe, shovel, sword, spear for each tier); 4 block items. Blocks: `netherite_iron_block`, `netherite_gold_block`, `netherite_emerald_block`, `netherite_diamond_block`. One Advanced Netherite creative tab. Vanilla-format recipes and loot tables exist in target; no custom recipe type or serializer. No custom entity, block entity, menu, effect, keybind, HUD, or network packet registered by target. Armor perks and extra loot are target server gameplay and have not been separately tested with a vanilla client.
| P2 Item model IDs | PASS | Overlay returns `advancednetherite:<item path>`; target jar has corresponding `assets/advancednetherite/items/<path>.json` definitions for all 48 items, including spear and armor definitions. Startup self-check found zero missing overlays/models. Four unused target `models/item/netherite_*_block.json` files have dangling texture refs; the item definitions use block models. Pack did not show them as active references.
| P3 Optional synced/modded registries | PASS (vacuous) | Exact target source registers only `BuiltInRegistries.ITEM`, `BLOCK`, and `CREATIVE_MODE_TAB`; it defines no custom SYNCED+MODDED registry. Creative tab is explicitly marked server-side by `RegistrySyncUtils.setServerEntry`. Startup registry self-check and successful server start showed no registry sync error. No custom registry required OPTIONAL handling.
| P4 Overlay timing | PASS | `AdvancedNetheriteFabricMixin` injects at TAIL of `AdvancedNetheriteFabric.onInitialize`; log reports nonzero 48/4/1 counts.
| P5 Nested items | UNTESTED | No real vanilla client or packet capture. Test items inside a shulker and bundle before claiming nested stacks convert.
| P6 Resource pack | PASS (server-side generation/hosting) | Required pack integration enabled. With Polymer Auto-host `setup_early: false`, generated at `.local/test-server-25602/polymer/resource_pack.zip`; server log confirms generation. Client download/render remains untested.

## Entity table

No custom entities or mobs in the exact target inventory; each row is N/A.

| Check | Status | Evidence |
|---|---|---|
| Spawn | N/A | No custom entities |
| Look | N/A | No custom entities |
| Hitbox | N/A | No custom entities |
| Animation | N/A | No custom entities |
| Behaviour | N/A | No custom entities |
| Drops | N/A | No custom entities |
| Lifecycle | N/A | No custom entities |

## GUI table

No custom menus. The creative tab is marked server-side, so vanilla clients will not see it.

| Check | Status | Evidence |
|---|---|---|
| Open | N/A | No custom menus |
| Layout | N/A | No custom menus |
| Input | N/A | No custom menus |
| Safety | N/A | No custom menus |
| State | N/A | No custom menus |
| Items | N/A | No custom menus |

## Client limitations and manual tests

Owner confirmation relayed to lead: “all tested client tests passed.” The existing local report says no real client was available, and no version, client logs, screenshots, or test matrix were found in this folder. Client checks below remain UNTESTED pending details. Suggested steps:

1. Install only Fabric 26.2 client, then connect to the test server and accept its resource pack.
2. Ask an operator to `/give` every tier's ingot, armor, axe, hoe, pickaxe, shovel, sword, spear, and block item. Confirm names, icons, held models and item stack behavior.
3. Wear all four armor sets and inspect first/third-person appearance and trims. Confirm extra armor tooltip text; server tooltip calls may fail because upstream code touches a client-only class.
4. Place, mine, pick up, and relog with each of the four blocks. Check textures, drops and collision.
5. Check recipes, loot/advancement sync, and a modded item nested in shulkers/bundles. These sync paths were not verified.
6. Confirm the target creative tab is absent for vanilla players and use `/give` or recipes to access items.

## Substitutions / known issues

- The Advanced Netherite creative tab is hidden from vanilla clients, not replaced with a custom Polymer creative tab.
- Server-side tooltip detail can be omitted because the target's armor tooltip invokes `net.minecraft.client.Minecraft`.
- Armor perks, extra drops, recipe sync, nested item stacks and all visual behavior require in-game testing.
- No target entities or menus exist, so there are no entity/GUI substitutions.
- Existing MCKhaose patch is 1.21.11 only; this patch adds a 26.2 compatibility target but no additional gameplay feature.

## Errors and warnings

No errors in final clean build or final server run. Gradle reports deprecated features and restricted native access warning from Gradle's native platform. The Minecraft test server emits the expected offline-mode warning (test-only server) and an upstream untranslated item-tags development warning. No remaining `Caused by:` stack trace.

## Artifacts

- Jar: `build/libs/advancednetherite-polymer-1.0.0+26.2.jar`
- Resource pack: `.local/test-server-25602/polymer/resource_pack.zip`
- Listing: `LISTING.md`
- Fresh GitHub repo: private under owner account; lead to attach URL after push.
