package dev.unitgrader.grading;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class GraderTest {

  private final Grader grader = new Grader();

  @ParameterizedTest(name = "{0} {1} -> {2}, response {3}: {4}")
  @CsvSource({
    // The example scenarios from the problem statement
    "84.2,   Fahrenheit, Rankine,    543.94,  CORRECT",
    "317.33, Kelvin,     Fahrenheit, 111.554, INCORRECT",
    "25.6,   cups,       liters,     6.1,     CORRECT",
    "73.12,  gallons,    Kelvin,     19.4,    INVALID",
    "6.5,    Fahrenheit, Rankine,    dogcow,  INCORRECT",
    "136.1,  dogcow,     Celsius,    45.32,   INVALID",
  })
  void gradesTheExampleScenarios(
      String value, String from, String to, String response, Outcome expected) {
    assertEquals(expected, grader.grade(value, from, to, response).outcome());
  }

  @ParameterizedTest(name = "response {0} is {1}")
  @CsvSource({
    // 84.2 F = 543.87 R, which rounds to 543.9
    "543.85,  CORRECT",
    "543.949, CORRECT",
    "543.9,   CORRECT",
    "543.90,  CORRECT",
    "543.84,  INCORRECT",
    "543.95,  INCORRECT",
  })
  void roundsBothValuesBeforeComparing(String response, Outcome expected) {
    assertEquals(expected, grader.grade("84.2", "F", "R", response).outcome());
  }

  @Test
  void reportsTheAuthoritativeAnswerRoundedToTenths() {
    GradeResult result = grader.grade("84.2", "Fahrenheit", "Rankine", "1");
    assertEquals(Optional.of(new BigDecimal("543.9")), result.answer());
  }

  @ParameterizedTest(name = "{0} rounds to {1}")
  @CsvSource({
    "2.25,  2.3",
    "2.249, 2.2",
    "-2.25, -2.3",
    "0.05,  0.1",
    "-0.04, 0.0",
    "10,    10.0",
  })
  void roundsHalvesAwayFromZero(String value, String expected) {
    assertEquals(new BigDecimal(expected), Grader.roundToTenths(new BigDecimal(value)));
  }

  @ParameterizedTest
  @CsvSource({"abc", "''", "'   '", "NaN", "Infinity", "'12,3'"})
  void nonNumericInputValueIsInvalid(String value) {
    assertEquals(Outcome.INVALID, grader.grade(value, "celsius", "kelvin", "1").outcome());
  }

  @Test
  void missingInputValueIsInvalid() {
    assertEquals(Outcome.INVALID, grader.grade(null, "celsius", "kelvin", "1").outcome());
  }

  @ParameterizedTest
  @CsvSource({"dogcow", "''", "NaN", "Infinity", "'12,3'"})
  void nonNumericResponseIsIncorrect(String response) {
    GradeResult result = grader.grade("1", "celsius", "kelvin", response);
    assertEquals(Outcome.INCORRECT, result.outcome());
    assertTrue(result.answer().isPresent(), "a valid question still has an answer");
  }

  @Test
  void missingResponseIsIncorrect() {
    assertEquals(Outcome.INCORRECT, grader.grade("1", "celsius", "kelvin", null).outcome());
  }

  @ParameterizedTest(name = "{0} -> {1} is invalid")
  @CsvSource({"gallons, kelvin", "kelvin, gallons", "celsius, dogcow", "'', cups"})
  void badUnitsAreInvalid(String from, String to) {
    GradeResult result = grader.grade("1", from, to, "1");
    assertEquals(Outcome.INVALID, result.outcome());
    assertTrue(result.answer().isEmpty(), "an invalid question has no answer");
  }

  @Test
  void anInvalidQuestionTakesPrecedenceOverABadResponse() {
    assertEquals(Outcome.INVALID, grader.grade("1", "gallons", "kelvin", "dogcow").outcome());
  }

  @ParameterizedTest
  @CsvSource({"1e2", "' 2.5 '", "-3", "+4", "0.000"})
  void acceptsCommonNumberFormats(String text) {
    assertTrue(Grader.parseNumber(text).isPresent());
  }

  @Test
  void explainsWhyAQuestionIsInvalid() {
    assertEquals("unknown unit of measure: 'dogcow'",
        grader.grade("136.1", "dogcow", "Celsius", "45.32").reason());
  }
}
