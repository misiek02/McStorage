# Recipes

Every Copper Pipes recipe, laid out as it goes into a crafting table. All recipes are also in the in-game recipe
book. Back to the [README](../README.md).

| Result | Ingredients | Type |
|--------|-------------|------|
| [8 × Copper Pipe](#copper-pipe) | 6 copper ingots, 3 glass | shaped |
| [Outlet Connector](#outlet-connector) | 1 hopper, 1 copper pipe | shaped |
| [Inlet Connector](#inlet-connector) | 1 copper pipe, 1 hopper | shaped |
| [Sorting Card](#sorting-card) | 1 paper, 1 copper ingot | shapeless |
| [2 × Sorting Card (copy)](#copying-a-sorting-card) | 1 sorting card, 1 paper | shapeless |
| [Pipe Wrench](#pipe-wrench) | 4 copper ingots | shaped |
| [Waxed Copper Pipe](#waxed-copper-pipes) | 1 copper pipe, 1 honeycomb | shapeless |

**Legend:** 🟧 copper ingot · 🔲 glass · ⬛ hopper · 🟫 copper pipe · 📄 paper · 🃏 sorting card · 🍯 honeycomb ·
▫️ empty slot

---

## Copper Pipe

Gives **8 pipes**.

| | | |
|:-:|:-:|:-:|
| 🟧 Copper Ingot | 🟧 Copper Ingot | 🟧 Copper Ingot |
| 🔲 Glass | 🔲 Glass | 🔲 Glass |
| 🟧 Copper Ingot | 🟧 Copper Ingot | 🟧 Copper Ingot |

New pipes are unoxidized. Like copper blocks, placed pipes slowly weather through the stages
**exposed → weathered → oxidized**, and each stage is slower (speed 1.0 / 0.7 / 0.45 / 0.25).
An axe scrapes one stage off.

## Outlet Connector

Hopper **above** a pipe. Pulls items out of the container it is attached to.

| | |
|:-:|:-:|
| ⬛ Hopper | |
| 🟫 Copper Pipe | |

Any column works. The pipe can be any copper pipe: any oxidation stage, waxed or not.

## Inlet Connector

Pipe **above** a hopper (the outlet upside down). Puts items into the container it is attached to.

| | |
|:-:|:-:|
| 🟫 Copper Pipe | |
| ⬛ Hopper | |

Any column works. The pipe can be any copper pipe: any oxidation stage, waxed or not.

## Sorting Card

Shapeless: put both items anywhere in the grid.

| | |
|:-:|:-:|
| 📄 Paper | 🟧 Copper Ingot |

A new card is empty. Right-click with it to open the editor and add rules.

## Copying a sorting card

Shapeless: one card and **exactly one** paper anywhere in the grid. Gives **2 identical cards** (same rules,
priority and mode), so the original comes back together with the copy.

| | |
|:-:|:-:|
| 🃏 Sorting Card | 📄 Paper |

## Pipe Wrench

| | | |
|:-:|:-:|:-:|
| 🟧 Copper Ingot | ▫️ | 🟧 Copper Ingot |
| ▫️ | 🟧 Copper Ingot | ▫️ |
| ▫️ | 🟧 Copper Ingot | ▫️ |

## Waxed copper pipes

Shapeless: a pipe and a honeycomb anywhere in the grid. Waxed pipes never oxidize, so they keep their speed.

| | |
|:-:|:-:|
| 🟫 Copper Pipe | 🍯 Honeycomb |

Works for every stage; the waxed pipe keeps the stage it had:

| Pipe | + Honeycomb = |
|------|---------------|
| Copper Pipe | Waxed Copper Pipe |
| Exposed Copper Pipe | Waxed Exposed Copper Pipe |
| Weathered Copper Pipe | Waxed Weathered Copper Pipe |
| Oxidized Copper Pipe | Waxed Oxidized Copper Pipe |

A placed pipe can also be waxed by right-clicking it with a honeycomb, and an axe removes the wax again, the same
as with vanilla copper blocks.
