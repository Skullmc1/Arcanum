# Skills Phases 2–6 — Roadmap Plan

Spec: `docs/superpowers/specs/2026-10-01-skills-system-design.md` (binding). Builds on Phase 1
(`2026-10-01-skills-phase1-framework-running-mining.md`, released as v1.12.8).

**Goal:** finish the spec's nine skills as a series of small, separately released updates.

**Format:** this is a roadmap. Each phase lists scope, interfaces, anti-exploit rules, unit tests and the
in-game checklist; exact code is written test-first when the phase starts.

## Global constraints

- One jar for 1.21.1 → 26.3, compiled against paper-api 1.21.1. Version-renamed constants go through `Compat`
  (attributes, sounds, enchantments, particles); nothing new is called on `Attribute`, `Biome`, `Enchantment`,
  `Sound` as an interface/class.
- Everything a player can tune lives in `skills.yml` with compiled-in defaults; **every random chance is a config
  value**, so tests can force it to 0 or 1.
- Creative/spectator players and disabled worlds earn nothing and get no perks (`SkillManager.canEarn`).
- Perk handlers never throw into the event: each skill's handlers are wrapped (spec §9) and log at most once per
  minute per skill.
- Blocks broken *by a perk* (tree felling, area dig, area harvest) are checked with a protection probe first: a
  `SkillBlockBreakEvent` (subclass of `BlockBreakEvent`) is fired for each extra block; if it is cancelled the block
  is left alone. Every skill listener ignores **all** `BlockBreakEvent` subclasses
  (`event.getClass() != BlockBreakEvent.class`), so neither this probe nor the `ExtraBlockBreakEvent` from the
  pending `fix/tool-break-protection` branch can award XP or perks twice.
- Every block type a skill pays XP for is tracked by `PlacedBlockTracker` when placed (logs, melons, pumpkins,
  dirt/sand/gravel/clay …). Placed blocks give no XP and no perks.
- No commit attribution lines. Each phase: own branch → green build → compat scan (both APIs) → Spyglass
  regression + phase checklist on 26.3 and 1.21.1 → fast-forward `main` → push → confirm the CI release.

## Release 1 — v1.12.8: Skills Phase 1

Fast-forward `main` to `feat/skills-phase1` exactly as tested (35/35 checks on 26.3 and 1.21.1), push, confirm the
GitHub release.

## Phase 2 — Logging (+ shared framework)

**Framework (task 0)**
- `SkillBlockBreakEvent extends BlockBreakEvent` and `BlockProbe.canBreak(player, block)`: fires it, returns
  `!isCancelled()`.
- `Skills.isPrimaryBreak(BlockBreakEvent)` helper; MiningSkill switches to it (unit test with a subclass instance).
- `PlacedBlockTracker.isPlaced(block)` (non-consuming) and `forget(block)`.
- `SkillsFeature.onToolBreak` routes by held tool: pickaxe → Mining, axe → Logging, shovel → Excavation (Phase 5).
- `ToolSpeedService` already supports several rules; register axe → Logging with the Mining efficiency curve.
- GUI shows every enabled skill (Running, Mining, Logging …) in skill order.

**Logging**
- XP: 6 per natural log/wood/stem (all `*_LOG`, `*_WOOD`, `*_STEM`, `*_HYPHAE`, bamboo block excluded), axe only.
- 50: tree felling — break a log with an axe, not sneaking → BFS over connected logs of the same family
  (26 neighbours), max 256 logs, horizontal radius 8 from the first log, only if the tree touches leaves
  (natural, `persistent=false`) within 2 blocks. Skips player-placed logs. Each extra log: protection probe,
  1 durability (Unbreaking respected via `ItemStack.damage`), stop before the axe would break; each log gives XP.
- 100: `bonus-log-chance` (0.25) extra log per log.
- 150: dropped saplings are planted at the stump if the block below is dirt-type and the stump spot is air.
- Timber rune breaks give Logging XP (routed through `onToolBreak`) but no felling (the rune already fells).

