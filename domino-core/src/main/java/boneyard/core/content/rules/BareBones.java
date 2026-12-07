package boneyard.core.content.rules;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;
import boneyard.core.model.Inlay;
import boneyard.core.model.PlacedStone;
import boneyard.core.scoring.ScoreContext;

/** The plain bag's engine, Reliquary's opposite: grows by every plain stone placed. (tier I to IV: see {@link GrowingCharm}) */
public final class BareBones extends GrowingCharm {

  public BareBones() {
    super("bare_bones", Rarity.UNCOMMON, 0.04);
  }

  @Override
  protected int units(ScoreContext ctx) {
    return (int) ctx.stones().stream().filter(p -> p.placement().stone().inlay() == Inlay.NONE).count();
  }
}
