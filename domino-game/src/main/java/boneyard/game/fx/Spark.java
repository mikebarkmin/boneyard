package boneyard.game.fx;

import boneyard.game.Assets;
import org.openpatch.scratch.Color;
import org.openpatch.scratch.Layer;
import org.openpatch.scratch.Sprite;

/** One glowing particle: flies out, falls a little and fades. */
public class Spark extends Sprite {

  private double vx;
  private double vy;
  private double life;
  private final double maxLife;

  public Spark(double x, double y, Color color, java.util.Random random) {
    this.addCostume("spark", Assets.ui("spark"));
    this.setPosition(x, y);
    this.setLayer(Layer.FOREGROUND);
    this.setTint(color);
    this.disableHitbox();
    double angle = random.nextDouble() * Math.PI * 2;
    double speed = 0.7 + random.nextDouble() * 2.3;
    this.vx = Math.cos(angle) * speed;
    this.vy = Math.sin(angle) * speed + 0.7;
    this.maxLife = 0.5 + random.nextDouble() * 0.5;
    this.life = this.maxLife;
    this.setSize(random.nextDouble() < 0.5 ? 100 : 200);
  }

  @Override
  public void run() {
    this.changePosition(this.vx, this.vy);
    this.vx *= 0.96;
    this.vy = this.vy * 0.96 - 0.08;
    this.life -= 1 / 60.0;
    this.setTransparency(100 * (1 - this.life / this.maxLife));
    if (this.life <= 0) {
      this.remove();
    }
  }
}
