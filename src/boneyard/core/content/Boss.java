package boneyard.core.content;

import boneyard.core.model.Cell;
import boneyard.core.model.CellType;
import boneyard.core.model.Grid;
import boneyard.core.model.OpenEnd;
import boneyard.core.model.PlacedStone;
import boneyard.core.model.Pos;
import boneyard.core.model.Restriction;
import boneyard.core.run.TableState;
import boneyard.core.scoring.Pattern;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The opponent of the third table of every hall. A boss does not play stones: it twists a rule
 * and reshapes the grid. Each boss is one small class in {@code boneyard.core.content.bosses}.
 *
 * <p>A boss fight has three parts, the same for every boss:
 *
 * <ul>
 *   <li><b>Moves.</b> After every play the boss changes a few cells, aimed at the open ends where
 *       the play goes on. Its next move is shown before the play ({@link #threat()}), so a boss is a
 *       puzzle, not a surprise: a stone laid on a threatened cell takes it away from the boss. A move
 *       never leaves the hand without a legal stone.
 *   <li><b>Seals.</b> {@value #SEALS} seal cells lie on the grid. A stone on a seal breaks it: a soul,
 *       and the boss skips its next move. With every seal broken the boss is beaten before the score:
 *       it moves no more and its rule is lifted for the rest of the table, and the run's relic rises a
 *       tier (or, without a relic to raise, {@value #BEATEN_SOULS} souls).
 *   <li><b>Two lines.</b> A boss table has its score line twice. Reaching it the first time
 *       empties the score (what the play scored beyond the line is lost, so one huge play cannot end
 *       the fight), the player gets one more play, and the boss rages: its moves change twice as
 *       many cells, and one more seal joins those still unbroken. Reaching the line again beats it.
 * </ul>
 */
public abstract class Boss implements Effect {

  /** The seals on the grid at the start of a boss table. */
  public static final int SEALS = 3;

  /** Seals laid on top of those left when the boss enters a new stage. */
  public static final int NEW_STAGE_SEALS = 1;

  /** @return the score lines of this boss's table: the first brings it to rage, the last beats it */
  public int lines() {
    return 2;
  }

  /** Souls for every broken seal. */
  public static final int SEAL_SOULS = 1;

  /** Souls for breaking every seal, when the relic cannot rise a tier instead. */
  public static final int BEATEN_SOULS = 3;

  /** Extra plays for the second half, so reaching the first line late is not a loss foretold. */
  public static final int SECOND_HALF_PLAYS = 1;

  /** Whether the last play reached the first line; reported by the next {@link #endTurn}. */
  private boolean phaseChange;

  private final String id;

  // ---- the fight: reset at every table start. Saves from before the fight existed hold nulls.
  private ArrayList<Pos> seals;
  private ArrayList<Pos> threat;
  private int sealsBroken;
  private boolean stunned;
  private boolean enraged;
  private boolean broken;
  private Turn lastTurn;

  /**
   * What the boss did in the last play, for the table to show.
   *
   * @param brokenSeals the seals broken by the play
   * @param beaten whether the play broke the last seal
   * @param skipped whether the boss skipped its move because a seal broke
   * @param changed the cells its move changed
   * @param enraged whether the play brought it to rage
   * @param souls the souls the broken seals brought
   * @param relicUp whether breaking every seal raised the relic a tier
   */
  public record Turn(List<Pos> brokenSeals, boolean beaten, boolean skipped, List<Pos> changed, boolean enraged,
      int souls, boolean relicUp) {

    public static final Turn NONE = new Turn(List.of(), false, false, List.of(), false, 0, false);

    public boolean isEmpty() {
      return this.brokenSeals.isEmpty() && !this.beaten && !this.skipped && this.changed.isEmpty() && !this.enraged;
    }
  }

  protected Boss(String id) {
    this.id = id;
  }

  public String id() {
    return this.id;
  }

  protected String source() {
    return "boss." + this.id;
  }

  /**
   * @return the factor of each of the two score lines of this boss's table. Scores grow fast within
   *     a table: one line at x2 was mostly won in two plays, before the boss had moved twice; two
   *     lines at x1.5 make runs as hard as one line at x3, and nearly every fight has its second half.
   */
  public double targetFactor() {
    return 1.5;
  }

  // ---- what a boss does: override these ----------------------------------------------------

  /** @return the cells a move changes before the rage; 0 for a boss without moves */
  protected int moveSize() {
    return 2;
  }

  /** @return whether a move may change this cell: by default a free, plain, unmarked one */
  protected boolean canTarget(TableState table, Pos p) {
    Cell c = table.grid().cell(p);
    return c.isFree() && c.type() == CellType.NORMAL && c.restriction() == Restriction.NONE && !c.isFogged()
        && !this.seals().contains(p);
  }

  /** Changes one cell of a move. */
  protected void change(TableState table, Pos p) {}

  /**
   * @param count the cells to change
   * @return the cells the next move will change: by default the targetable cells closest to play
   */
  protected List<Pos> plan(TableState table, int count) {
    return this.nearPlay(table, p -> this.canTarget(table, p), count);
  }

  // ---- the fight ---------------------------------------------------------------------------

  /** @return the seals not broken yet */
  public List<Pos> seals() {
    return this.seals == null ? List.of() : Collections.unmodifiableList(this.seals);
  }

  /** @return the cells the boss's next move will change */
  public List<Pos> threat() {
    return this.threat == null ? List.of() : Collections.unmodifiableList(this.threat);
  }

  public int sealsBroken() {
    return this.sealsBroken;
  }

  /** @return whether the boss skips its next move */
  public boolean isStunned() {
    return this.stunned;
  }

  public boolean isEnraged() {
    return this.enraged;
  }

  /** @return whether every seal is broken: the boss moves no more and its rule is lifted */
  public boolean isBroken() {
    return this.broken;
  }

  /** @return whether the boss moves at all */
  public boolean moves() {
    return this.moveSize() > 0;
  }

  /** @return the cells its next move changes, the rage included */
  public int nextMoveSize() {
    return this.moveSize() * (this.enraged ? 2 : 1);
  }

  public Turn lastTurn() {
    return this.lastTurn == null ? Turn.NONE : this.lastTurn;
  }

  /** The table is set up: lays the seals and plans the first move. Called by the table. */
  public void beginFight(TableState table) {
    this.seals = new ArrayList<>();
    this.sealsBroken = 0;
    this.stunned = false;
    this.enraged = false;
    this.broken = false;
    this.lastTurn = Turn.NONE;
    this.laySeals(table, SEALS);
    this.threat = new ArrayList<>(this.moves() ? this.plan(table, this.nextMoveSize()) : List.of());
  }

  /**
   * A play was scored: the stones on seals break them. Called by the table before {@link #endTurn}.
   *
   * @return whether this play broke the last seal
   */
  public boolean breakSeals(List<PlacedStone> play) {
    if (this.seals == null || this.broken) {
      return false;
    }
    List<Pos> brokenNow = new ArrayList<>();
    for (PlacedStone s : play) {
      for (Pos p : List.of(s.first(), s.second())) {
        if (this.seals.remove(p)) {
          brokenNow.add(p);
        }
      }
    }
    this.sealsBroken += brokenNow.size();
    boolean beaten = !brokenNow.isEmpty() && this.seals.isEmpty();
    if (beaten) {
      this.broken = true;
      this.threat = new ArrayList<>();
    } else if (!brokenNow.isEmpty()) {
      this.stunned = true;
    }
    this.lastTurn = new Turn(List.copyOf(brokenNow), beaten, false, List.of(), false, 0, false);
    return beaten;
  }

  /** The table paid the broken seals' reward; remembered for the table to show. */
  public void rewarded(int souls, boolean relicUp) {
    Turn t = this.lastTurn();
    this.lastTurn = new Turn(t.brokenSeals(), t.beaten(), t.skipped(), t.changed(), t.enraged(), souls, relicUp);
  }

  /**
   * The play is over and the hand refilled: the boss rages (at half the score line), then makes
   * its move (unless stunned) and plans the next one. Called by the table after the effects.
   */
  public void endTurn(TableState table) {
    Turn before = this.lastTurn();
    if (this.seals == null || this.broken || table.isOver()) {
      return;
    }
    boolean rageNow = this.phaseChange;
    this.phaseChange = false;
    boolean skipped = false;
    List<Pos> changed = List.of();
    if (this.stunned) {
      this.stunned = false;
      skipped = this.moves();
    } else {
      changed = this.apply(table);
    }
    this.threat = new ArrayList<>(this.moves() ? this.plan(table, this.nextMoveSize()) : List.of());
    this.lastTurn = new Turn(before.brokenSeals(), before.beaten(), skipped, changed, rageNow, before.souls(),
        before.relicUp());
  }

  /**
   * A score line is reached: the boss rages from now on, and one more seal joins those still
   * unbroken, so seals broken before still count (a boss beaten by its seals stays beaten).
   * Called by the table.
   */
  public void enterSecondPhase(TableState table) {
    this.enraged = true;
    this.phaseChange = true;
    if (!this.broken && this.seals != null) {
      this.laySeals(table, NEW_STAGE_SEALS);
    }
  }

  /** A pass scores nothing, so it breaks no seal; the boss moves all the same. */
  public void clearTurn() {
    this.lastTurn = Turn.NONE;
  }

  /**
   * Makes the planned move on the cells that are still free. If it would leave no stone of the
   * hand a place, it is taken back whole: a boss never blocks the table.
   */
  private List<Pos> apply(TableState table) {
    if (this.threat == null || this.threat.isEmpty()) {
      return List.of();
    }
    Grid grid = table.grid();
    boolean blockedBefore = table.isBlocked();
    Map<Pos, Object[]> saved = new HashMap<>();
    List<Pos> changed = new ArrayList<>();
    for (Pos p : this.threat) {
      Cell c = grid.cell(p);
      if (!c.isFree() || this.seals().contains(p)) {
        continue;
      }
      saved.put(p, new Object[] {c.type(), c.restriction(), c.isFogged()});
      this.change(table, p);
      changed.add(p);
    }
    if (!blockedBefore && !table.hand().isEmpty() && table.isBlocked()) {
      saved.forEach((p, old) -> {
        Cell c = grid.cell(p);
        c.setType((CellType) old[0]);
        c.setRestriction((Restriction) old[1]);
        c.setFogged((boolean) old[2]);
      });
      return List.of();
    }
    return changed;
  }

  /** @return the seals laid so far: broken or not, the ones there are to break in this fight */
  public int sealsLaid() {
    return this.sealsBroken + (this.seals == null ? 0 : this.seals.size());
  }

  /** @return the most seals the fight can have: the first ones and one more for each new stage */
  public int maxSeals() {
    return SEALS + (this.lines() - 1) * NEW_STAGE_SEALS;
  }

  /** More seals on plain free cells, at least three steps apart (from each other) where the grid allows. */
  private void laySeals(TableState table, int count) {
    Grid grid = table.grid();
    List<Pos> free = new ArrayList<>();
    for (Pos p : grid.positions()) {
      Cell c = grid.cell(p);
      if (c.isFree() && c.type() == CellType.NORMAL && c.restriction() == Restriction.NONE && !c.isFogged()) {
        free.add(p);
      }
    }
    Collections.shuffle(free, table.random());
    int want = this.seals.size() + count;
    for (int gap = 3; gap >= 0 && this.seals.size() < want; gap--) {
      final int minGap = gap;
      for (Pos p : free) {
        if (this.seals.size() < want && !this.seals.contains(p)
            && this.seals.stream().allMatch(s -> distance(s, p) >= minGap)) {
          this.seals.add(p);
        }
      }
    }
  }

  // ---- helpers for the moves ---------------------------------------------------------------

  /**
   * @return up to {@code count} cells that pass the filter, closest to the play first: steps over
   *     free cells from the open ends (from the middle of an empty grid), ties broken by the table's
   *     luck. Cells the play cannot reach come last.
   */
  protected List<Pos> nearPlay(TableState table, java.util.function.Predicate<Pos> filter, int count) {
    Map<Pos, Integer> distance = this.distances(table);
    List<Pos> candidates = new ArrayList<>();
    for (Pos p : table.grid().positions()) {
      if (filter.test(p)) {
        candidates.add(p);
      }
    }
    Collections.shuffle(candidates, table.random());
    candidates.sort(Comparator.comparingInt(p -> distance.getOrDefault(p, Integer.MAX_VALUE)));
    return new ArrayList<>(candidates.subList(0, Math.min(count, candidates.size())));
  }

  /** @return the steps from the play to every free cell it can reach (1: next to an open end) */
  protected Map<Pos, Integer> distances(TableState table) {
    Grid grid = table.grid();
    Map<Pos, Integer> distance = new HashMap<>();
    Deque<Pos> queue = new ArrayDeque<>();
    if (grid.isEmpty()) {
      double cx = (grid.width() - 1) / 2.0;
      double cy = (grid.height() - 1) / 2.0;
      for (Pos p : grid.positions()) {
        if (Math.abs(p.x() - cx) <= 1 && Math.abs(p.y() - cy) <= 1 && grid.isFree(p)) {
          distance.put(p, 1);
          queue.add(p);
        }
      }
    } else {
      for (OpenEnd end : grid.ends()) {
        for (Pos n : end.pos().neighbours()) {
          if (grid.isFree(n) && !distance.containsKey(n)) {
            distance.put(n, 1);
            queue.add(n);
          }
        }
      }
    }
    while (!queue.isEmpty()) {
      Pos p = queue.poll();
      for (Pos n : p.neighbours()) {
        if (grid.isFree(n) && !distance.containsKey(n)) {
          distance.put(n, distance.get(p) + 1);
          queue.add(n);
        }
      }
    }
    return distance;
  }

  protected static int distance(Pos a, Pos b) {
    return Math.abs(a.x() - b.x()) + Math.abs(a.y() - b.y());
  }

  @Override
  public String toString() {
    return this.id;
  }

  /** What the boss did in the last play, in a save file. Public fields: JSON. */
  public static final class TurnSaved {
    public List<Pos.Saved> brokenSeals = new ArrayList<>();
    public boolean beaten;
    public boolean skipped;
    public List<Pos.Saved> changed = new ArrayList<>();
    public boolean enraged;
    public int souls;
    public boolean relicUp;
  }

  /**
   * The boss in a save file. Public fields: the save format writes them as JSON. The fight state
   * (seals, threat, lastTurn) is null while the boss has not fought yet. {@code twist} and
   * {@code second} are the Boneyard King's own state (see his {@link #saveTo} override).
   */
  public static final class Saved {
    public String id;
    public boolean phaseChange;
    public List<Pos.Saved> seals;
    public List<Pos.Saved> threat;
    public int sealsBroken;
    public boolean stunned;
    public boolean enraged;
    public boolean broken;
    public TurnSaved lastTurn;
    public Pattern twist;
    public Pattern second;
  }

  /** @return this boss as save data */
  public final Saved save() {
    Saved saved = new Saved();
    saved.id = this.id;
    saved.phaseChange = this.phaseChange;
    saved.seals = this.seals == null ? null : this.seals.stream().map(Pos::save).toList();
    saved.threat = this.threat == null ? null : this.threat.stream().map(Pos::save).toList();
    saved.sealsBroken = this.sealsBroken;
    saved.stunned = this.stunned;
    saved.enraged = this.enraged;
    saved.broken = this.broken;
    saved.lastTurn = this.lastTurn == null ? null : saveTurn(this.lastTurn);
    this.saveTo(saved);
    return saved;
  }

  /** Rebuilds a boss from its save data; the instance comes from {@link Bosses}. */
  public static Boss restore(Saved saved) {
    Boss boss = Bosses.create(saved.id);
    boss.phaseChange = saved.phaseChange;
    boss.seals = saved.seals == null ? null : new ArrayList<>(saved.seals.stream().map(Pos::restore).toList());
    boss.threat = saved.threat == null ? null : new ArrayList<>(saved.threat.stream().map(Pos::restore).toList());
    boss.sealsBroken = saved.sealsBroken;
    boss.stunned = saved.stunned;
    boss.enraged = saved.enraged;
    boss.broken = saved.broken;
    boss.lastTurn = saved.lastTurn == null ? null : restoreTurn(saved.lastTurn);
    boss.restoreFrom(saved);
    return boss;
  }

  private static TurnSaved saveTurn(Turn turn) {
    TurnSaved saved = new TurnSaved();
    saved.brokenSeals = turn.brokenSeals().stream().map(Pos::save).toList();
    saved.beaten = turn.beaten();
    saved.skipped = turn.skipped();
    saved.changed = turn.changed().stream().map(Pos::save).toList();
    saved.enraged = turn.enraged();
    saved.souls = turn.souls();
    saved.relicUp = turn.relicUp();
    return saved;
  }

  private static Turn restoreTurn(TurnSaved saved) {
    return new Turn(saved.brokenSeals.stream().map(Pos::restore).toList(), saved.beaten, saved.skipped,
        saved.changed.stream().map(Pos::restore).toList(), saved.enraged, saved.souls, saved.relicUp);
  }

  /** Fills the boss's own state into the save data; bosses with one override this. */
  protected void saveTo(Saved saved) {}

  /** Reads the boss's own state back from the save data. */
  protected void restoreFrom(Saved saved) {}
}
