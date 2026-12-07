package boneyard.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import boneyard.core.content.HouseRules;
import boneyard.core.model.Pos;
import boneyard.core.run.TableState;
import boneyard.core.run.Tutorial;
import boneyard.core.scoring.ScoreStep;
import java.util.List;
import org.junit.jupiter.api.Test;

class PlaystyleCharmsTest {

  @Test
  void aLiveBranchAndATwoStonePlayCanScoreTogether() {
    var run = Tutorial.run();
    run.addRule(HouseRules.create("forked_path"));
    run.addRule(HouseRules.create("mourning_bell"));
    var table = Tutorial.table(run);

    stage(table, 4, new Pos(5, 3), new Pos(6, 3));
    assertEquals(1.3, steps(table, "forked_path").getFirst().multTimes(), 1e-9);
    assertEquals(List.of(), steps(table, "mourning_bell"));

    stage(table, 1, new Pos(2, 3), new Pos(1, 3));
    assertEquals(1.3, steps(table, "forked_path").getFirst().multTimes(), 1e-9);
    assertEquals(1.65, steps(table, "mourning_bell").getFirst().multTimes(), 1e-9);
    assertEquals(table.preview().total(), table.play().total());
  }

  @Test
  void aBlankHalfAddsPointsBeforeBlankWallIsEstablished() {
    var run = Tutorial.run();
    run.addRule(HouseRules.create("blank_sigil").withTier(2));
    var table = Tutorial.table(run);
    stage(table, 3, new Pos(5, 3), new Pos(6, 3));

    ScoreStep sigil = steps(table, "blank_sigil").getFirst();
    assertEquals(18, sigil.points());
    assertEquals(0, table.pending().getFirst().valueAt(sigil.at()));
    assertEquals(1, sigil.multTimes());
  }

  private static void stage(TableState table, int handIndex, Pos first, Pos second) {
    var stone = table.hand().get(handIndex);
    table.stage(table.legalMoves(stone).stream()
        .filter(move -> move.first().equals(first) && move.second().equals(second))
        .min(java.util.Comparator.comparing(move -> move.join().isBroken()))
        .orElseThrow());
  }

  private static List<ScoreStep> steps(TableState table, String id) {
    return table.preview().steps().stream().filter(step -> step.source().equals("rule." + id)).toList();
  }
}
