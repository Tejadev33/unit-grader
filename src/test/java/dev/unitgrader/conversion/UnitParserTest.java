package dev.unitgrader.conversion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class UnitParserTest {

  @ParameterizedTest(name = "''{0}'' is {1}")
  @CsvSource(delimiter = '|', value = {
    "Fahrenheit         | FAHRENHEIT",
    "'  FAHRENHEIT  '   | FAHRENHEIT",
    "°F                 | FAHRENHEIT",
    "degrees Celsius    | CELSIUS",
    "K                  | KELVIN",
    "Rankine            | RANKINE",
    "cubic-inches       | CUBIC_INCHES",
    "Cubic Inches       | CUBIC_INCHES",
    "cubic_feet         | CUBIC_FEET",
    "TBSP               | TABLESPOONS",
    "litres             | LITERS",
    "gal                | GALLONS",
    "cup                | CUPS",
  })
  void acceptsCommonSpellings(String text, Unit expected) {
    assertEquals(Optional.of(expected), UnitParser.parse(text));
  }

  @ParameterizedTest
  @CsvSource({"dogcow", "meters", "kelvins please", "''"})
  void rejectsUnknownNames(String text) {
    assertTrue(UnitParser.parse(text).isEmpty());
  }

  @Test
  void rejectsMissingName() {
    assertTrue(UnitParser.parse(null).isEmpty());
  }

  @Test
  void everyDisplayNameAndAliasResolvesToItsUnit() {
    for (Unit unit : Unit.values()) {
      assertEquals(Optional.of(unit), UnitParser.parse(unit.displayName()));
      for (String alias : unit.aliases()) {
        assertEquals(Optional.of(unit), UnitParser.parse(alias), alias);
      }
    }
  }
}
