package boneyard.core.scoring;

import java.util.List;
import java.util.Set;

/**
 * The outcome of scoring one play.
 *
 * @param total the score of the play: points x Mult, rounded
 * @param points the final points
 * @param mult the final Mult
 * @param souls amount earned during the play
 * @param triggered the patterns that triggered
 * @param steps every step, in order, for the animation
 */
public record ScoreResult(long total, double points, double mult, int souls, Set<Pattern> triggered,
    List<ScoreStep> steps) {}
