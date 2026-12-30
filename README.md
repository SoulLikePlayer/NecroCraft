![img.png](./doc/img.png)

--- 

**NecroCraft** is an ambitious necromancy mod for Minecraft (NeoForge). The world of the undead has grown far too diverse and cruel for you to remain a bystander: you must now learn to **manipulate the dead**.

Customize your undead with **bonus items**, arm and equip them, and **evolve** your minions into different, stronger forms.

---

## Table of Contents

- [Core Pillars](#core-pillars)
- [Minions](#minions)
- [New Undead Creatures](#new-undead-creatures)
- [Orders, Behavior and Corruption](#orders-behavior-and-corruption)
- [The Soul Totem](#the-soul-totem)
- [Bonuses](#bonuses)
- [The Soul Carving Table](#the-soul-carving-table)
- [Items and Blocks](#items-and-blocks)
- [Technical Overview](#technical-overview)

---

## Core Pillars

-  **Customize**: shape each minion with bonuses stored on a Soul Totem.
- ️ **Equip**: give your minions weapons, tools and armor. They fight in melee, with bows or with spears.
-  **Evolve**: turn minions into stronger variants.
-  **Delegate**: hunting, farming, alchemy and storage, each minion with its own 27-slot inventory.

---

## Minions

Minions descend from two great undead lines, **zombies** and **skeletons**. Some variants can evolve further.

| Line | Minion | Evolutions |
|---|---|---|
| **Zombie** | Zombie | none yet |
| | Husk | Aridified, Ignited |
| | Drowned | Abyssal Drowned |
| | Shrieker | none yet |
| **Skeleton** | Skeleton | none yet |
| | Stray | Frosty |
| | Bogged | Rotten |
| | Parched | Dune |
| | Echoing | none yet |
| | Huntsman | none yet |

The Echoing Minion also investigates positions it has heard.

All minions share the same core behavior:

- They belong to a **summoner**, whom they follow and assist in combat.
- They teleport back to their owner when 12 or more blocks away, unless sedentary, wandering or corrupted.
- Their owner can open their inventory with a main-hand right-click (not sneaking, and not holding an Obedience Scepter or Nemesis Shard).
- Minions with hunting targets pick up loot.
- On death, they drop their inventory and trigger their on-death bonuses.

Some minions apply a signature effect with their melee hits and arrows. The Drowned Minion also grants itself **Curse of the Sea** (underwater breathing and healing while submerged).

---

## New Undead Creatures

The wild undead have diversified too. These are the new threats you will face.

### Shrieker (zombie)

A sculk zombie that hunts by **vibrations**. When it locks onto a new prey it can shriek, plunging nearby players into **Darkness** and alerting other sculk undead. It also calls them as it dies.

### Echoing (skeleton)

A sculk archer guided by **vibrations**, whose arrows inflict **Darkness**. When its target is out of sight but within 16 blocks, it charges a **sonic pulse** that hits anyway and knocks back.

### Huntsman (skeleton)

A hunter that leads a pack of 2 to 3 **Skeleton Wolves** and sometimes rides a **Skeleton Horse**. It also attacks living wolves and only spawns where there is no block light.

### Skeleton Wolf

A fast, fragile hound. Wild ones follow their Huntsman and fight its target; the wolf can also serve another master.

### Mirage (phantom)

A sand phantom that appears by day under open sky. It summons **illusions** (up to 6) and can swap places with one when hurt. Illusions vanish when struck. Its bite causes **Nausea** and interrupts elytra flight.

---

## Orders, Behavior and Corruption

| State | Follows and teleports | Behavior |
|---|---|---|
| Default | Yes | Follows, fights and works |
| Sedentary | No | Stays put, no weapon attacks |
| Wandering | No | Roams, fights and hunts on its own |

A **Nemesis Shard** can corrupt a minion. A corrupted minion no longer teleports to its owner and its inventory can no longer be opened. It drops 1 to 5 Nemesis Shards on death, while other minions have a 15% chance to drop one.

---

## The Soul Totem

The **Soul Totem** is the item you summon your minion from, and the save of its build: equipment (helmet, chestplate, leggings, boots, main hand, off hand) and bonuses. Insert it into the Soul Carving Table to review or change the loadout.

---

## Bonuses

Bonuses are the building blocks of a minion. They can add effects (on spawn, hit, damage dealt, kill, tick, teleport or death), grant permissions, define a profession, add hunting targets or make the minion sedentary.

### Types and Slot Limits

| Type | Purpose | Limit |
|---|---|---|
| **Passive** | General-purpose upgrades | Up to 8 |
| **Profession** | The minion's core job | 1 |
| **Post-Mortem** | Effect tied to death | 1 |

### Professions

| Profession | Role |
|---|---|
| **Hunter** | Hunts specific prey and collects loot |
| **Farmer** | Tends and harvests crops |
| **Alchemist** | Brews potions |

Farmers and Alchemists have advanced bonuses that unlock improved methods.

### Bonus Catalog

| Theme | Bonus items |
|---|---|
| Survival and utility | Solid Skin, Storage, Soul Generator, Trial Vault |
| Hunting and combat | Hunter, Slayer, Skeleton Wolf Invocation |
| Farming | Farmer, Advanced Farmer, Nether Wart Farmer, Auto Planter, Auto Tiller, Auto Fertilize, Seed Scavenger, Yield |
| Alchemy | Alchemist, Alchemist Brain, Advanced Alchemist, Alchemist Death |
| Death and corruption | Post-Mortem Explosion, Cycle of Nemesis |
| Undead relics | Sculked Rotten Flesh, Sculked Radar, Dehydrated Rotten Flesh, Mummy Wrapping, Cracked Husk Jaw, Trident Shard, Zombie Nautilus Shell, Stray Cape, Frosty Bone, Poisoned Bone, Echoing Bone, Withered Bone, Parched Bone, Netherified Bone, Mirage Membrane |

The **Netherified Bone** bonus makes a minion immune to fire.

---

## The Soul Carving Table

The **Soul Carving Table** is where you assemble a build: one Soul Totem slot, six equipment slots and eight bonus slots. Inserting a totem loads its configuration, removing it saves your changes.

---

## Items and Blocks

- **Key items**: Soul Totem, Obedience Scepter, Nemesis Shard, Necronomicon (Volume 1), Necrotic Shard, Powder and Apple, Phylactery Shard and Powder, Hunter Mark, Brain.
- **Bone gear**: sword, pickaxe, axe, shovel and hoe, plus fire-resistant netherified versions.
- **Blocks**: Soul Carving Table, Pedestal and Ritual Altar (with pedestal ritual recipes).

---

## Technical Overview

- **`AbstractMinion`**: shared base class (ownership, inventory, states, bonus triggers, death).
- **`MinionAi`**: brain-based AI (hunting, owner assistance, farming, alchemy, storage, chest fetching, following). Weapon attacks and wandering remain goals.
- **`ModEntity`, `ModItems`, `ModBlock`, `ModRecipes`**: registries.
- **`ModMemoryModules`, `ModSensorTypes`**: custom AI memories and sensors.
- **`AbstractBonusItem`**: base class of bonus items, with `BonusType` and `BonusTrigger`.
- **`SculkUndead`**: lets sculk creatures alert each other.
- **`MinionPermission`, `MinionProfession`**: capabilities and jobs.
- **`MinionEvolutionBootstrap`**: registers minion evolutions.
- **`NecroCraft`**: mod entry point.

---

*NecroCraft is a work in progress: new minions, evolutions and bonuses are being added.*