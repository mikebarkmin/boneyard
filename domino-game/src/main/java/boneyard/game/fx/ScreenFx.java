package boneyard.game.fx;

import boneyard.game.Assets;
import boneyard.game.Session;
import boneyard.game.Style;
import java.util.Random;
import org.openpatch.scratch.Color;
import org.openpatch.scratch.Shader;
import org.openpatch.scratch.Stage;

/**
 * Effects over the whole board: a stage shader for the shockwave, colour split and flash, the
 * camera for screen shake, and bursts of sparks. Every effect respects the accessibility settings.
 */
public final class ScreenFx {

  private final Stage stage;
  private final Shader post;
  private final Random random = new Random();
  private double shock = -1;
  private double aberration;
  private double flash;
  private double shake;

  public ScreenFx(Stage stage) {
    this.stage = stage;
    if (Session.settings.quality >= 1) {
      this.post = stage.getShaders().add("post", Assets.SHADER_POST);
      this.post.set("shock", 0.0);
      this.post.set("aberration", 0.0);
      this.post.set("flash", 0.0);
      this.post.set("shockCenter", 0.5, 0.5);
      this.post.set("relicAura", 0.0);
      this.post.set("relicTint", new Color(255, 255, 255));
      this.post.set("relicMotif", 0);
    } else {
      this.post = null;
    }
  }

  /**
   * The aura of a boss relic: a glow along the screen's edges in the boss's colour, with its
   * weather drifting through it. Null clears it. Calmer with reduced motion or flashing.
   */
  public void relicAura(boneyard.game.view.BoardStyle boss) {
    if (this.post == null) {
      return;
    }
    if (boss == null) {
      this.post.set("relicAura", 0.0);
      return;
    }
    this.post.set("relicTint", boss.tint());
    this.post.set("relicMotif", boss.weather());
    this.post.set("relicAura", Session.settings.reduceFlashing || Session.settings.reduceMotion ? 0.5 : 1.0);
  }

  /** A ring that runs out from a point of the stage (stage coordinates). */
  public void shockwave(double x, double y) {
    if (this.post == null || Session.settings.reduceMotion) {
      return;
    }
    this.shock = 0.001;
    this.post.set("shockCenter", (x + Style.WIDTH / 2.0) / Style.WIDTH, (Style.HEIGHT / 2.0 - y) / Style.HEIGHT);
  }

  public void aberration(double amount) {
    if (this.post != null) {
      this.aberration = Math.max(this.aberration, Session.settings.reduceFlashing ? amount * 0.3 : amount);
    }
  }

  public void flash(double amount) {
    if (this.post != null && !Session.settings.reduceFlashing) {
      this.flash = Math.max(this.flash, amount);
    }
  }

  public void shake(double amount) {
    if (Session.settings.screenShake && !Session.settings.reduceMotion) {
      this.shake = Math.max(this.shake, amount / 3);
    }
  }

  public void sparks(double x, double y, Color color, int count) {
    int n = Session.settings.quality == 0 ? count / 3 : Session.settings.quality == 1 ? count / 2 : count;
    for (int i = 0; i < n; i++) {
      this.stage.add(new Spark(x, y, color, this.random));
    }
  }

  /** Call once per tick. */
  public void update() {
    if (this.post != null) {
      if (this.shock >= 0) {
        this.shock += 1 / 60.0 / 0.9;
        if (this.shock >= 1) {
          this.shock = -1;
        }
      }
      this.aberration *= 0.9;
      this.flash *= 0.88;
      this.post.set("shock", Math.max(0, this.shock));
      this.post.set("aberration", this.aberration);
      this.post.set("flash", this.flash);
    }
    if (this.shake > 0.2) {
      // whole stage pixels: pixel art must not land between pixels
      this.stage.getCamera().setPosition(Math.round((this.random.nextDouble() - 0.5) * this.shake),
          Math.round((this.random.nextDouble() - 0.5) * this.shake));
      this.shake *= 0.85;
    } else if (this.shake > 0) {
      this.shake = 0;
      this.stage.getCamera().setPosition(0, 0);
    }
  }
}