**Unit tests:** `LoggingPerks` (efficiency, thresholds, nextPerk text), log-family mapping
(`OAK_LOG`→`OAK`, `CRIMSON_STEM`→`CRIMSON`), `TreeScan` BFS on an in-memory grid (cap, radius, leaves rule,
placed-log skip).

**In-game:** XP per log; non-axe none; placed log none; level 49 no felling, 50 fells a tree (count logs),
sneak cuts one, placed log in a tree is left standing, protection probe cancelled → only the first log;
durability use; 100 bonus logs at chance 1.0; 150 sapling replant; axe break speed 2.2 at 150.

## Phase 3 — Farming

- XP: 8 per mature crop (wheat, carrots, potatoes, beetroots, nether wart, cocoa, sweet berries at age 3) broken;
  melon/pumpkin blocks 8 when not placed; 25 per breed (`EntityBreedEvent`, breeder is the player).
- 25: right-click a mature crop (empty hand or hoe) → harvest + replant (seed taken from the drops).
- 50: `extra-drop-chance` (0.25) of +1 crop item.
- 75: hoe right-click harvests 3×3 mature crops; 150: 5×5 and doubled yield.
- 100: `twins-chance` (0.15) — spawns a second baby of the same type.
- Every harvested block goes through the protection probe; immature crops are never touched.
- **In-game:** each crop, immature none, replant, 3×3/5×5 counts, doubled yield at 150, breeding XP, twins at 1.0.

## Phase 4 — Monster Hunting + Archery

**Monster Hunting**
- XP: 2 × victim max health, killer is the player, victim is `Enemy`/`Monster`; spawner-spawned
  (`SPAWNER`, `TRIAL_SPAWNER`) mobs are tagged in entity PDC on spawn and give nothing; `codex_dummy` metadata
  gives nothing.
- Looting: virtual +1 at 25/75/125 → extra 0..n copies of each non-equipment drop (vanilla-like roll).
- Bonus vanilla XP +10% per 25 levels.
**Archery**
- XP: 10 per arrow hit on a living non-player, not armor stand/dummy, +1 per 10 blocks distance (max +10).
- Damage +0.5% per level; 100: `recover-chance` 0.2 arrow returned to the shooter; 150: `free-shot-chance` 0.1
  (`EntityShootBowEvent#setConsumeItem(false)`).
- **In-game (sghelper: `/sgkill` damage-as-player, `/sgshoot`):** XP amounts, spawner mob none, dummy none,
  looting drop counts, XP bonus, arrow XP with distance, damage scaling, recover/free shot at 1.0.

## Phase 5 — Fishing + Excavation

**Fishing:** XP catch 40 / junk 10 / treasure 120 from `CAUGHT_FISH`; bite time −10/20/30 % (`FishHook` wait
time, via reflection-free API present in 1.21.1); treasure chance +5/+10 % (re-roll as treasure loot);
150 `second-catch-chance` 0.2. Bite time/treasure are best-effort in-game; reported if not measurable.
**Excavation:** XP 2 per natural dirt/grass/sand/gravel/clay/soul sand/soul soil/mud with a shovel;
shovel efficiency; 50 `bonus-drop-chance` 0.2 on gravel/clay/sand; 100 3×3, 150 5×5 dig (sneak disables),
each extra block probed, only blocks the shovel is the preferred tool for, durability per block.

## Phase 6 — Acrobatics + UI polish

**Acrobatics:** fall XP 6 per heart of final damage taken (MONITOR, not cancelled); swim XP 0.2/block only while
`isSwimming()`; fall damage −0.3 %/level (max 45 %), 150 negates falls ≤ 6 blocks; 50 +10 s breath
(`LivingEntity#setMaximumAir`, restored when the level drops), 100 Dolphin's Grace while swimming.
**UI:** milestone titles (every 25 levels) per spec §7, popup separator spacing, unknown skill ids preserved on
save, GUI fits nine skills.

## Rulings

- User waived the approval gate ("check it by yourself and approve it"); self-reviewed against spec §4, §6, §8, §9.
- Roadmap instead of full code up front: seven skills of full code would not fit; each phase is detailed when it starts.
- `fix/tool-break-protection` is not merged here (user has not asked); skills ignore `BlockBreakEvent` subclasses so it
  merges without double XP.
