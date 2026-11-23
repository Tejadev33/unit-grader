package dev.unitgrader.cli;

import dev.unitgrader.conversion.Category;
import dev.unitgrader.conversion.Unit;
import dev.unitgrader.grading.GradeResult;
import dev.unitgrader.grading.Grader;
import dev.unitgrader.grading.Outcome;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintStream;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Command-line entry point for teachers. */
public final class Main {

  static final int OK = 0;
  static final int USAGE_ERROR = 2;

  private static final String USAGE = """
      Usage:
        unit-grader grade <value> <from-unit> <to-unit> <student-response> [--show-answer]
        unit-grader batch <worksheet.csv | -> [--output <results.csv>]
        unit-grader units
        unit-grader --help | --version

      Commands:
        grade   Grade one question. Prints correct, incorrect, or invalid.
        batch   Grade a CSV with columns input_value, input_unit, target_unit,
                student_response. Use - to read from standard input.
        units   List the supported units of measure.

      Quote unit names that contain spaces, e.g. "cubic inches".
      """;

  private final InputStream in;
  private final PrintStream out;
  private final PrintStream err;

  Main(InputStream in, PrintStream out, PrintStream err) {
    this.in = in;
    this.out = out;
    this.err = err;
  }

  public static void main(String[] args) {
    System.exit(new Main(System.in, System.out, System.err).run(args));
  }

  /** Runs the command and returns the process exit code. */
  int run(String... args) {
    if (args.length == 0) {
      err.print(USAGE);
      return USAGE_ERROR;
    }
    List<String> rest = Arrays.asList(args).subList(1, args.length);
    return switch (args[0]) {
      case "grade" -> grade(rest);
      case "batch" -> batch(rest);
      case "units" -> units();
      case "-h", "--help", "help" -> {
        out.print(USAGE);
        yield OK;
      }
      case "--version" -> {
        out.println("unit-grader " + version());
        yield OK;
      }
      default -> usageError("unknown command: " + args[0]);
    };
  }

  private int grade(List<String> args) {
    List<String> positional = new ArrayList<>(args);
    boolean showAnswer = positional.remove("--show-answer");
    if (positional.size() != 4) {
      return usageError("grade needs exactly 4 values: <value> <from-unit> <to-unit> <response>");
    }
    GradeResult result = new Grader()
        .grade(positional.get(0), positional.get(1), positional.get(2), positional.get(3));
    out.println(result.outcome());
    if (showAnswer) {
      result.answer().ifPresent(answer -> out.println("answer: " + answer.toPlainString()));
      out.println("reason: " + result.reason());
    }
    return OK;
  }

  private int batch(List<String> args) {
    String source = null;
    String target = null;
    for (int i = 0; i < args.size(); i++) {
      String arg = args.get(i);
      if (arg.equals("-o") || arg.equals("--output")) {
        if (++i >= args.size()) {
          return usageError(arg + " needs a file name");
        }
        target = args.get(i);
      } else if (source == null) {
        source = arg;
      } else {
        return usageError("unexpected argument: " + arg);
      }
    }
    if (source == null) {
      return usageError("batch needs a CSV file, or - for standard input");
    }

    try (BufferedReader reader = openInput(source);
        PrintWriter writer = openOutput(target)) {
      Map<Outcome, Integer> totals = new BatchGrader(new Grader()).grade(reader, writer);
      int count = totals.values().stream().mapToInt(Integer::intValue).sum();
      String summary = totals.entrySet().stream()
          .map(entry -> entry.getValue() + " " + entry.getKey())
          .collect(Collectors.joining(", "));
      err.printf("graded %d question(s): %s%n", count, summary);
      return OK;
    } catch (NoSuchFileException e) {
      err.println("error: file not found: " + e.getFile());
    } catch (IOException e) {
      err.println("error: " + e.getMessage());
    } catch (IllegalArgumentException e) {
      err.println("error: " + e.getMessage());
    }
    return USAGE_ERROR;
  }

  private int units() {
    for (Category category : Category.values()) {
      out.println(category.label() + ":");
      for (Unit unit : Unit.values()) {
        if (unit.category() == category) {
          out.printf("  %-14s also: %s%n", unit.displayName(), String.join(", ", unit.aliases()));
        }
      }
    }
    return OK;
  }

  private BufferedReader openInput(String source) throws IOException {
    if (source.equals("-")) {
      return new BufferedReader(
          new InputStreamReader(new NonClosingInput(in), StandardCharsets.UTF_8));
    }
    return Files.newBufferedReader(Path.of(source), StandardCharsets.UTF_8);
  }

  private PrintWriter openOutput(String target) throws IOException {
    if (target == null) {
      // Don't let closing the writer close System.out.
      return new PrintWriter(
          new OutputStreamWriter(new NonClosingStream(out), StandardCharsets.UTF_8));
    }
    return new PrintWriter(Files.newBufferedWriter(Path.of(target), StandardCharsets.UTF_8));
  }

  private int usageError(String message) {
    err.println("error: " + message);
    err.print(USAGE);
    return USAGE_ERROR;
  }

  private static String version() {
    String version = Main.class.getPackage().getImplementationVersion();
    return version == null ? "dev" : version;
  }

  /** Wraps standard input so that closing the reader leaves it open. */
  private static final class NonClosingInput extends java.io.FilterInputStream {
    NonClosingInput(InputStream delegate) {
      super(delegate);
    }

    @Override
    public void close() {
      // Standard input belongs to the caller.
    }
  }

  /** Wraps a stream so that closing the wrapper only flushes it. */
  private static final class NonClosingStream extends java.io.FilterOutputStream {
    NonClosingStream(java.io.OutputStream delegate) {
      super(delegate);
    }

    @Override
    public void write(byte[] bytes, int offset, int length) throws IOException {
      out.write(bytes, offset, length);
    }

    @Override
    public void close() throws IOException {
      flush();
    }
  }
}
