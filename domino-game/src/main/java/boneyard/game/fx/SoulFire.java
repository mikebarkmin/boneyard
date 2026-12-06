package boneyard.game.fx;

import boneyard.game.Assets;
import boneyard.game.Session;
import org.openpatch.scratch.Shader;
import org.openpatch.scratch.Sprite;

/**
 * Ghostly flames around the points x Mult chips. They catch when the play being counted is big
 * enough to beat the score line on its own, and burn higher the bigger it gets: the moment a
 * combo turns into "this is going to be huge". Painted by {@code shaders/soulfire.frag}.
 */
public final class SoulFire extends Sprite {

  private final Shader shader;
  private double heat;
  private double target;

  public SoulFire(double x, double y) {
    this.addCostume("canvas", Assets.ui("fire_canvas"));
    this.setPosition(x, y);
    this.disableHitbox();
    this.shader = this.getShaders().add("fire", Assets.SHADER_SOULFIRE);
    this.shader.set("heat", 0.0);
    this.hide();
  }

  /** @param heat 0 out, 1 the play beats the line, more: higher flames */
  public void setHeat(double heat) {
    this.target = Session.settings.quality == 0 ? 0 : Math.max(0, heat);
  }

  /** @return whether the fire burns (or is still dying down) */
  public boolean isBurning() {
    return this.heat > 0.01;
  }

  @Override
  public void run() {
    // catch fast, die down slowly
    double rate = this.target > this.heat ? 0.25 : 0.04;
    this.heat += (this.target - this.heat) * rate;
    if (this.heat < 0.01 && this.target == 0) {
      this.heat = 0;
      this.hide();
    } else {
      this.show();
    }
    this.shader.set("heat", this.heat);
  }
}
