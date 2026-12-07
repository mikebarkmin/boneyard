# BONEYARD — Domino Roguelite (working title)

> A roguelite about building combos on a shared domino board.
> The goal is a score line, as in Balatro, but the scoring comes from classic domino
> variants (All Fives, Bergen, Matador). The rule-bending is inspired by Gambonanza.
> Built with **scratch-for-java** and meant to be a clean **reference implementation**
> for the library, shipped on Steam.

---

## 0. Decisions so far

| Topic | Decision |
|---|---|
| Core play | Shared board with open ends. Scoring patterns are checked after every play. |
| Patterns | All Fives, Bergen and others are parallel *patterns* (like poker hands) that can be leveled up. |
| Board | A **grid** (default 12×8 cells). Each table starts with a fresh board. You get N plays and M knocks (discards) per table. |
| Grid cells | Cells can carry modifiers: bonuses from you and your shop, curses from bosses. A stone covers 2 cells. |
| Bosses | Bosses **twist a rule and/or reshape the grid**. They do not place stones. |
| Per play | Place 1–3 stones, then score the board once. |
| Pip range | Double-six (28) base bag. Pips up to 9 can be added through the shop and bags. |
| Scope | Lean 1.0: 8 halls × 3 tables, ~10 bosses, ~40 house rules, ~15 tools, 5 bags |
| Code goal | A showcase for scratch-for-java: readability first, documented, teachable |
| Platforms | Win / Linux / Mac, Steam Deck verified, controller support |
| Steam | Achievements and cloud saves via Steamworks |
| Languages | English and German from day one |
| Originality | Don't copy Balatro. Borrow from Gambonanza, Luck be a Landlord and Slay the Spire. |
| Art style | **Pixel art** on a 640×360 stage, scaled by whole numbers (`Window.usePixelArt()`), one 33-colour palette, the built-in pixel font Jersey 10. Easy to extend by hand: see `ART.md`. |
| Theme | Everything is a **graveyard**: the currency is **souls** (a pale green wisp icon), the 8 levels are **crypts** (Grüfte), the shop is **the bone artist** (die Knochenritzerin) in her studio, house rules are **charms** (Talismane), pattern booklets are **flash sheets** (Motivbögen), a table is a **plot** (Grabstätte), its score line the **tribute** (Tribut) and the score your **offerings** (Opfergaben; the points of a play stay *Punkte*), the cells Ossa sells are **grave goods** (Grabbeigaben), her reroll shows **new designs** (Neue Motive), the wild inlay is the **skeleton key** (Dietrich), the lucky one the **wishbone** (Gabelbein), glass became **rotten** (Morsch: it may crumble to dust), the shuffle tool **turns the soil** (Umgraben), the knock is **burying** stones (Verscharren: the unwanted stones go into the ground, new ones are dug up from the bag), losing a table means "the boneyard keeps you". Cells are objects on the ground: candle (+Mult), wisp (+souls), haunt (scores twice), bone dice, curse rune, broken bone (−Mult), open grave (the stone is buried). In the code the old structural names stay: `hall`, `table`, `knock`, `Shop`, `CellType.GOLD`/`BONUS`/`CRACKED`; only `money` became `souls`. |
| Places | Ordinary tables are played in a **graveyard**: grass cells, tombstones as walls, an iron fence, mist. Every boss brings **its own place**: ground, walls, fence, scene and weather (the Frost: snow and ice blocks; the King: a purple crypt with sarcophagi). See `BoardStyle.java` and `ART.md`. |

---

## 1. Core loop

```
RUN ─► Hall 1 ─► Hall 2 ─► … ─► Hall 8 ─► Victory (endless mode unlocks)
         │
         ├─ Table A (choose 1 of 2 tables, shown with modifiers and reward)
         ├─ Shop
         ├─ Table B (choose 1 of 2)
         ├─ Shop
         └─ BOSS TABLE (the boss twists a rule and reshapes the grid; shown before you start)
             └─ Shop + boss reward
```

### 1.1 A table (one round)

- The **grid starts empty** (apart from its cell modifiers). Your first stone is the *set* and can go on any free cells.
  If it is a double, it is a **spinner** and can open 4 ends.
- Draw a **hand of 7** from your **bag** (the "boneyard").
- You have **4 plays** and **3 knocks**.
  - **Play:** place 1–3 stones, each touching an open end (drag them from the hand onto the board,
    or click a stone, then a cell). Then the board is **scored once**.
  - **Bury** (*Verscharren*, `knock` in the code): discard up to 3 stones from your hand and redraw. Staged stones stay on the board.
    It began as the classic domino "knock"/pass; the name now says what it does and fits the graveyard.
- Reach the **score line** before your plays run out, or the run ends.
- A stone that does not match still goes down, with a **broken joint**: every broken joint halves
  the play's final Mult (scored last, after the charms). So the player can make mistakes, or pay
  that price on purpose to set up an end, as in Balatro where every hand is legal but some are weak.
  You are only **blocked** when no free cell is left next to any open end: then spend a knock, or
  the play is lost.

### 1.1a The grid

The board is a grid of square cells, **8 × 6** (`Layouts.WIDTH/HEIGHT`). That is small on
purpose: a table places at most 12 stones (24 cells), so by its end half the board is full and
every placement counts. Each stone covers **2 orthogonally adjacent cells**, one cell per half.

- **Placement:** a new stone must attach to an **open end**. The numbers should match (same
  number; sum 7 under Matador rules; anything for a wild stone); a joint that does not is
  **broken** and halves the Mult (`JoinKind.BROKEN`). The glow shows the cells where the held stone
  matches; a ghost that would break a joint turns red. A stone can continue **straight or turn 90°**,
  so lines snake around the grid.
- **Dead ends:** an open end that faces a wall, the grid edge, or an occupied cell is **dead**.
  It is still shown, but nothing more can attach to it. Dead ends still count for patterns,
  so you can deliberately "freeze" a good end, e.g. keep a 5 for Fives.
- **Space is a resource.** Lines that grow carelessly box themselves in. The grid is the
  main source of planning depth, alongside the hand.
- **Cell modifiers** apply when a stone half lands on that cell. They are scored during the
  "House rules and inlays" step, in board order.

**Cell types:**

