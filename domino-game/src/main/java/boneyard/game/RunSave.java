package boneyard.game;

import boneyard.core.run.RunState;
import boneyard.core.run.Shop;
import boneyard.core.run.TableReward;
import boneyard.core.run.TableState;
import java.io.IOException;
import java.io.ObjectInputFilter;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.Objects;

/** One local checkpoint. The run, table and shop are stored together so they share stone and effect instances. */
public record RunSave(Phase phase, RunState run, TableState table, Shop shop, TableReward reward, boolean tutorial,
    LocalDate daily) implements Serializable {

  public enum Phase {
    KEEPSAKE, CHOICE, TABLE, RELIC, SHOP, EVENT, WON
  }

  private static final int VERSION = 1;
  private static final ObjectInputFilter FILTER = ObjectInputFilter.Config.createFilter(
      "maxdepth=256;maxrefs=25000;maxbytes=2097152;maxarray=10000;"
          + "boneyard.core.**;boneyard.game.RunSave;boneyard.game.RunSave$Phase;"
          + "java.lang.Object;java.lang.String;java.lang.Enum;java.lang.Number;java.lang.Integer;"
          + "java.util.Random;java.util.ArrayList;java.util.ArrayDeque;java.util.EnumMap;java.util.EnumSet$SerializationProxy;"
          + "java.util.RegularEnumSet;java.util.IdentityHashMap;java.util.HashSet;java.util.Map$Entry;"
          + "java.util.Collections$SetFromMap;java.util.CollSer;java.util.ImmutableCollections$*;"
          + "java.time.Ser;java.time.LocalDate;!*");

  public RunSave {
    Objects.requireNonNull(phase);
    Objects.requireNonNull(run);
    if ((phase == Phase.TABLE) != (table != null) || (phase == Phase.SHOP) != (shop != null)
        || table != null && table.run() != run || phase != Phase.TABLE && (reward != null || tutorial)) {
      throw new IllegalArgumentException("Invalid run checkpoint");
    }
  }

  public static void save(RunState run, Phase phase) {
    new RunSave(phase, run, null, null, null, false, Session.daily).save();
  }

  public static void save(TableState table, boolean tutorial, TableReward reward) {
    new RunSave(Phase.TABLE, table.run(), table, null, reward, tutorial, Session.daily).save();
  }

  public static void save(RunState run, Shop shop) {
    new RunSave(Phase.SHOP, run, null, shop, null, false, Session.daily).save();
  }

  private static Path file() {
    return Settings.folder().resolve("run.save");
  }

  public static RunSave load() {
    try {
      return read(file());
    } catch (NoSuchFileException e) {
      return null;
    } catch (IOException | ClassNotFoundException e) {
      System.err.println("Could not load run: " + e.getMessage());
      return null;
    }
  }

  public static void clear() {
    if (!Session.profile.readOnly) {
      try {
        Files.deleteIfExists(file());
      } catch (IOException e) {
        System.err.println("Could not clear run: " + e.getMessage());
      }
    }
  }

  private void save() {
    if (!Session.profile.readOnly) {
      try {
        this.write(file());
      } catch (IOException e) {
        System.err.println("Could not save run: " + e.getMessage());
      }
    }
  }

  void write(Path path) throws IOException {
    Files.createDirectories(path.getParent());
    Path temp = Files.createTempFile(path.getParent(), "run-", ".tmp");
    try {
      try (var out = new ObjectOutputStream(Files.newOutputStream(temp))) {
        out.writeInt(VERSION);
        out.writeObject(this);
      }
      Files.move(temp, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
    } finally {
      Files.deleteIfExists(temp);
    }
  }

  static RunSave read(Path path) throws IOException, ClassNotFoundException {
    try (var in = new ObjectInputStream(Files.newInputStream(path))) {
      in.setObjectInputFilter(FILTER);
      if (in.readInt() == VERSION && in.readObject() instanceof RunSave save) {
        return save;
      }
      throw new IOException("Unknown run save format");
    }
  }
}
