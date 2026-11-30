# Roadmap

Released: **0.1.0** (all 10 original milestones), **0.1.1** (card presets and match preview), **0.1.2** (items pass through connectors), **0.1.3** (presets split into raw materials and products), **0.1.4** (real textures and mod icon). Ideas below are grouped by release and ordered by value;
nothing here is final.

## 0.2.0 — Control and insight

- [x] **Card presets** (0.1.1): a "Presets" button in the card editor with ready-made rule sets (gold, iron, copper,
      diamonds, ores, wood, stone, food, tools, armor, mob drops, redstone…). Picking one fills in its
      rules, e.g. Gold → `#c:ingots/gold`, `#c:nuggets/gold`, `#c:storage_blocks/gold`,
      `#c:raw_materials/gold`, `#c:storage_blocks/raw_gold`, `#c:ores/gold`. Presets are JSON files in a
      datapack (`data/copperpipes/card_presets/*.json`), so players and modpacks can add their own without code.
- [x] **Match preview in the card editor** (0.1.1):
      - "Matches: N items" with a grid of item icons, so it is clear what the card lets through.
      - A test slot: put an item in it to see ✔/✘ and the rule that decided.
      - Clickable tags from the ghost slot: clicking a tag adds it as a rule.

- [ ] **Fix: waterlogged pipes**: a pipe or connector placed in water removes the water from its block, so
      there is a dry gap around the pipe. Pipes and connectors should be waterloggable like vanilla
      copper grates (a `waterlogged` property, water stays around the pipe and keeps flowing). Items keep
      moving through the pipe as before.

- [ ] **Redstone control for outlets**: a powered outlet stops sending (like a hopper). It wakes again when
      the signal is removed.
- [ ] **Comparator output on inlets**: signal strength from how full the container behind the inlet is.
- [ ] **Network inspection with the wrench**: right-clicking shows the outlets and inlets in the network,
      the items in transit, and where the held item would go.
- [ ] **Sorting card tooltip**: rules, priority and mode shown in the inventory without opening the editor.

## 0.3.0 — More sorting options

- [ ] **Outlet filter**: an outlet can hold a card and then pulls only the matching items (e.g. only coal from
      a furnace output).
- [ ] **Round-robin mode**: with equal priority, spread items over the inlets in turn instead of always
      filling the nearest one first.
- [ ] **Outlet upgrades**: speed upgrade and stack upgrade (send a whole stack at once).

## 0.4.0 — Look and feel

- [x] **Real textures** (`tools/GenTextures.java`): bevelled pipe frame with rivets and glass for all oxidation
      stages, connectors with orange (out) / blue (in) arrows, sorting card and wrench.
- [ ] **Sounds**: inserting a card, using the wrench, items arriving.
- [ ] **Particles** when a pipe with items inside is broken.
- [x] Mod icon (`tools/GenIcon.java`, rendered from the pipe textures).

## 1.0.0 — Public release

- [ ] **GitHub Actions**: build and run the gametests on every push, attach the jar to a release on a `v*` tag.
- [ ] **Modrinth page**: description, screenshots, gallery, automatic upload from CI.
- [ ] **Recipe viewer support** (EMI / JEI / REI): recipes, and dragging items into the card's ghost slot.
- [ ] **More gametests**: networks across chunk borders with unload/load, items in transit across a server
      restart, modded containers through the Transfer API.

## Maybe later

- Fluid pipes on the same network code.
- A "request" terminal: pick an item from all connected chests and have it delivered.
- Item counts per chest in the network inspection view.
