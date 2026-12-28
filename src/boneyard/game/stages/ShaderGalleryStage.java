package boneyard.game.stages;

import boneyard.core.model.Cell;
import boneyard.core.model.CellType;
import boneyard.core.model.Inlay;
import boneyard.core.model.Pos;
import boneyard.core.model.Stone;
import boneyard.game.Style;
import boneyard.game.ui.Label;
import boneyard.game.ui.UiButton;
import boneyard.game.view.BoardStyle;
import boneyard.game.view.CellSprite;
import boneyard.game.view.StoneSprite;
import org.openpatch.scratch.KeyCode;

/**
 * A debug page (F12, then G on the title screen) that shows every shader at once: all inlays on
 * stones and all cell types. Handy for tuning and for learning how the shaders look.
 */
public class ShaderGalleryStage extends BaseStage {

  public ShaderGalleryStage() {
    super();
    this.add(new Label("Shader gallery", 0, 160, Style.TEXT_BIG, Style.BRASS_LIGHT));
    Inlay[] inlays = Inlay.values();
    for (int i = 0; i < inlays.length; i++) {
      Stone stone = new Stone(i, i % 7, (i * 3) % 10);
      stone.setInlay(inlays[i]);
      StoneSprite sprite = new StoneSprite(stone, "bone");
      double x = (i - (inlays.length - 1) / 2.0) * 72;
      sprite.jumpTo(x, 90);
      sprite.onClick(sprite::glow);
      this.add(sprite);
      this.add(new Label(inlays[i].name(), x, 54, Style.TEXT, Style.BONE));
    }
    CellType[] types = CellType.values();
    for (int i = 0; i <= types.length; i++) {
      double x = (i - types.length / 2.0) * 52;
      double y = i % 2 == 0 ? 0 : -50;
      CellSprite cell = new CellSprite(new Pos(i, 0), x, y, BoardStyle.YARD, 1);
      Cell model = new Cell();
      if (i < types.length) {
        model.setType(types[i]);
      } else {
        model.setFogged(true);
      }
      cell.update(model);
      cell.setHot(i % 4 == 0);
      this.add(cell);
      String name = i < types.length ? types[i].name() : "FOG";
      this.add(new Label(name.length() > 7 ? name.substring(0, 7) : name, x, y - 18, Style.TEXT, Style.BONE));
    }
    this.add(new UiButton("Shockwave", -130, -140, 110, 22, "button_blue", () -> this.fx.shockwave(0, 0)));
    this.add(new UiButton("Flash", 0, -140, 110, 22, "button_blue", () -> {
      this.fx.flash(1);
      this.fx.aberration(1);
      this.fx.shake(12);
    }));
    this.add(new UiButton("Back", 130, -140, 110, 22, () -> this.go(TitleStage::new)));
  }

  @Override
  public void whenKeyPressed(KeyCode key) {
    if (key == KeyCode.ESCAPE) {
      this.go(TitleStage::new);
    }
  }
}
