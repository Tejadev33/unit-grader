package dev.unitgrader.cli;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class CsvTest {

  @Test
  void splitsPlainFields() {
    assertEquals(List.of("84.2", "Fahrenheit", "Rankine", "543.94"),
        Csv.parseLine("84.2,Fahrenheit,Rankine,543.94"));
  }

  @Test
  void keepsEmptyFields() {
    assertEquals(List.of("1", "", "cups", ""), Csv.parseLine("1,,cups,"));
  }

  @Test
  void handlesQuotedFieldsWithCommasAndQuotes() {
    assertEquals(List.of("cubic inches", "a,b", "say \"hi\""),
        Csv.parseLine("\"cubic inches\",\"a,b\",\"say \"\"hi\"\"\""));
  }

  @Test
  void quotesFieldsOnlyWhenNeeded() {
    assertEquals("plain,\"a,b\",\"say \"\"hi\"\"\"",
        Csv.formatLine(List.of("plain", "a,b", "say \"hi\"")));
  }
}
