package boneyard.game;

import boneyard.core.run.Restore;
import boneyard.core.run.RunState;
import boneyard.core.run.SaveIds;
import boneyard.core.run.Shop;
import boneyard.core.run.TableReward;
import boneyard.core.run.TableState;
import java.io.IOException;
import java.nio.file.Files;
import java.time.LocalDate;
import org.openpatch.scratch.save.SaveData;

/**
 * One local checkpoint. The run, table and shop are stored together as JSON save data, so a save
 * stays readable across versions and works in Codebude's browser runtime. Reading shares what the
 * save shares: a stone in the bag and on the grid is one object, and so is a held offer in the run
 * and on the shop's counter.
 */
public final class RunSave {

  public enum Phase {
    KEEPSAKE, CHOICE, TABLE, RELIC, SHOP, EVENT, WON
  }

  /** The save file's content. Public fields: SaveData writes them as JSON. */
  public static class Data {
    public Phase phase;
    public RunState.Saved run;
    /** The table being played, only in {@link Phase#TABLE}. */
    public TableState.Saved table;
    /** The open shop, only in {@link Phase#SHOP}. */
    public Shop.Saved shop;
    /** What the finished table gave, once it is paid. */
    public TableReward.Saved reward;
    public boolean tutorial;
    /** The daily dig's date (ISO), or null for an ordinary run. */
    public String daily;
  }

  private static SaveData<Data> saves() {
    // fresh on every call: tests point the system property scratch4j.saveDataRoot at a temp folder
    return new SaveData<>("boneyard.game", "run", Data.class);
  }

  private final Phase phase;
  private final RunState run;
  private final TableState table;
  private final Shop shop;
  private final TableReward reward;
  private final boolean tutorial;
  private final LocalDate daily;

  private RunSave(Data data) {
    if (data.phase == null || data.run == null
        || (data.phase == Phase.TABLE) != (data.table != null) || (data.phase == Phase.SHOP) != (data.shop != null)
        || data.phase != Phase.TABLE && (data.reward != null || data.tutorial)) {
      throw new IllegalArgumentException("Invalid run checkpoint");
    }
    Restore restore = new Restore();
    this.run = RunState.restore(data.run, restore);
    this.table = data.table == null ? null : TableState.restore(data.table, this.run, restore);
    this.shop = data.shop == null ? null : Shop.restore(data.shop, this.run, restore);
    if (this.table != null && this.table.run() != this.run) {
      throw new IllegalArgumentException("Invalid run checkpoint");
    }
    this.reward = data.reward == null ? null : TableReward.restore(data.reward);
    this.tutorial = data.tutorial;
    this.daily = data.daily == null ? null : parseDate(data.daily);
    this.phase = data.phase;
  }

  /**
   * Parses an ISO date (yyyy-mm-dd). Codebude's browser runtime has no {@link LocalDate#parse},
   * but it has {@link LocalDate#of}.
   */
  private static LocalDate parseDate(String iso) {
    String[] parts = iso.split("-");
    return LocalDate.of(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]), Integer.parseInt(parts[2]));
  }

  private static Data toData(Phase phase, RunState run, TableState table, Shop shop, TableReward reward,
      boolean tutorial, LocalDate daily) {
    SaveIds ids = new SaveIds();
    Data data = new Data();
    data.phase = phase;
    data.run = run.save(ids);
    data.table = table == null ? null : table.save();
    data.shop = shop == null ? null : shop.save(ids);
    data.reward = reward == null ? null : reward.save();
    data.tutorial = tutorial;
    data.daily = daily == null ? null : daily.toString();
    return data;
  }

  public static void save(RunState run, Phase phase) {
    store(toData(phase, run, null, null, null, false, Session.daily));
  }

  public static void save(TableState table, boolean tutorial, TableReward reward) {
    store(toData(Phase.TABLE, table.run(), table, null, reward, tutorial, Session.daily));
  }

  public static void save(RunState run, Shop shop) {
    store(toData(Phase.SHOP, run, null, shop, null, false, Session.daily));
  }

  private static void store(Data data) {
    if (Session.profile.readOnly) {
      return;
    }
    try {
      saves().save(data);
    } catch (IOException e) {
      System.err.println("Could not save run: " + e.getMessage());
    }
  }

  /** @return the checkpoint of an earlier game, or null */
  public static RunSave load() {
    if (!Files.exists(saves().path())) {
      return null;
    }
    try {
      Data data = saves().loadOrDefault(Data::new);
      return data.run == null ? null : new RunSave(data);
    } catch (IOException | RuntimeException e) {
      System.err.println("Could not load run: " + e.getMessage());
      return null;
    }
  }

  /** Forgets the checkpoint: the run ended, or a new one began. */
  public static void clear() {
    if (!Session.profile.readOnly) {
      try {
        Files.deleteIfExists(saves().path());
      } catch (IOException e) {
        System.err.println("Could not clear run: " + e.getMessage());
      }
    }
  }

  public Phase phase() {
    return this.phase;
  }

  public RunState run() {
    return this.run;
  }

  public TableState table() {
    return this.table;
  }

  public Shop shop() {
    return this.shop;
  }

  public TableReward reward() {
    return this.reward;
  }

  public boolean tutorial() {
    return this.tutorial;
  }

  public LocalDate daily() {
    return this.daily;
  }
}
