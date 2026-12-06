package boneyard.game.steam;

/**
 * Everything the game needs from Steam. The game always runs without Steam (for development,
 * for teaching, for DRM-free builds); a Steamworks implementation can be plugged in by the
 * release build, e.g. with steamworks4j, without touching the rest of the code.
 */
public interface SteamService {

  /** Unlocks an achievement (ids are the API names set up in Steamworks). */
  void unlock(String achievementId);

  /** Lets Steam do its work; called once per frame. */
  void tick();

  /** @return whether a Steam client is connected */
  boolean isAvailable();

  /** @return a service that does nothing */
  static SteamService none() {
    return new SteamService() {
      @Override
      public void unlock(String achievementId) {}

      @Override
      public void tick() {}

      @Override
      public boolean isAvailable() {
        return false;
      }
    };
  }

  /**
   * Tries to load a Steamworks implementation by name (class {@code boneyard.steam.Steamworks}
   * in an optional jar). Without it the game runs on {@link #none()}.
   */
  static SteamService load() {
    try {
      Class<?> type = Class.forName("boneyard.steam.Steamworks");
      return (SteamService) type.getDeclaredConstructor().newInstance();
    } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
      return none();
    }
  }
}
