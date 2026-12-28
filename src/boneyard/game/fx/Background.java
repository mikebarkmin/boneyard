package boneyard.game.fx;

import boneyard.game.Assets;
import boneyard.game.Session;
import boneyard.game.Style;
import boneyard.game.view.BoardStyle;
import org.openpatch.scratch.Color;
import org.openpatch.scratch.Layer;
import org.openpatch.scratch.Shader;
import org.openpatch.scratch.Sprite;

/**
 * The full-screen background: the scene of a {@link BoardStyle} (a 320 x 180 picture shown at
 * 2x), lit and given weather by the room shader. Without a scene picture the shader draws felt.
 * Its uniforms are the room's mood: the lamp, the weather, a tint, a pulse.
 */
public class Background extends Sprite {

  private final Shader shader;
  private double pulse;
  private double tintAmount;
  private double targetTint;

  /** The graveyard, the home of every screen that is not a boss table. */
  public Background() {
    this.addCostume("felt", Assets.ui("screen"));
    this.setLayer(Layer.BACKGROUND);
    this.disableHitbox();
    this.shader = this.getShaders().add("room", Assets.SHADER_ROOM);
    this.shader.set("lampPos", 0.5, 0.42);
    this.shader.set("roomTint", new Color(255, 255, 255));
    this.shader.set("tintAmount", 0.0);
    this.shader.set("quality", (double) Session.settings.quality);
    if (Session.settings.quality == 0) {
      this.getShaders().reset();
    }
    this.setStyle(BoardStyle.YARD);
  }

  /** Moves to another place: its scene, weather and tint. */
  public void setStyle(BoardStyle style) {
    String scene = style.background();
    if (scene != null) {
      this.addCostume(style.id(), scene);
      this.switchCostume(style.id());
    } else {
      this.switchCostume("felt");
    }
    this.setWidth(Style.WIDTH);
    this.setHeight(Style.HEIGHT);
    this.shader.set("useArt", scene != null ? 1.0 : 0.0);
    this.shader.set("weather", style.weather());
    this.setMood(style.tint(), style.tintAmount());
  }

  /** Shifts the room towards a colour. */
  public void setMood(Color color, double amount) {
    this.shader.set("roomTint", color);
    this.targetTint = amount;
  }

  public void pulse(double amount) {
    if (!Session.settings.reduceFlashing) {
      this.pulse = Math.max(this.pulse, amount);
    }
  }

  @Override
  public void run() {
    this.pulse *= 0.92;
    this.tintAmount += (this.targetTint - this.tintAmount) * 0.03;
    this.shader.set("pulse", this.pulse);
    this.shader.set("tintAmount", this.tintAmount);
  }
}
