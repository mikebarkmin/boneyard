package boneyard.core.content.rules;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;
import boneyard.core.scoring.Pattern;
import boneyard.core.scoring.ScoreContext;

/** The Bergen build's engine: grows every time Bergen, Double Bergen or Lock scores. (tier I to IV: see {@link GrowingCharm}) */
public final class Mourners extends GrowingCharm {

  public Mourners() {
    super("mourners", Rarity.UNCOMMON, 0.2);
  }

  @Override
  protected int units(ScoreContext ctx) {
    return (int) ctx.triggered().stream()
        .filter(p -> p == Pattern.BERGEN || p == Pattern.DOUBLE_BERGEN || p == Pattern.LOCK).count();
  }
}
