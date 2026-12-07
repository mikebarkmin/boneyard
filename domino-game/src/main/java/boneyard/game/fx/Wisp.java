package boneyard.game.fx;

import boneyard.game.Assets;
import org.openpatch.scratch.Color;
import org.openpatch.scratch.Layer;
import org.openpatch.scratch.Sprite;

/**
 * A will-o'-the-wisp: a faint soul light that rises slowly out of the grass, sways, glows up and
 * fades away. It lives in the background layer, behind every stone and button.
 */
public class Wisp extends Sprite {

  private final double baseX;
  private final double vy;
  private final double sway;
  private final double phase;
  private final double maxLife;
  private double life;

  public Wisp(double x, double y, Color color, java.util.Random random) {
    this.addCostume("spark", Assets.ui("spark"));
    this.setLayer(Layer.BACKGROUND);
    this.setTint(color);
    this.disableHitbox();
    this.baseX = x;
    this.vy = 0.12 + random.nextDouble() * 0.18;
    this.sway = 3 + random.nextDouble() * 5;
    this.phase = random.nextDouble() * Math.PI * 2;
    this.maxLife = 4 + random.nextDouble() * 3;
    this.life = this.maxLife;
    this.setSize(random.nextDouble() < 0.7 ? 100 : 200);
    this.setPosition(x, y);
    this.setTransparency(100);
  }

  @Override
  public void run() {
    this.life -= 1 / 60.0;
    if (this.life <= 0) {
      this.remove();
      return;
    }
    double age = 1 - this.life / this.maxLife;          // 0 .. 1
    double x = this.baseX + Math.sin(this.phase + age * Math.PI * 3) * this.sway;
    this.setPosition(Math.round(x), this.getY() + this.vy);
    // fades in over the first fifth, glows, fades out over the last half; never quite solid
    double alpha = Math.min(1, age * 5) * Math.min(1, (1 - age) * 2);
    this.setTransparency(100 - 75 * alpha);
  }
}
