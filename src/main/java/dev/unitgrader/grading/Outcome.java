package dev.unitgrader.grading;

import java.util.Locale;

/** The result of grading one worksheet question. */
public enum Outcome {
  /** The response matches the authoritative answer once both are rounded to tenths. */
  CORRECT,
  /** The question is valid, but the response is wrong or is not a number. */
  INCORRECT,
  /** The question itself cannot be answered (bad input value, unknown or mismatched units). */
  INVALID;

  @Override
  public String toString() {
    return name().toLowerCase(Locale.ROOT);
  }
}
