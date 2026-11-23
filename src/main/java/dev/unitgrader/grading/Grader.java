package dev.unitgrader.grading;

import dev.unitgrader.conversion.IncompatibleUnitsException;
import dev.unitgrader.conversion.Unit;
import dev.unitgrader.conversion.UnitConverter;
import dev.unitgrader.conversion.UnitParser;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Optional;

/**
 * Grades a student's unit-conversion answer.
 *
 * <p>Inputs are taken as text, exactly as a teacher types them, so that the rules for what counts
 * as "invalid" versus "incorrect" live here and not in each user interface.
 */
public final class Grader {

  /**
   * Rounds to the tenths place with halves rounded away from zero, the method taught in school
   * (2.25 becomes 2.3 and -2.25 becomes -2.3). Banker's rounding (HALF_EVEN) would turn 2.25 into
   * 2.2 and mark some correct answers wrong.
   */
  static BigDecimal roundToTenths(BigDecimal value) {
    return value.setScale(1, RoundingMode.HALF_UP);
  }

  /**
   * Grades one question.
   *
   * <ul>
   *   <li>{@code invalid}: the input value is not a number, a unit is unknown, or the units
   *       measure different things (e.g. gallons to Kelvin). This takes precedence because the
   *       problem lies with the question, not the student.
   *   <li>{@code incorrect}: the question is valid but the response is wrong, including a
   *       response that is not a number (e.g. "dogcow").
   *   <li>{@code correct}: the response and authoritative answer are equal once both are rounded
   *       to the tenths place.
   * </ul>
   */
  public GradeResult grade(
      String inputValue, String inputUnit, String targetUnit, String studentResponse) {

    Optional<BigDecimal> value = parseNumber(inputValue);
    if (value.isEmpty()) {
      return GradeResult.invalid("input value is not a number: " + describe(inputValue));
    }
    Optional<Unit> from = UnitParser.parse(inputUnit);
    if (from.isEmpty()) {
      return GradeResult.invalid("unknown unit of measure: " + describe(inputUnit));
    }
    Optional<Unit> to = UnitParser.parse(targetUnit);
    if (to.isEmpty()) {
      return GradeResult.invalid("unknown unit of measure: " + describe(targetUnit));
    }

    BigDecimal answer;
    try {
      answer = roundToTenths(UnitConverter.convert(value.get(), from.get(), to.get()));
    } catch (IncompatibleUnitsException e) {
      return GradeResult.invalid(e.getMessage());
    }

    Optional<BigDecimal> response = parseNumber(studentResponse);
    if (response.isEmpty()) {
      return GradeResult.graded(Outcome.INCORRECT,
          "student response is not a number: " + describe(studentResponse), answer);
    }
    // compareTo, not equals: equals treats 543.9 and 543.90 as different values.
    if (roundToTenths(response.get()).compareTo(answer) == 0) {
      return GradeResult.graded(Outcome.CORRECT, "response matches the answer", answer);
    }
    return GradeResult.graded(Outcome.INCORRECT, "response does not match the answer", answer);
  }

  /**
   * Parses plain decimals and scientific notation (e.g. "1e2"). Rejects blanks, words, and
   * comma decimal separators. {@link BigDecimal} has no NaN or infinity, so those are rejected too.
   */
  static Optional<BigDecimal> parseNumber(String text) {
    if (text == null || text.isBlank()) {
      return Optional.empty();
    }
    try {
      return Optional.of(new BigDecimal(text.strip()));
    } catch (NumberFormatException e) {
      return Optional.empty();
    }
  }

  private static String describe(String text) {
    return text == null ? "(missing)" : "'" + text + "'";
  }
}
