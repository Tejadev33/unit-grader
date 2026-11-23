package dev.unitgrader.conversion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class UnitConverterTest {

  @ParameterizedTest(name = "{0} {1} = {3} {2}")
  @CsvSource({
    // Temperature reference points
    "0,      CELSIUS,    FAHRENHEIT,   32",
    "100,    CELSIUS,    FAHRENHEIT,   212",
    "-40,    CELSIUS,    FAHRENHEIT,   -40",
    "0,      CELSIUS,    KELVIN,       273.15",
    "0,      CELSIUS,    RANKINE,      491.67",
    "0,      KELVIN,     RANKINE,      0",
    "32,     FAHRENHEIT, KELVIN,       273.15",
    "212,    FAHRENHEIT, CELSIUS,      100",
    "491.67, RANKINE,    CELSIUS,      0",
    // Volume reference points (US customary, exact by definition)
    "1,      GALLONS,    CUPS,         16",
    "1,      CUPS,       TABLESPOONS,  16",
    "1,      GALLONS,    CUBIC_INCHES, 231",
    "1,      CUBIC_FEET, CUBIC_INCHES, 1728",
    "1,      GALLONS,    LITERS,       3.785411784",
    "1,      CUBIC_FEET, LITERS,       28.316846592",
    "1,      CUPS,       LITERS,       0.2365882365",
  })
  void convertsKnownValuesExactly(String value, Unit from, Unit to, String expected) {
    BigDecimal actual = UnitConverter.convert(new BigDecimal(value), from, to);
    assertEquals(0, new BigDecimal(expected).compareTo(actual),
        () -> "expected " + expected + " but was " + actual);
  }

  @Test
  void everyUnitRoundTripsWithinItsCategory() {
    BigDecimal value = new BigDecimal("123.456");
    for (Unit from : Unit.values()) {
      for (Unit to : Unit.values()) {
        if (from.category() != to.category()) {
          continue;
        }
        BigDecimal back = UnitConverter.convert(UnitConverter.convert(value, from, to), to, from);
        assertEquals("123.456", back.setScale(3, java.math.RoundingMode.HALF_UP).toPlainString(),
            () -> from + " -> " + to + " -> " + from);
      }
    }
  }

  @Test
  void rejectsConversionBetweenCategories() {
    IncompatibleUnitsException e = assertThrows(IncompatibleUnitsException.class,
        () -> UnitConverter.convert(BigDecimal.ONE, Unit.GALLONS, Unit.KELVIN));
    assertEquals("cannot convert volume (gallons) to temperature (kelvin)", e.getMessage());
  }
}
