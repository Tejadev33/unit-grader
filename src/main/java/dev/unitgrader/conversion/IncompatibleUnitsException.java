package dev.unitgrader.conversion;

/** Thrown when asked to convert between units that measure different things. */
public final class IncompatibleUnitsException extends IllegalArgumentException {

  private static final long serialVersionUID = 1L;

  public IncompatibleUnitsException(Unit from, Unit to) {
    super(String.format("cannot convert %s (%s) to %s (%s)",
        from.category().label(), from.displayName(), to.category().label(), to.displayName()));
  }
}
