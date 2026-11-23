package dev.unitgrader.conversion;

import java.math.BigDecimal;
import java.util.Objects;

/** Converts values between units of the same category. */
public final class UnitConverter {

  private UnitConverter() {}

  /**
   * Converts {@code value} from one unit to another.
   *
   * @throws IncompatibleUnitsException if the units measure different things
   */
  public static BigDecimal convert(BigDecimal value, Unit from, Unit to) {
    Objects.requireNonNull(value, "value");
    Objects.requireNonNull(from, "from");
    Objects.requireNonNull(to, "to");
    if (from.category() != to.category()) {
      throw new IncompatibleUnitsException(from, to);
    }
    return to.fromBase(from.toBase(value));
  }
}