| Cell | Source | Effect when a half lands on it |
|---|---|---|
| Normal | – | none |
| **Bonus** `+3` | shop, rules | +3 mult |
| **Double Pip** | shop, table choice | the half's pips count twice for points |
| **Gold** (shown as a wisp) | shop, Gilded bag | +3 souls |
| **Echo** | rare shop item | that stone's effects trigger twice |
| **Wall** | bosses, layouts | cannot be used at all |
| **Curse** `×0.5` | bosses | final mult of this play is halved |
| **Minus** `−2` | bosses | −2 mult (it can go negative, which is then clamped to 1) |
| **Restricted** | bosses | only a certain kind of stone may be placed here: "doubles only", "even only", "≤ 3 only", "blanks only"… |
| **Cracked** | bosses | the stone placed here is destroyed after the table (it is removed from your bag) |
| **Fog** | bosses | the cell's real type is hidden until something is placed on it |

Grid layouts are hand-authored as small templates (shapes, walls, starting modifiers).
They are mixed per table, which makes every table look and play differently.

### 1.2 Scoring: Points × Mult

Scoring happens in **visible steps, one after another**. The animation is part of the feel.

1. **Stone points:** add the pips of every stone placed this play.
2. **Patterns:** evaluate the **open ends** after the play. Every pattern that triggers adds Points and Mult.
3. **House rules and inlays:** these fire in order, left to right (rule slots) and along the board (inlays).
4. `score = points × mult` is added to the table total.

**Base patterns (each can be leveled up in the shop):**

| Pattern | Trigger | Base | Origin |
|---|---|---|---|
| **Fives** | Sum of open ends is a multiple of 5 | +sum×2 pts, +2 mult | All Fives / Muggins |
| **Bergen** | Two open ends show the same number | +20 pts, +2 mult | Bergen |
| **Double Bergen** | Same as Bergen, and one of those ends is a double | +35 pts, +3 mult | Bergen |
| **Lock** | All open ends (3–4) show the same number | +60 pts, +5 mult | new |
| **Chain** | 3 stones placed in one line in a single play | +30 pts, +3 mult | new |
| **Spinner** | A double is open on 3+ sides | +25 pts, +2 mult | Sniff / Spinner |
| **Empty Grave** (Leeres Grab; `BLANK_WALL` in the code) | All open ends are 0 | +50 pts, +4 mult | new |
| **Domino!** | Your hand is emptied this play | ×2 final mult | classic "Domino!" call |
| **Matador** | Each joint that sums to 7 (only possible with Matador rules or stones) | +7 pts, +1 mult per joint | Matador |

Example: ends show `5 | 5 | 3 | 2`, so the sum is 15.
Fives triggers (+30 pts, +2 mult) and Bergen triggers (+20 pts, +2 mult). With 9 pips placed:
`(9 + 30 + 20) × (1 + 2 + 2) = 295`.

> The core skill is **steering the open ends**. Should you set up a Bergen this play,
> or end on 15 for Fives, or keep a 6 open for next turn?

### 1.3 How scores grow (Balatro-style scaling)

The score lines grow about **240×** from crypt 1 to crypt 8
(`RunState.HALL_TARGETS`: 200, 450, 1,100, 2,600, 6,400, 14,000, 27,000, 48,000; the second
table of a crypt ×1.5, the boss ×1.5 twice, the King too). Adding points cannot keep up with that: a run is won by
**multiplying**. The sources of growth, from steady to explosive:

- **Pattern levels** (flash sheets, one on each counter of Ossa's): each level adds points *and* +2 or +3
  Mult, so a pattern you build on grows like a Balatro planet.
- **Charm tiers** (Dec 2026, after Brotato's weapons): every charm has a tier, I to IV. Buying a
  charm you hold at the same tier merges the two into the next tier, in one slot (and a merge can
  cascade: a tier I bought next to a tier I and a tier II becomes a tier III). The numbers of a tier
  roughly double: +4/+8/+13/+20 Mult, x2/x2.5/x3.25/x4.5, and a tier costs what its copies would
  (×1, 2, 4, 8). The build charms also grow each time their pattern scores, faster on a higher
  tier, and a merge keeps the growth of both: a copy bought later is never wasted. Ossa offers a charm
  you hold twice as often (so a second copy turns up), one of the build you have begun three times as
  often, from crypt 3 on now and then a charm of a
  higher tier, tier IV only in endless mode, and never one held only at tier IV.
- **×Mult charms**: *Clockwork*, *Lucky Seven*, *Grave Choir* (×1.35 per pattern that scored, so
  combos multiply), *Ossuary* (×0.5 more per boss beaten in the run), *Tally Marks* (+1 Mult per
  plot won in the run).
- **One growing ×Mult charm per build**, so every way of playing has its own engine (see 1.3a):
  *Hungry Grave* (×0.1 more every time Fives scores), *Mourners* (×0.2 more whenever a Bergen
  pattern scores), *Funeral Procession* (×0.05 more per stone of a play in which Chain scores),
  *Seventh Seal* (×0.1 more per joint that sums to 7), *Crossroads* (×0.25 more per open end beyond
  three when Spinner scores), *Bare Bones* (×0.04 more per plain stone placed); all share
  `GrowingCharm`. At tier I they start at ×1; tiers II, III and IV start at ×1.3, ×1.7 and ×2.3 and grow
  1.3, 1.7 and 2.3 times as fast. A fixed start without growth was tried first (Dec 2026): the
  simulated Bergen and Spinner builds fell to 1–2 %, so the growth came back. The steady ones:
  *Pauper's Grave* and *Reliquary* (×0.3 per enchanted stone in the bag; enchantments then come up
  twice as often).
- **Ossa's counter**: six spots, each with any kind of offer (charm 36 %, enchantment 22 %, stone
  15 %, tool 12 %, grave good 15 %), a reroll that costs more each time, and one service: **levelling any pattern** (3 souls plus its
  level). Thinning the bag is no service any more: the **saw**, a tool on her counter, does it.
- **Charm rarity**: common (grey, 5 souls), uncommon (green, 7), rare (blue, 9), epic (purple, 11);
  boss relics are crimson. A charm spot first rolls a tier (55 / 30 / 12 / 3 %), then a charm in it,
  so the odds do not depend on how many charms a tier holds. The seven rares were the strongest
  uncommons in a bot simulation; the three epics are the former rares. The colour shows on the card
  rim and the slot ring, and rare charms and up shine, so the descriptions no longer name the tier. Flash
  sheets are no longer sold; one is still among the keepsakes (two levels at once).
