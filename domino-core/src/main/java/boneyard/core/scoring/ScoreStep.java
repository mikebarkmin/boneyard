package boneyard.core.scoring;

import boneyard.core.model.Pos;

/**
 * One visible step of a score calculation. The game shows the steps one after another, with a
 * popup at {@code at} and a sound, which is where most of the "juice" of a play comes from.
 *
 * @param source what caused it: "pattern.FIVES", "stone", "cell.BONUS", "inlay.GOLD",
 *     "rule.muggins", "boss.frost", "mod.rich" ...
 * @param points points added
 * @param multAdd Mult added
 * @param multTimes Mult multiplied by (1 for none)
 * @param souls amount earned
 * @param at the cell it happened on, or null
 * @param pointsAfter the points after this step
 * @param multAfter the Mult after this step
 */
public record ScoreStep(String source, double points, double multAdd, double multTimes, int souls, Pos at,
    double pointsAfter, double multAfter) {}
