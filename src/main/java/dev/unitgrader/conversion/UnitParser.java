package dev.unitgrader.conversion;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Looks up units by the names teachers are likely to type.
 *
 * <p>Matching ignores case, extra spaces, hyphens, underscores, degree signs and a leading
 * "degree(s)", so {@code "°F"}, {@code "degrees Fahrenheit"} and {@code "FAHRENHEIT"} all match.
 */
public final class UnitParser {

  private static final Pattern SEPARATORS = Pattern.compile("[\\s_\\-]+");
  private static final Pattern DEGREES_PREFIX = Pattern.compile("^degrees? ");
  private static final Map<String, Unit> BY_NAME = buildLookup();

  private UnitParser() {}

  /** Returns the unit matching {@code text}, or empty if none does. */
  public static Optional<Unit> parse(String text) {
    if (text == null) {
      return Optional.empty();
    }
    return Optional.ofNullable(BY_NAME.get(normalize(text)));
  }

  static String normalize(String text) {
    String cleaned = text.strip().toLowerCase(Locale.ROOT).replace('°', ' ');
    cleaned = SEPARATORS.matcher(cleaned).replaceAll(" ").strip();
    return DEGREES_PREFIX.matcher(cleaned).replaceFirst("");
  }

  private static Map<String, Unit> buildLookup() {
    Map<String, Unit> lookup = new HashMap<>();
    for (Unit unit : Unit.values()) {
      Stream.concat(Stream.of(unit.displayName()), unit.aliases().stream())
          .map(UnitParser::normalize)
          .forEach(name -> {
            Unit previous = lookup.put(name, unit);
            if (previous != null && previous != unit) {
              throw new IllegalStateException("Unit name '" + name + "' is ambiguous");
            }
          });
    }
    return Map.copyOf(lookup);
  }
}