- **Enchanted stones**: rotten ×2, wishbone +8 Mult, and so on.

### 1.3a Builds and replayability

A run should be able to go several ways, decided by what Ossa happens to offer. The simulator
checks this: `mvn -q -pl domino-sim exec:java -Dexec.args="200 BONE 6 all"` plays every
**strategy** (`domino-sim/Strategy.java`: the charms, flash sheets and enchantments a build buys
and keeps) with every bag, and prints the win rate, the crypt reached, the endless depth, and how
often the build found its key charm and how strong it grew. One strategy runs with
`-Dexec.args="200 BONE 6 chain"`, the old shop-everything bot with no fourth argument.

| Build | Key charm | Win rate (bot, by bag, surface; Dec 2026 with tiers, open counter, levelling) | Best with |
|---|---|---|---|
| Fives | Muggins, Hungry Grave | 28–63 % | Gilded, Ghost |
| Bergen | Mourners | 11–33 % | Gilded, Ghost |
| Chain | Funeral Procession | 24–56 % | Gilded, Bone |
| ×Mult | Grave Choir, Ossuary, Clockwork | 9–36 % | Gilded, Marrow |
| Matador | Seventh Seal | 13–40 % | Ebony, Gilded |
| Stones | Reliquary | 23–46 % | Gilded, Ash |
| Spinner | Crossroads, Pauper's Grave | 3–35 % | Jet, Ash |
| Plain | Bare Bones | 20–53 % | Charnel, Gilded |

For the starters there are three charms of their own: *Crossroads* (×0.2 more per open end beyond
three whenever Spinner scores: the Ghost bag starts with Spinner at level 3), *Pauper's Grave* (×0.5
Mult per stone the hand holds fewer than 7: the small hands of Ebony and Ghost become a strength)
and *Bare Bones* (×0.04 more per plain stone placed: the plain Bone bag's engine, the opposite of
Reliquary, so enchanting becomes a choice).

With keepsakes, relics, events and Ossa leaning towards the build (Dec 2026) every build wins
on some bag, from about 5 % to 50 %; a build now holds its key charm in 65–85 % of runs (it was
about half). The surface became easier on purpose: the depths take it back. The Chain build on
the Bone bag wins 31 % at the surface, 18–20 % at depths 2 to 4, 5 % at depth 6 and 2 % at
depth 8 (`… exec:java -Dexec.args="100 BONE 6 chain 8"`). Still weakest: Spinner without the
Ghost, Jet or Ash bag, and the ×Mult build on the plain bags.

Earlier (Dec 2026): before every build had a growing ×Mult charm, only Fives and ×Mult
ever won; Bergen, Chain, Matador and Stones builds all died in crypts 5–7, where flat +Mult falls
behind the curve. Builds win when they find their key charm (about half the runs do); a winner
holds it nearly always. The bot is weak, so these are floors: a person wins more often.

