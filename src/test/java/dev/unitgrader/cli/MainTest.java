package dev.unitgrader.cli;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class MainTest {

  private static final String WORKSHEET = """
      input_value,input_unit,target_unit,student_response
      84.2,Fahrenheit,Rankine,543.94
      73.12,gallons,Kelvin,19.4
      6.5,Fahrenheit,Rankine,dogcow
      """;

  private final ByteArrayOutputStream out = new ByteArrayOutputStream();
  private final ByteArrayOutputStream err = new ByteArrayOutputStream();

  private int runWithInput(String stdin, String... args) {
    Main main = new Main(
        new ByteArrayInputStream(stdin.getBytes(StandardCharsets.UTF_8)),
        new PrintStream(out, true, StandardCharsets.UTF_8),
        new PrintStream(err, true, StandardCharsets.UTF_8));
    return main.run(args);
  }

  private int run(String... args) {
    return runWithInput("", args);
  }

  private String out() {
    return out.toString(StandardCharsets.UTF_8).replace("\r\n", "\n");
  }

  private String err() {
    return err.toString(StandardCharsets.UTF_8);
  }

  private static Path tempFile(String content) throws IOException {
    Path file = Files.createTempFile("worksheet", ".csv");
    file.toFile().deleteOnExit();
    Files.writeString(file, content, StandardCharsets.UTF_8);
    return file;
  }

  @Test
  void gradesASingleQuestion() {
    assertEquals(Main.OK, run("grade", "84.2", "Fahrenheit", "Rankine", "543.94"));
    assertEquals("correct\n", out());
  }

  @Test
  void showsTheAnswerAndReasonOnRequest() {
    run("grade", "317.33", "Kelvin", "Fahrenheit", "111.554", "--show-answer");
    assertEquals(
        "incorrect\nanswer: 111.5\nreason: response does not match the answer\n", out());
  }

  @Test
  void gradesAWorksheetFile() throws IOException {
    Path worksheet = tempFile(WORKSHEET);

    assertEquals(Main.OK, run("batch", worksheet.toString()));

    assertEquals("""
        input_value,input_unit,target_unit,student_response,result,answer
        84.2,Fahrenheit,Rankine,543.94,correct,543.9
        73.12,gallons,Kelvin,19.4,invalid,
        6.5,Fahrenheit,Rankine,dogcow,incorrect,466.2
        """, out());
    assertTrue(err().contains("graded 3 question(s): 1 correct, 1 incorrect, 1 invalid"), err());
  }

  @Test
  void writesResultsToAFile() throws IOException {
    Path worksheet = tempFile(WORKSHEET);
    Path results = tempFile("");

    assertEquals(Main.OK, run("batch", worksheet.toString(), "--output", results.toString()));

    assertEquals("", out());
    assertTrue(Files.readString(results).contains("84.2,Fahrenheit,Rankine,543.94,correct,543.9"));
  }

  @Test
  void readsAWorksheetFromStandardInput() {
    assertEquals(Main.OK, runWithInput(WORKSHEET, "batch", "-"));
    assertTrue(out().contains(",correct,543.9"), out());
  }

  @Test
  void acceptsColumnsInAnyOrderWithAnExcelByteOrderMark() throws IOException {
    Path worksheet = tempFile("﻿Student_Response,Target_Unit,Input_Unit,Input_Value\n"
        + "6.1,liters,cups,25.6\n");

    assertEquals(Main.OK, run("batch", worksheet.toString()));
    assertTrue(out().contains("25.6,cups,liters,6.1,correct,6.1"), out());
  }

  @Test
  void reportsMissingColumns() throws IOException {
    Path worksheet = tempFile("value,unit\n1,celsius\n");

    assertEquals(Main.USAGE_ERROR, run("batch", worksheet.toString()));
    assertTrue(err().contains("missing column(s): input_value"), err());
  }

  @Test
  void reportsAMissingFile() {
    assertEquals(Main.USAGE_ERROR, run("batch", "no-such-file.csv"));
    assertTrue(err().contains("file not found: no-such-file.csv"), err());
  }

  @Test
  void listsSupportedUnits() {
    assertEquals(Main.OK, run("units"));
    assertTrue(out().contains("temperature:"));
    assertTrue(out().contains("cubic-feet"));
  }

  @Test
  void rejectsWrongNumberOfGradeArguments() {
    assertEquals(Main.USAGE_ERROR, run("grade", "84.2", "Fahrenheit"));
    assertTrue(err().contains("grade needs exactly 4 values"), err());
  }

  @Test
  void rejectsUnknownCommands() {
    assertEquals(Main.USAGE_ERROR, run("convert"));
    assertTrue(err().contains("unknown command: convert"), err());
  }

  @Test
  void printsUsageWithNoArguments() {
    assertEquals(Main.USAGE_ERROR, run());
    assertTrue(err().contains("Usage:"));
  }

  @Test
  void printsHelp() {
    assertEquals(Main.OK, run("--help"));
    assertTrue(out().contains("Usage:"));
  }
}
