package boneyard.core;

import static org.junit.jupiter.api.Assertions.assertTrue;

import boneyard.core.scoring.Pattern;
import boneyard.core.scoring.PatternDetector;
import boneyard.core.scoring.PatternExamples;
import org.junit.jupiter.api.Test;

class PatternExamplesTest {

  @Test
  void everyExampleScoresItsPattern() {
    for (Pattern p : Pattern.values()) {
      PatternExamples.Example e = PatternExamples.of(p);
      assertTrue(PatternDetector.detect(e.grid(), e.play(), false, e.handEmpty()).contains(p),
          "the example of " + p + " must score it, it scores "
              + PatternDetector.detect(e.grid(), e.play(), false, e.handEmpty()));
    }
  }
}
