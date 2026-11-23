package dev.unitgrader.cli;

import dev.unitgrader.grading.GradeResult;
import dev.unitgrader.grading.Grader;
import dev.unitgrader.grading.Outcome;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Grades every row of a worksheet CSV and writes the rows back with {@code result} and {@code
 * answer} columns added, so the output opens directly in a spreadsheet.
 */
final class BatchGrader {

  static final List<String> INPUT_COLUMNS =
      List.of("input_value", "input_unit", "target_unit", "student_response");
  static final List<String> OUTPUT_COLUMNS = withResultColumns(INPUT_COLUMNS);

  private static final char BYTE_ORDER_MARK = '﻿';

  private final Grader grader;

  BatchGrader(Grader grader) {
    this.grader = grader;
  }

  /**
   * Grades all rows from {@code input}, writing results to {@code output}.
   *
   * @return how many rows received each outcome
   * @throws IllegalArgumentException if the header is missing a required column
   */
  Map<Outcome, Integer> grade(BufferedReader input, PrintWriter output) throws IOException {
    int[] columnIndex = readHeader(input.readLine());
    output.println(Csv.formatLine(OUTPUT_COLUMNS));

    Map<Outcome, Integer> totals = new EnumMap<>(Outcome.class);
    for (Outcome outcome : Outcome.values()) {
      totals.put(outcome, 0);
    }
    String line;
    while ((line = input.readLine()) != null) {
      if (line.isBlank()) {
        continue;
      }
      List<String> fields = Csv.parseLine(line);
      List<String> values = new ArrayList<>(INPUT_COLUMNS.size());
      for (int index : columnIndex) {
        values.add(index < fields.size() ? fields.get(index).strip() : "");
      }
      GradeResult result =
          grader.grade(values.get(0), values.get(1), values.get(2), values.get(3));
      totals.merge(result.outcome(), 1, Integer::sum);

      List<String> row = new ArrayList<>(values);
      row.add(result.outcome().toString());
      row.add(result.answer().map(java.math.BigDecimal::toPlainString).orElse(""));
      output.println(Csv.formatLine(row));
    }
    output.flush();
    return totals;
  }

  /** Maps each required column to its position, allowing any order, case and extra columns. */
  private static int[] readHeader(String headerLine) {
    if (headerLine == null) {
      throw new IllegalArgumentException("CSV file is empty; expected a header row with: "
          + String.join(", ", INPUT_COLUMNS));
    }
    if (!headerLine.isEmpty() && headerLine.charAt(0) == BYTE_ORDER_MARK) {
      headerLine = headerLine.substring(1); // Excel adds this to UTF-8 exports
    }
    List<String> header = Csv.parseLine(headerLine).stream()
        .map(name -> name.strip().toLowerCase(Locale.ROOT))
        .toList();

    int[] indexes = new int[INPUT_COLUMNS.size()];
    List<String> missing = new ArrayList<>();
    for (int i = 0; i < INPUT_COLUMNS.size(); i++) {
      indexes[i] = header.indexOf(INPUT_COLUMNS.get(i));
      if (indexes[i] < 0) {
        missing.add(INPUT_COLUMNS.get(i));
      }
    }
    if (!missing.isEmpty()) {
      throw new IllegalArgumentException("CSV is missing column(s): " + String.join(", ", missing));
    }
    return indexes;
  }

  private static List<String> withResultColumns(List<String> columns) {
    List<String> all = new ArrayList<>(columns);
    all.add("result");
    all.add("answer");
    return List.copyOf(all);
  }
}
