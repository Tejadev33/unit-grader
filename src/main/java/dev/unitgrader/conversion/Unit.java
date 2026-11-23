package dev.unitgrader.conversion;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.List;
import java.util.function.UnaryOperator;

/**
 * Supported units of measure.
 *
 * <p>Every unit converts to and from one base unit per category: Rankine for temperature and
 * liters for volume. Conversions use {@link BigDecimal} with constants that are exact by
 * definition. {@code toBase} only adds and multiplies, so it is always exact; {@code fromBase}
 * performs at most one division, rounded to 34 significant digits. That guarantees floating-point
 * error can never push an answer across a tenths rounding boundary.
 *
 * <p>Rankine (rather than Kelvin) is the temperature base because Kelvin, Celsius and Fahrenheit
 * all reach it without division.
 */
public enum Unit {
  KELVIN(Category.TEMPERATURE, "kelvin", List.of("k"),
      k -> k.multiply(Defs.NINE_FIFTHS),
      r -> divide(r, Defs.NINE_FIFTHS)),
  CELSIUS(Category.TEMPERATURE, "celsius", List.of("c", "centigrade"),
      c -> c.add(Defs.CELSIUS_TO_KELVIN).multiply(Defs.NINE_FIFTHS),
      r -> divide(r, Defs.NINE_FIFTHS).subtract(Defs.CELSIUS_TO_KELVIN)),
  FAHRENHEIT(Category.TEMPERATURE, "fahrenheit", List.of("f"),
      f -> f.add(Defs.FAHRENHEIT_TO_RANKINE),
      r -> r.subtract(Defs.FAHRENHEIT_TO_RANKINE)),
  RANKINE(Category.TEMPERATURE, "rankine", List.of("r"),
      UnaryOperator.identity(),
      UnaryOperator.identity()),

  LITERS("liters", List.of("liter", "litres", "litre", "l"), BigDecimal.ONE),
  TABLESPOONS("tablespoons", List.of("tablespoon", "tbsp", "tbs"), Defs.LITERS_PER_TABLESPOON),
  CUBIC_INCHES("cubic-inches", List.of("cubic-inch", "in3", "cu in"), Defs.LITERS_PER_CUBIC_INCH),
  CUPS("cups", List.of("cup"), Defs.LITERS_PER_CUP),
  CUBIC_FEET("cubic-feet", List.of("cubic-foot", "ft3", "cu ft"), Defs.LITERS_PER_CUBIC_FOOT),
  GALLONS("gallons", List.of("gallon", "gal"), Defs.LITERS_PER_GALLON);

  /** Precision for the single division a conversion may need (34 significant digits). */
  private static final MathContext DIVISION_PRECISION = MathContext.DECIMAL128;

  private final Category category;
  private final String displayName;
  private final List<String> aliases;
  private final UnaryOperator<BigDecimal> toBase;
  private final UnaryOperator<BigDecimal> fromBase;

  Unit(Category category, String displayName, List<String> aliases,
      UnaryOperator<BigDecimal> toBase, UnaryOperator<BigDecimal> fromBase) {
    this.category = category;
    this.displayName = displayName;
    this.aliases = aliases;
    this.toBase = toBase;
    this.fromBase = fromBase;
  }

  /** A volume unit that is a fixed number of liters. */
  Unit(String displayName, List<String> aliases, BigDecimal litersPerUnit) {
    this(Category.VOLUME, displayName, aliases,
        value -> value.multiply(litersPerUnit),
        liters -> divide(liters, litersPerUnit));
  }

  public Category category() {
    return category;
  }

  /** Name shown to teachers, e.g. {@code "cubic-inches"}. */
  public String displayName() {
    return displayName;
  }

  /** Alternative names accepted on input, e.g. {@code "tbsp"}. */
  public List<String> aliases() {
    return aliases;
  }

  BigDecimal toBase(BigDecimal value) {
    return toBase.apply(value);
  }

  BigDecimal fromBase(BigDecimal value) {
    return fromBase.apply(value);
  }

  private static BigDecimal divide(BigDecimal dividend, BigDecimal divisor) {
    return dividend.divide(divisor, DIVISION_PRECISION);
  }

  /**
   * Exact definitional constants. Kept in a holder class because enum constants are created before
   * the enum's own static fields are initialized.
   */
  private static final class Defs {
    // Temperature
    static final BigDecimal NINE_FIFTHS = new BigDecimal("1.8");
    static final BigDecimal CELSIUS_TO_KELVIN = new BigDecimal("273.15");
    static final BigDecimal FAHRENHEIT_TO_RANKINE = new BigDecimal("459.67");

    // Volume, US customary units
    /** One cubic inch is (2.54 cm)^3. */
    static final BigDecimal LITERS_PER_CUBIC_INCH = new BigDecimal("0.016387064");
    /** One US liquid gallon is 231 cubic inches. */
    static final BigDecimal LITERS_PER_GALLON =
        LITERS_PER_CUBIC_INCH.multiply(BigDecimal.valueOf(231));
    /** One US customary cup is 1/16 gallon (exact: 0.2365882365). */
    static final BigDecimal LITERS_PER_CUP = LITERS_PER_GALLON.divide(BigDecimal.valueOf(16));
    /** One tablespoon is 1/16 cup (exact: 0.01478676478125). */
    static final BigDecimal LITERS_PER_TABLESPOON = LITERS_PER_CUP.divide(BigDecimal.valueOf(16));
    /** One cubic foot is 12^3 = 1728 cubic inches. */
    static final BigDecimal LITERS_PER_CUBIC_FOOT =
        LITERS_PER_CUBIC_INCH.multiply(BigDecimal.valueOf(1728));

    private Defs() {}
  }
}
