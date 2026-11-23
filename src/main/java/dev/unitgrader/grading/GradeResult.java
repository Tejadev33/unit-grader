package dev.unitgrader.grading;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;

/**
 * The outcome for one question, why it was given, and the authoritative answer rounded to tenths
 * (absent when the question is invalid and so has no answer).
 */
public record GradeResult(Outcome outcome, String reason, Optional<BigDecimal> answer) {

  public GradeResult {
    Objects.requireNonNull(outcome, "outcome");
    Objects.requireNonNull(reason, "reason");
    Objects.requireNonNull(answer, "answer");
  }

  static GradeResult invalid(String reason) {
    return new GradeResult(Outcome.INVALID, reason, Optional.empty());
  }

  static GradeResult graded(Outcome outcome, String reason, BigDecimal answer) {
    return new GradeResult(outcome, reason, Optional.of(answer));
  }
}
