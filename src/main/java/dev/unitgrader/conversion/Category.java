package dev.unitgrader.conversion;

/** The kind of quantity a unit measures. Only units of the same category can be converted. */
public enum Category {
  TEMPERATURE,
  VOLUME;

  /** Lower-case name for messages, e.g. {@code "temperature"}. */
  public String label() {
    return name().toLowerCase(java.util.Locale.ROOT);
  }
}