Still weak: Stones without a head start of enchanted stones. Ebony (one stone less in the hand,
lines +25 %, and it starts with Matador's Code, which pulls the run towards Matador) never wins
with it; Ebony + Matador is its best pairing (25 %).

### 1.4 Endless mode

After the Boneyard King the victory screen offers **Keep digging** (*Weitergraben*): the run goes on
with crypt 9, 10, … until a table is lost. Each further crypt's score line is ×2, and the step
itself grows 8 % per crypt (`RunState.hallTarget`), so every run ends eventually, as in Balatro.
Each crypt gets a random boss, every eighth the King again. (It was ×2.6: crypt 9 was then a wall
that ended nearly every won run at once; with ×2 the bot's winners reach crypt 10–13.) The run counts as won; the end screen
says how deep you dug. Scores saturate at `Long.MAX_VALUE` and show as `1.23e15` from 100 million on.

### 1.5 The feel of scoring

A play is replayed step by step (`ScoreAnimator`), and three things make it build up:

- **A rising scale.** Every scoring step plays the next note of an A minor pentatonic: points on a
  bone xylophone, +Mult on a glass bell, ×Mult on a deep bell that bends upwards and hits harder each
  time. Long combos are heard climbing. The sounds are our own, synthesized by `tools/build_sfx.py`.
- **Punch.** The points and Mult chips jump with every change; ×Mult adds shake, colour split and
  sparks, stronger with every ×Mult of the same play.
- **Soul fire.** As soon as the running points × Mult would beat the score line on its own, ghostly
  flames catch around the chips (`shaders/soulfire.frag`) and burn higher, then from soul green to
  pale blue, the further the play goes past it.

Then the total **slams** onto the board (one font size too big for a few frames), flies into the
score, which counts up with rising ticks; crossing the score line rings an arpeggio with a
shockwave.

---

### 1.5 Tutorial

"Tutorial" on the title screen starts a fixed run (`Tutorial.SEED`) whose first plot is rigged
(`Tutorial`, `TableState.rig`): a 3|5 from "an earlier play" lies in the middle, the hand holds the
stones for the lessons. Ossa speaks in a box over the board (`Coach`) and follows the board, not a
script of clicks: lesson 1 a Fives (the 5|2 on the 5), lesson 2 a Chain (3|1, 1|4, 4|0); a play
without a pattern gets a hint, another pattern gets praise. Both lessons together reach the tribute
of 200 (`TutorialTest`). After the plot the run goes on as usual. It teaches the one rule new players
miss: only the new stones score their pips; points come from patterns on the open ends, old stones
included.

## 2. Special content (my own design, not a Balatro copy)

The guiding idea, taken from Gambonanza: the best items **change the rules of the board**,
not only the numbers. The board itself is spatial, so items can use **adjacency**,
as Luck be a Landlord does.

### 2.1 House rules (passive, 5 slots, ~40 at 1.0)

These are permanent rule changes, ordered left to right, each with a tier from I to IV (see 1.3:
two of the same kind and tier merge). Early ideas, many since changed:

- **Matador's Code:** joints may also match when they sum to 7. Each Matador joint gives +1 mult.
- **Muggins:** Fives scores twice, but Bergen is disabled.
- **Mexican Train:** the board starts with a second line. Each play can add to only one line.
- **Surveyor:** walls no longer make ends dead. You can place a stone "over" one wall cell.
- **Purifier:** the first curse cell you cover each table becomes a bonus `+3` cell instead.
- **Edge Runner:** a stone that touches the grid edge gives +4 mult.
- **Sniff:** your first double of each table is always a spinner and also gives +10 mult.
- **Long Arm:** you may place 4 stones per play, but the last stone gives no points.
- **Clockwork:** every 3rd play scores twice.
- **Boneyard Rat:** each knock gives +1 permanent point to a random stone in the bag.
- **Snake Eyes:** stones with 0 or 1 pips give ×1.5 mult when placed.

### 2.2 Inlays (permanent modifiers on single stones)

These upgrade or decorate individual stones in your bag. They are shown as overlays on the stone art.

- **Gold:** +2 souls when placed.
- **Rotten** (*Morsch*, `Inlay.ROTTEN`; it was glass): ×2 Mult. Each time it is scored there is a
  1 in 4 chance it crumbles to dust and leaves the bag. The tool *Grave Mould* (*Moder*) rots a stone.
- **Iron:** cannot be blocked. It may attach to any end.
- **Wild half:** one half counts as any number.
- **Mirror:** copies the inlay of the stone it is attached to.
- **Ember:** +5 points for each adjacent stone on the board. This is a spatial effect.
- **Echo:** triggers again if it is still an open end next play.
- **Wake** (*Erwecken*): a matching joint scores the directly joined older stone's pips and inlay again.
  A stone can wake once per play. Its ground cells and past placement effects do not retrigger.

### 2.2a Ghost pips (*Geisteraugen*)

A half can count **more than one number**. A ghost pip is a shimmering soul-teal dot in a free pip
spot: it may count or not, so a 3 with one ghost pip is a 3 or a 4, with two a 3, 4 or 5. A half
holds at most 9 pips, ghosts included; a half of nothing but ghost pips can be anything up to their
number. Chosen over a 7-segment system (Dec 2026): pips keep the stones dominoes, read at a glance,
and a half's choices are always neighbours.

- **Where they come from:** Ossa's *Ghost Needle* tool (a ghost pip on each half of a stone), and
  her stones for sale (1 in 4 carries one on each half).
- **Placing:** ghost pips count automatically when needed for a joint or a restricted cell. A free
  half can use its ghost pips when another stone attaches. Open ends count their printed value
  until a joint or cell restriction requires more pips.
- **Showing:** the stone shader draws blinking ghost pips in the hand, in the placement preview and
  on the board. Stones with ghost pips keep the shader at low quality.
- Model: `Stone.ghostTop()/ghostBottom()`, `topValues()/bottomValues()`, `addGhostPip()`.

### 2.3 Tools (single-use items, ~15)

- **Chisel:** change one half's pip by ±1 (this can create 7–9 pips).
- **Chalk:** level up a pattern.
- **Saw:** destroy a stone, which thins the bag.
- **Glue:** fuse two stones into a *triple stone* with 3 halves.
- **Flip coin:** reroll the shop.
- **Rewind:** undo the last play, once per table.
- **Paint:** turn one cell into a bonus `+3` cell for the next table.
- **Scrub:** remove one curse, restriction or wall from the current grid. This is the main counter to bosses.

### 2.4 Bags (starting decks): sets dug up from the boneyard

Old dominoes were carved from bone and ebony. Every bag is a set made of its own material, and
its twist fits that material. Each stone back shows a skull over crossed bones.

| Bag (EN / DE) | Material | Twist |
|---|---|---|
| Bone / Knochen | Ivory bone, ebony pips | Standard 28 stones. |
| Ebony / Ebenholz | Black ebony, bone pips (the old Spanish set) | Matador's Code from the start; hand −1, score lines +25%. |
| Gilded / Vergoldet | Yellowed bone with gold leaf (a grave robber's set) | 4 gold stones, the bone artist 1 soul cheaper; score lines +15%. Unlocks at hall 2. |
| Marrow / Knochenmark | Bone stained blood red | Bergen, Double Bergen and Lock start at level 3, +1 knock; score lines +10%. Unlocks at hall 4. |
| Ghost / Geister | Pale, spectral bone | Spinner starts at level 3, +1 knock; hand −1. Unlocks at hall 6. |
| Charnel / Beinhaus | Old charnel-house bone, double-nine | 55 stones (0|0 to 9|9): big sums, a bag that is hard to steer. Unlocks with *King of the Boneyard* (win a run). |
| Jet / Gagat | Polished black jet, silver pips | Only the 13 stones whose numbers differ by one at most; +4 souls; score lines +45%. Unlocks with *Skin and Bones* (win a plot with ≤ 20 stones). |
| Ash / Asche | Ash-grey bone | A ghost pip on one half of every stone; hand −1, score lines +30%. Unlocks with *Huge Play*. |
| Double-Nine (later) | to be designed | 55 stones, giving big sums for Fives. |

---

## 3. Bosses: they twist the rules and fight over the grid

Bosses do not play stones. Each boss brings a **rule twist** and, after every play, a **move** on
the grid, aimed at the open ends where the play goes on. Its next move is **shown before you play**
(red hatching on the cells it will take), so a boss is a puzzle, not a surprise: a stone laid on a
threatened cell takes it from the boss. A move never leaves the hand without a legal stone; if it
would, the boss takes it back.

A boss fight has three parts, the same for every boss (`Boss`):

- **Seals.** Three wax seals lie on the grid. A stone on a seal breaks it: +1 soul, and the boss
  skips its next move. Break all three and the boss is beaten before the score: it moves no more,
  its rule is lifted (the Matador's joints are free again, the Hoarder gives the stone back), and the
  run's relic rises a tier (+3 souls when there is no relic or it is at tier IV). The bot breaks
  about 2.4 seals per fight, so seals pay 2–3 souls a boss; runs are won as often as without them. So every play
  asks: chase points, or break the boss?
- **Two lines.** A boss takes its tribute twice (each ×1.5 the crypt's line; "TRIBUTE 1/2"). The first
  time, the offerings start again from nothing: what a play scores beyond the line is lost, so one
  huge play cannot end the fight. You get one more play, so a first line reached late is not a loss
  foretold. The boss rages: its moves take twice as many cells, one more seal joins those still unbroken (seals broken earlier still count), the screen
  shakes, its portrait turns to its raging one (`bosses/<id>_rage.png`) and its rage arrangement
  plays (`*_rage.ogg`). A boss beaten by its seals stays beaten. The rule is told where it cannot be
  missed: the boss's entrance says "Takes its tribute twice: 2 × 1,350", the table choice shows
  "2×1,350", and two brass diamonds beside "TRIBUTE 1/2" fill as the tributes are paid.
- **Feedback.** Seal pips beside the portrait, the next move under it ("Next: 2 walls"), the changed
  cells pulse with a sound of their own, and the status line says what happened.

| Boss | Rule twist | Start | Move (cells; doubled in the rage) |
|---|---|---|---|
| **The Mason** | – | Four pillars. | Walls 2 cells in front of your stones. |
| **The Accountant** | Fives is disabled for the first 2 plays. | Broken bones (`−2`) across the grid. | Taxes 2 cells: broken bones. |
| **The Matador** | Stones may *only* join when the numbers sum to 7. | – | His cape: 2 cells take only stones summing to 7. |
| **The Purist** | Doubles give no points. | A band of "doubles only" cells across the middle. | 2 more cells take doubles only. |
| **The Frost** | – | 2 curse `×0.5` cells. | The frost creeps 1 cell on, toward your stones. |
| **The Hoarder** | Hand size −1. | Wisps turn into open graves. | Cracks 2 cells open (a stone there leaves the bag). |
| **The Mirror** | A pattern that triggered last play scores 0 this play. | – | Walls the cells mirrored from your stones (in the rage, top to bottom too). Not shown ahead: your play is its plan. |
| **The Gambler** | – | 5 bone dice: random mult ×0.5 to ×3. | Throws 2 dice in front of your stones. |
| **The Collapse** | – | – | The edge (row or column) farthest from your stones falls in. |
| **Final: The Boneyard King** | A different pattern switched off every play. | Fog over half the grid. | The fog grows back over 3 cells. |

**The Boneyard King has three stages**: he takes his tribute three times, each ×1.2 the crypt's line
("Fordert seinen Tribut dreimal: 3 × N", three diamonds beside "TRIBUTE 1/3"). Stage 1 is the fog
and one pattern off per play. Stage 2 is his rage: the fog grows back twice as fast, one more seal,
+1 play, `king_rage.png` and `boss_king_rage.ogg`. Stage 3 is his true form: **two** patterns off
every play, one more seal and +1 play again, `king_final.png` and a third arrangement,
`boss_king_final.ogg`. In the simulation (600 runs) the bot wins 69 % of King fights, against 80 % with
two lines of ×1.5, and runs are won 21 % of the time instead of 24 %: the King is the hardest fight of
a run, as a final boss should be.

Seals carry over between stages: a new stage adds **one** seal to those still unbroken instead of
laying three fresh ones, so breaking seals early is never wasted (3 seals for a boss, up to 5 for
the King). In the simulation (600 runs) this lifts runs won from 21 % to 23 %, King fights won from
69 % to 73 %, and bosses beaten by their seals from 19 % to 21 %.

**Measured** (bot, 300–400 runs over the three bags, `Bot` values a seal at a tenth of the line).
Scores grow so steeply within a table that one score line, at ×2, was mostly won in two plays of
about six, before the boss had moved twice; the bot won 90–99 % of boss tables. Raising one line
barely touched that (×3: 94 %) but cost the run (31 → 22 % won), because the losses stack over eight
bosses. Two lines with the score emptied in between:

| Boss setup | Runs won | Bosses won | Plays per fight | Second half reached |
|---|---|---|---|---|
| One line ×2 | 29 % | 97 % | 2.2 | 36 % (rage at half) |
| One line ×3 | 22 % | 94 % | 2.6 | 46 % (rage at half) |
| Two lines ×1 + ×1 | 30 % | 96 % | 2.9 | 100 % |
| **Two lines ×1.5 + ×1.5** (chosen) | **22 %** | 93 % | 3.2 | 99 % |
| Two lines ×2 + ×3 | 9 % | 87 % | 3.6 | 98 % |
| Two lines ×3 + ×4.5 | 5 % | 82 % | 4.0 | 98 % |
| Lines ×1.5 + ×3, overflow carried | 15 % | 90 % | 3.0 | 99 % |

The extra play for the second half (added after a player lost a fight that reached its first line on
the second-to-last play) moves the chosen setup from 22 % to 23 % of runs won and from 93 % to 94 % of
boss fights won. Carrying the overflow needs bigger lines for the same difficulty and gives shorter fights. With the
chosen setup nearly all boss losses happen in the second half (6 % against 1 %), the bot breaks
2.5 of the six seals, and 19 % of bosses fall to their seals (33 % before fresh seals). Bosses can
only become the wall of a run if the ordinary tables get easier.

Beating a boss gives a choice of 1 of 3 **boss relics** (`content/relics/`): stronger charms, one
per boss, the beaten boss's own always among the three. A run holds **one relic at a time** in its
own slot next to the charms. An equipped relic gains one tier per boss defeated, up to tier IV.
New relics start at tier I, and the reward screen shows the equipped relic's tier and effect
for comparison. A relic also leaves its boss's mark on the run:
stage shader (`post.frag`) draws a glow along the edges in the boss's colour, with the boss's
weather drifting through it (the Frozen Heart's snow, the Cape's embers, the Sack's gold glints).

A boss enters with a short scene (`BossIntro`): the board darkens, a band in its colour opens, its
portrait and name slide in and land with a thud, its twist is read out. A click or key skips it;
with reduced motion nothing slides.

| Boss | Relic | Tier I effect |
|---|---|---|
| Mason | Mason's Trowel | +6 Mult per stone of a play touching a wall or the grid edge |
| Accountant | Accountant's Ledger | x1 Mult plus 0.08 per soul held, up to x3 |
| Matador | Matador's Cape | joints may sum to 7 and Matador scoring gives x1.75 Mult |
| Purist | Purist's Pearl | doubles score their pips again and give +6 Mult |
| Frost | Frozen Heart | +4 Mult per dead open end |
| Hoarder | Hoarder's Sack | +1 hand size, +2 souls per plot won |
| Mirror | Mirror Shard | patterns other than Domino trigger two extra times when they score on consecutive plays |
| Gambler | Loaded Die | x1.35 Mult per six among the placed halves |
| Collapse | Keystone | +2 plays on every plot |
| King (endless only) | Bone Crown | x2.5 Mult |

**Design guardrail:** every boss grid must still allow at least one legal opening with the
starting bag. The `domino-sim` bot (see 6.1) checks this for every boss layout.

---

## 4. The bone artist (shop) and souls

After each table, souls come from: the base reward, 1 soul per unused play, and soul effects.

The shop is **the bone artist's studio**: **Ossa** (Latin for "bones"; EN "Ossa, the Bone Artist",
DE "Ossa, die Knochenritzerin"). She is
the game's one friendly character: a tattoo artist who engraves and enchants domino stones
instead of skin. She greets you with one line each visit. Everything she sells is part of her trade:

**Her counter: 5 spots, like a roguelike shop** (`Shop.SPOTS`; two charms and the goods on top,
the enchantment and the flash sheet below). A bought spot stays empty ("Sold") until a reroll:
- 2× **charm** (a house rule: an enchanted bone trinket on your belt, 5 slots, sell with right-click)
- 1× **goods**, by chance one of: a **stone** (sometimes already enchanted), a **tool** (her spare
  needles and chisels, single use) or a **grave good** for every following plot (candle, double
  pip, wisp, haunt)
- 1× **enchantment** (an inlay: gold, rotten, iron, skeleton key, ember, wishbone, wake). **You choose the
  stone**: the bag opens and you pick which stone she works it into. It replaces an older
  enchantment. Prices: iron 3, gold and ember 4, rotten, wishbone and wake 5, skeleton key 6 souls. This
  is the studio's heart: bags are built on purpose, like Balatro's tarot cards that change chosen cards.
- 1× **flash sheet** (a tattooist's design sheet: levels up one pattern, 3 souls)

The sixth spot is her **flash book** (*Motivbuch*): **reroll** the whole counter. The price rises
steeply within a visit: 2, 3, 5, 8, 12 … souls (each step one more than the last), back to 2 on the
next visit. Few spots and dear rerolls make every visit a decision: buy what is there, or pay to
look for the piece the build is missing. (Until Dec 2026 she laid out 8 cards, two of them flash
sheets; the simulator's win rates fell by about a third with 5 spots, see 1.3a.)

**Holding** (*Zurücklegen*): the padlock in a card's corner asks Ossa to put an offer aside. A held
offer stays on its spot through rerolls and waits, at the same price, in the next visit, until it
is bought or let go (`Shop.toggleHold`, kept in `RunState.heldOffers`). The random numbers are drawn
all the same, so holding changes nothing else on a seeded counter. It lets a player who is a few
souls short save up for the piece the build needs.

**No grinding service:** removing a stone from the bag is the job of the **saw**, a tool sold on
the counter like the others and used at a table on a stone in the hand.

In the code the old names stay: `Shop`, `RuleItem`, `BookletItem`; enchantments are
`EnchantItem`, bought with `Shop.enchant(item, stone)`.

Bag thinning matters as much as bag growing. A small bag gives you more control over the ends.

**Also in the 1.0 scope:** a **table choice** before each table. You pick between 2 tables,
each with a visible modifier and reward (for example "+4 souls, but only 3 plays"). This gives
Slay-the-Spire-style route decisions without a full map.

---

## 5. Replayability and meta progression

What brings a player back is that the next run can go differently, and that there is always a
next goal. Built in Dec 2026:

- **Depths** (*Tiefen*, `content/Stake.java`, the stakes of other roguelikes): eight levels below
  the surface. Each keeps the burdens above it and adds one: score lines +15 %; no starting souls
  and 1 soul less per plot; two −2 Mult cells on every ordinary plot; one burial less; Ossa 1 soul
  dearer; bosses x1.25; one charm slot less; one play less against bosses and +15 % more. Winning a
  run with a bag opens the next depth **for that bag** (`Profile.depthOpen`), so 8 bags × 9 depths
  is a long ladder. The depth is chosen on the bag screen.
- **Unlocks through achievements** (`content/Unlocks.java`): the build charms (Hungry Grave,
  Mourners, Funeral Procession, Seventh Seal, Reliquary, Crossroads, Pauper's Grave, Bare Bones,
  Grave Choir, Ossuary), two tools, two bosses (Mirror, Collapse) and the three new bags wait for
  an achievement. Most are earned by playing the build once (score a Chain → Funeral Procession),
  so the first runs stay simple and later runs keep finding new things. `RunState` gets the
  locked set and keeps it out of the shop, the keepsakes and the bosses. The end screen lists
  what a run unlocked. 24 achievements in all, mirrored to Steam.
- **Keepsakes** (*Andenken*): at the start of a run, one of three free gifts: a charm (never a
  rare one), a tool, or a flash sheet worth two levels. The first step of a build is a choice.
- **Boss relics**: see section 3.
- **Ossa leans towards your build** (`content/Builds.java`): a charm that shares a build family
  with one you own comes up twice as often. The families are the simulator's strategies.
- **Grounds and twists**: ordinary plots pick their ground from 12 layouts (`Layouts.ORDINARY`:
  the open field, a tomb in the middle, a slope, candles, a chapel, a treasury with wisps, a
  gambler's row of dice, fences, an ossuary, a corner …), shown on the plot card's map. Twelve table
  twists, five of them new and about play, not numbers: misty (10 hidden cells), old grave (a stone
  from no bag lies in the middle), Matador's night (joints may sum to 7), silent (Bergen patterns
  score nothing, +4 souls), echoing (two haunt cells).
- **Events on the way** (`content/GraveEvent.java`): on the way to the second plot of a crypt,
  one time in two, something waits: the grave robber, a damp vault, the gravedigger, bone dice, a
  vigil, a wisp, an open coffin. Two choices each, or walk on; seeded like everything else, and a
  run meets each at most once.
- **Daily dig** (`run/Daily.java`): one run a day, the same for everyone. The date gives the seed,
  the bag and the depth (surface to 3); everything is unlocked. The title shows today's best.
- **Collection and history** (`CollectionStage`): charms, relics, bosses, tools, bags, events and
  achievements, each found one shown, the others a question mark (with the achievement that
  unlocks it); and the last 30 runs with their seeds to copy.
- **Seeded runs (done):** a run's 64-bit seed is shown as a 13-character code, `XXXX-XXXX-XXXXX`
  (Crockford base 32, no I, L, O or U; `SeedCode`), in the pause menu and on the end screen with a
  Copy button. On the bag screen the player types or pastes (Ctrl+V) a code, or any word, which is
  hashed into a seed; empty means random. The same seed gives the same run: randomness comes in
  independent streams derived from the seed, a purpose and a place (`RunState.stream("shop", crypt,
  plot)`; streams for setup, bosses, offers, shop, keepsakes, relics, events, and per plot the draw
  pile and the luck of scoring), so offers, shops, bosses and draws do not depend on what happened
  before or how often a screen asked. Only screen effects (shake, confetti, Ossa's greeting) are
  not seeded. The same seed with different unlocks can differ in the shop: a shared seed is exact
  between players with the same unlocks, and always in the daily dig.
- **Endless mode** after Hall 8.

---

## 6. Tech architecture (scratch-for-java 7.2.1)

**Library facts:** version 7.2.1 is published on Maven Central (`org.openpatch:scratch`, `scratch-desktop`
plus modules `scratch-ui`, `scratch-actions`, `scratch-gamepad`, `scratch-save`).
It needs Java 17+ and uses its own LWJGL/OpenGL renderer, no longer Processing.
It includes fullscreen, pixel-art scaling, music streaming, gamepads and rebindable actions.

### 6.1 Principle: core vs. view

```
domino-core/     Pure Java, NO scratch dependency → unit-testable and simulatable
  model/         Stone, Half, Bag, Hand, Grid, Cell, CellType, Placement, OpenEnd, Joint
  layouts/       Grid templates (walls, starting cells) for tables and bosses
  rules/         LegalMoves, MatchRule (Identical, Matador7, Wild…)
  scoring/       ScoringEngine → List<ScoreStep>  (the UI animates these steps)
  content/       HouseRule, Inlay, Tool, Boss, BagType (one class per item, registered)
  run/           RunState, Hall, Table, Shop, Economy, SeededRandom
  events/        GameEvent bus (StonePlaced, PatternTriggered, TableWon…)

domino-game/     scratch-for-java presentation
  Main.java      Window setup (640×360 pixel art, whole-number scaling: 2× on Steam Deck, 3× at 1080p)
  stages/        TitleStage, HallStage, TableStage, ShopStage, CollectionStage, SettingsStage
  sprites/       StoneSprite, CellSprite, HandView, GridView, ScorePopup, RuleSlotSprite, BossSprite
  ui/            Buttons and tooltips (scratch-ui), Focus navigation for gamepad
  input/         Actions bindings (mouse + keyboard + gamepad)
  i18n/          messages_en.properties, messages_de.properties (ResourceBundle)
  save/          scratch-save, JSON run snapshot
  steam/         SteamService interface + steamworks4j impl + NoSteam stub

domino-sim/      Headless balancing bot: plays 10,000 seeded runs → score curves (CSV)
```

**Why this split works for a reference implementation:**
- Learners see how a "real" game keeps logic out of `Sprite.run()`.
- The scoring engine returns a list of **steps**, so the view can play each one with a timer and a sound.
  This is the clearest teaching example of separating logic from presentation.
- Content is one small class per item, for example `class MugginsRule implements HouseRule`. It is easy to read and easy to mod later.
- The simulator lets you tune balance with numbers instead of guessing.

### 6.2 Key technical points

- **Seeded RNG everywhere.** This gives reproducible bugs, shareable seeds and deterministic tests.
- **Grid model:** `Grid` is a 2D array of `Cell` (type, modifier, occupant). A `Placement` is a stone
  plus its two cell coordinates. Legal moves come from checking the open ends against free neighbouring cells.
  It is simple data, which makes it easy to unit-test and easy to teach.
- **Grid layouts:** hand-authored as small text templates (e.g. `#` = wall, `+` = bonus, `x` = curse).
  These are readable in a code review and also an easy place for modders and students to start.
  The scratch-for-java **Tiled** extension is an option if layouts become more visual later.
- **Rendering:** fixed cell size (e.g. 72 px at 1080p, so a 12×8 grid fits next to the hand and HUD).
  Each cell is a sprite, and each stone is a sprite spanning two cells. No camera is needed.
- **Stones are rotated at runtime.** The stone pictures are vertical (20×40 art pixels) and get turned by 90° when horizontal.
- **Steam:** a `SteamService` interface, with steamworks4j behind it. The game must run without Steam for development and teaching.
- **Packaging:** `jlink` + `jpackage` per OS with a bundled JRE. Use the native Linux build on Steam Deck, not Proton.
- **Build:** Maven multi-module, GitHub Actions matrix build (Win/Linux/Mac), core unit tests run in CI.

### 6.3 Visual style with shaders

Shaders are how the game gets a **distinct look** without a large art budget. The pixel-art
sprites become materials that react to light, the board and the score. Because the stage is
640×360, shaders run per stage pixel and their effects stay pixelated. Prefer hard-edged bands
and steps over soft gradients, so the effects match the art. scratch-for-java 7.x
renders on OpenGL and ships a shader/transition extension (`Shader`, `Shaders`, `Transition`).
In M0, check its exact API: per-sprite vs. per-stage shaders, uniforms, and multiple passes.

**Look direction:** "a graveyard at night". Lamp and moon light over a plot of ground, polished bone stones,
and the board as a slightly magical, living surface. Do *not* copy Balatro's CRT/swirl look.

**Effects by layer:**

| Layer | Shader effect | Gameplay meaning |
|---|---|---|
| **Background** | Animated felt with noise, lamp light cone, vignette. The color grading shifts per hall. | Progress is visible at a glance. |
| **Room weather** | Every place has its own weather over its scene: mist and fireflies, snow, embers, dust, falling rubble, glints, smoke, royal fog. | You know where you are, and a boss feels like a visit. |
| **Boss tables** | Palette shift to the boss color, slow distortion at the screen edges, desaturated felt. | "This table is different." |
| **Stones** | Fake 3D lighting: a specular sheen follows the cursor or selection, plus a soft drop shadow. | Stones feel physical and tactile. |
| **Inlays** | Gold: moving glint. Rotten: grey-green rot in patches, dark blotches, crack pixels, rising spores. Iron: brushed metal. Ember: heat shimmer and glow. Echo: ghost double image. Wild: shifting pip colors. | Special stones can be read instantly without text. |
| **Grid cells** | Bonus: soft pulse glow. Curse: dark, oily ripple. Frost: crystal growth (animated spreading mask). Fog: scrolling noise. Dice: shimmer. Cracked: cracks that glow. Restricted: stencil outline of the allowed stone type. | Boss twists are visible and feel threatening. |
| **Open ends** | A subtle pulsing rim on playable ends. Dead ends are dimmed and greyed. | Lets you plan without counting. |
| **Scoring** | Each score step gives a flash, a short bloom, and a chromatic aberration kick on big mult. Soul fire around the chips once a play beats the line on its own (`soulfire.frag`). Crossing the score line triggers a shockwave ripple across the grid. | The combo moment is the reward. |
| **Transitions** | Stage changes use a "falling dominoes" wipe (a Transition shader with a domino mask). | A signature moment, good for the trailer. |

**Technical rules:**
- **One shader = one GLSL file** under `resources/shaders/`, with a header comment that explains every uniform.
  This makes it part of the teaching material.
- **`ShaderGalleryStage`** (debug build only) shows every effect with sliders for its uniforms.
  It helps tuning and doubles as a learning tool for scratch-for-java users.
- **Inputs to shaders are only `time`, `intensity` and data from the game state** (e.g. score progress 0–1,
  boss color). Shaders never contain game logic. This is the same core/view split as the scoring steps.
- **Settings:** effects quality Low / Medium / High, "reduce motion", "reduce flashing",
  and screen shake on/off. These are needed for accessibility and for the Steam Deck.
- **Performance budget:** 60 fps at 1280×800 on the Steam Deck at the Medium preset. Full-screen passes are
  limited to 2 per frame (background and post-effect).
- **Fallback:** if a shader fails to compile, draw the plain sprite and log the error. The game must stay playable.

---

## 7. Assets

All art is **pixel art at its real size** in `domino-game/src/main/resources/assets/`. `ART.md`
explains sizes, names, the palette and how to add pictures by hand.

| Asset | Source |
|---|---|
| Stones 0\|0 to 9\|9 in 5 themes (20×40) | Composed by `tools/build_assets.py` from two editable templates per theme |
| Grid cells, open-end and candidate markers (20×20) | Drawn by `build_assets.py`, editable PNGs |
| UI: panels, buttons, chips, slots (nine-slice) | Drawn by `build_assets.py`, editable PNGs |
| Logo | Rendered from the Jersey 10 pixel font by `build_assets.py` |
| House rule and tool icons (32×32), boss portraits (64×64) | Pixel art drawn on a grid by Codex (`art/pixel/CODEX_PIXEL_BRIEF.md`), snapped to the palette. For the release: review and touch up by hand. |
| Inlays (gold, rotten, iron…) | The stone shader |
| Felt background | The felt shader |
| Font | Jersey 10 (OFL), built into scratch-for-java |
| SFX | Kenney sounds built into scratch-for-java (CC0); the scoring sounds (scale notes, bells, fire, the total, crossing the line) synthesized by `tools/build_sfx.py` into `assets/sfx/` |
| Music (4 tracks) | Our own, composed and synthesized by `tools/build_music.py`: title, crypt (the plots), studio (Ossa, a waltz), boss. All in A minor, the key of the scoring sounds, so combos play in tune with the music; seamless loops, crossfaded per screen (`Music.java`), volume in the settings. |
| Steam capsule art, trailer | Still open: a pixel artist for the capsule (required for store visibility) |

---

## 8. Milestones

| # | Milestone | Content | Exit criterion |
|---|---|---|---|
| M0 | Setup | Maven modules, Window, stones rendered from the Kenney assets (since replaced by our own pixel art), **shader spike** (one sprite shader + one stage shader) | Stone visible and draggable; the shader API is understood |
| M1 | **Core prototype** | Grid, legal moves, hand, plays/knocks, 4 patterns, 3 cell types, one table | **It's fun** after 20 test tables. Do a paper prototype first! |
| M2 | Run loop | Halls, score lines, shop (stones, removal, patterns), save | A full 8-hall run with no specials |
| M3 | Content 1 | 15 house rules, 6 inlays, 6 tools, 4 bosses with grid twists, cell shop | Synergy builds feel distinct |
| M4 | Simulator and balancing | `domino-sim`, score curve tuning | Win rate targets per bag |
| M5 | Content to 1.0 | 40 rules, 15 tools, 10 bosses, 5 bags, stakes, collection | Content complete |
| M6 | Platform | i18n EN/DE, gamepad, Steam Deck layout, Steamworks, cloud saves | Deck Verified checklist passes |
| M7 | Polish | Juice (score animation, shake, sounds), full shader pass (6.3), shader gallery, effects settings, music, tutorial | Playtest NPS goal; 60 fps on Steam Deck |
| M8 | Steam | Store page early (wishlists!), demo for Next Fest, release | Launch |

The highest risk is **M1**. A shared board with patterns needs to be fun before
anything else gets built. Prototype it on paper with real dominoes first:
use squared paper as the 12×8 grid, mark a few bonus and curse cells, and play
one table with a target of 300 and 4 plays.

---

## 9. Open questions

1. **Title:** "Boneyard" is a working title; it needs a trademark and Steam search check.
2. **Grid size:** is 12×8 right? Smaller grids make blocking and space more important; larger grids are more relaxed.
   Should the grid size grow with the halls?
3. ~~**Art direction:** keep the Kenney cartoon style and extend it, or commission a distinct look?~~ Settled: our own pixel art, one palette (`art/pixel/palette.hex`).
4. **Matador:** base pattern for everyone, or only unlocked through rules, stones or bags (current proposal)?
5. **Repository:** open source from day one (as a reference), or publish the code at launch?
   Note: if the code is open, the paid art and music assets need a separate license.
6. **Team and timeline:** solo or team? Do you have a target release window?
7. **Price point** (the genre usually sells at €10–15).

---

*Sources of inspiration: domino variants (All Fives/Muggins, Bergen, Matador, Mexican Train),
Gambonanza (rule-changing gambits, board tiles, piece shop), Luck be a Landlord
(adjacency synergies), Slay the Spire (route choice), Balatro (score line structure only).*
