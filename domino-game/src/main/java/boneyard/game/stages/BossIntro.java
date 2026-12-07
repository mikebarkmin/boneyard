package boneyard.game.stages;

import boneyard.core.content.Boss;
import boneyard.game.Assets;
import boneyard.game.I18n;
import boneyard.game.Names;
import boneyard.game.Session;
import boneyard.game.Sfx;
import boneyard.game.Style;
import boneyard.game.fx.ScreenFx;
import boneyard.game.ui.Label;
import java.util.ArrayList;
import java.util.List;
import org.openpatch.scratch.Color;
import org.openpatch.scratch.Layer;
import org.openpatch.scratch.Sprite;
import org.openpatch.scratch.Stage;
import org.openpatch.scratch.TextAlign;
import org.openpatch.scratch.Text;

/**
 * The entrance of a boss: the board darkens, a band in the boss's colour opens across the middle,
 * its portrait slides in from the left and its name from the right, landing with a thud; its twist
 * is read out below. After a few seconds, or at a click or key, everything slides away again and
 * the table can be played. With reduced motion nothing slides: it just appears and goes.
 */
final class BossIntro {

  /** Ticks (60 a second) for each part: opening, sliding in, holding, leaving. */
  private static final int OPEN = 12;
  private static final int SLIDE = 22;
  private static final int HOLD = 170;
  private static final int LEAVE = 18;
  private static final double PORTRAIT_X = -200;
  private static final double TEXT_X = 90;
  /** Tall enough for a three-line twist and the tribute line under it. */
  private static final double BAND_H = 184;

  private final Stage stage;
  private final ScreenFx fx;
  private final boolean still = Session.settings.reduceMotion;
  private final Sprite veil = new Sprite();
  private final Sprite band = new Sprite();
  private final Sprite edgeTop = new Sprite();
  private final Sprite edgeBottom = new Sprite();
  private final Sprite portrait = new Sprite();
  private final Label kicker;
  private final Label name;
  private final Label twist;
  /** "Takes its tribute twice: 2 × 1,350". */
  private final Label tribute;
  private final List<Sprite> sprites = new ArrayList<>();
  private final List<Text> texts = new ArrayList<>();
  private int tick;
  private int hold = HOLD;
  private boolean running = true;

  BossIntro(Stage stage, ScreenFx fx, Boss boss, Color color, int hall, long target) {
    this.stage = stage;
    this.fx = fx;
    this.veil.addCostume("white", Assets.ui("white"));
    this.veil.setWidth(Style.WIDTH);
    this.veil.setHeight(Style.HEIGHT);
    this.veil.setTint(new Color(0, 0, 0));
    this.band.addCostume("white", Assets.ui("white"));
    this.band.setWidth(Style.WIDTH);
    this.band.setTint(new Color(color.getRed() * 0.25, color.getGreen() * 0.12, color.getBlue() * 0.2));
    for (Sprite edge : List.of(this.edgeTop, this.edgeBottom)) {
      edge.addCostume("white", Assets.ui("white"));
      edge.setWidth(Style.WIDTH);
      edge.setHeight(2);
      edge.setTint(color);
    }
    this.portrait.addCostume("boss", Assets.boss(boss.id()));
    this.portrait.setSize(200);
    for (Sprite s : List.of(this.veil, this.band, this.edgeTop, this.edgeBottom, this.portrait)) {
      s.disableHitbox();
      s.setLayer(Layer.UI);
      this.sprites.add(s);
      stage.add(s);
    }
    this.kicker = new Label(I18n.t("boss.intro", hall), TEXT_X, 40, Style.TEXT, Style.BRASS_LIGHT).withShadow();
    this.name = new Label(Names.boss(boss), TEXT_X, 12, Style.TEXT_HUGE, color).withShadow().fitWidth(380);
    this.twist = new Label(Names.bossDesc(boss), TEXT_X, -24, Style.TEXT, Style.BONE, TextAlign.CENTER, 410)
        .withShadow();
    this.tribute = new Label(I18n.t("boss.intro.tribute." + boss.lines(), boss.lines(), Style.number(target)), TEXT_X, -84,
        Style.TEXT, Style.BRASS_LIGHT).withShadow();
    for (Label l : List.of(this.kicker, this.name, this.twist, this.tribute)) {
      l.onLayer(Layer.UI);
      this.texts.add(l);
      stage.add(l);
    }
    this.place(0);
  }

  /** For the tour: the intro stays until skipped. */
  void holdForTour() {
    this.hold = Integer.MAX_VALUE / 2;
  }

  boolean isRunning() {
    return this.running;
  }

  /** A click or key: go straight to leaving. */
  void skip() {
    if (this.tick < OPEN + SLIDE + this.hold) {
      this.tick = OPEN + SLIDE + this.hold;
    }
  }

  void update() {
    if (!this.running) {
      return;
    }
    this.tick++;
    if (this.tick == OPEN + SLIDE) {
      // the name lands
      Sfx.play(this.stage, Sfx.WALL, 100);
      Sfx.play(this.stage, Sfx.BELL, 70);
      this.fx.shake(10);
      this.fx.shockwave(TEXT_X, 12);
      this.fx.aberration(0.6);
    }
    if (this.tick >= OPEN + SLIDE + this.hold + LEAVE) {
      this.end();
      return;
    }
    this.place(this.tick);
  }

  /** Puts everything where it is at this tick. */
  private void place(int t) {
    double open = ease(t / (double) OPEN);
    double in = ease((t - OPEN) / (double) SLIDE);
    double out = ease((t - OPEN - SLIDE - this.hold) / (double) LEAVE);
    if (this.still) {
      open = t > 0 ? 1 : 0;
      in = t >= OPEN ? 1 : 0;
    }
    double shown = open * (1 - out);
    // transparency: 0 is opaque, 100 invisible
    this.veil.setTransparency(100 - 55 * shown);
    double h = Math.max(2, Math.round(BAND_H * shown / 2) * 2);
    this.band.setHeight(h);
    this.band.setTransparency(100 - 92 * Math.min(1, shown * 1.5));
    this.band.setPosition(0, 0);
    this.edgeTop.setPosition(0, Math.round(h / 2) + 1);
    this.edgeBottom.setPosition(0, -Math.round(h / 2) - 1);
    this.edgeTop.setTransparency(100 - 100 * shown);
    this.edgeBottom.setTransparency(100 - 100 * shown);
    double slideIn = this.still ? 0 : 1 - in;
    double slideOut = this.still ? 0 : out;
    this.portrait.setPosition(Math.round(PORTRAIT_X - 420 * slideIn - 420 * slideOut), 0);
    this.portrait.setTransparency(this.still ? 100 - 100 * in * (1 - out) : t < OPEN ? 100 : 0);
    double tx = Math.round(TEXT_X + 460 * slideIn + 460 * slideOut);
    this.name.setPosition(tx, 18);
    this.kicker.setPosition(tx, 50);
    this.twist.setPosition(tx, -16);
    this.tribute.setPosition(tx, -80);
    boolean visible = in > 0 && !(this.still && out >= 1);
    for (Text text : this.texts) {
      if (visible) {
        text.show();
      } else {
        text.hide();
      }
    }
  }

  private void end() {
    this.running = false;
    for (Sprite s : this.sprites) {
      s.remove();
    }
    for (Text t : this.texts) {
      t.remove();
    }
  }

  private static double ease(double x) {
    double c = Math.max(0, Math.min(1, x));
    return 1 - (1 - c) * (1 - c) * (1 - c);
  }
}
