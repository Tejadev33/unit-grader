# unit-grader

[![CI](https://github.com/Tejadev33/unit-grader/actions/workflows/ci.yml/badge.svg)](https://github.com/Tejadev33/unit-grader/actions/workflows/ci.yml)

A command-line tool that helps science teachers grade unit-conversion worksheets.
A teacher enters a question (value, input unit, target unit) and the student's
answer, and the tool reports whether the answer is **correct**, **incorrect**, or
**invalid**. It grades one question at a time, or a whole class's worksheets from
a CSV file.

Supported conversions:

- **Temperature:** Kelvin, Celsius, Fahrenheit, Rankine
- **Volume:** liters, tablespoons, cubic-inches, cups, cubic-feet, gallons

## Install

Requires **Java 17 or newer** (`java -version` to check). If you don't have it,
install the free [Eclipse Temurin](https://adoptium.net/) JDK. The program has no
runtime dependencies beyond Java.

### Download a release (recommended for teachers)

Every merge to `main` publishes a new release. Download `unit-grader.jar` from the
repository's **Releases** page, then run it with `java -jar`:

```bash
java -jar unit-grader.jar grade 84.2 Fahrenheit Rankine 543.94
```

Optionally add a shortcut so you can type `unit-grader` instead.

macOS / Linux (add to `~/.bashrc` or `~/.zshrc`):

```bash
alias unit-grader='java -jar /path/to/unit-grader.jar'
```

Windows (PowerShell): open your profile with `notepad $PROFILE` (choose **Yes** if
asked to create it), add this line, save, and open a new terminal:

```powershell
function unit-grader { if ($MyInvocation.ExpectingInput) { $input | java -jar C:\path\to\unit-grader.jar @args } else { java -jar C:\path\to\unit-grader.jar @args } }
```

The `ExpectingInput` check forwards piped data (for example
`cat worksheet.csv | unit-grader batch -`) to the program; a plain
`function unit-grader { java -jar ... @args }` would silently drop it.

### Build from source

Requires Java 17+ and Maven 3.9+.

```bash
git clone <repository-url>
cd unit-grader
mvn verify                      # compiles, runs all tests, builds the jar
java -jar target/unit-grader.jar --help
```

## Usage

The examples below assume the `unit-grader` shortcut; otherwise use
`java -jar unit-grader.jar` (or `java -jar target\unit-grader.jar` after building
from source on Windows).

### Grade one question

```bash
unit-grader grade 84.2 Fahrenheit Rankine 543.94
# correct
```

Add `--show-answer` to see the authoritative answer and the reason:

```bash
unit-grader grade 317.33 Kelvin Fahrenheit 111.554 --show-answer
# incorrect
# answer: 111.5
# reason: response does not match the answer
```

Quote unit names that contain spaces, e.g. `"cubic inches"`.

### Grade a whole worksheet

Create a CSV file with these four columns, in any order (see
[`examples/worksheet.csv`](examples/worksheet.csv)). A spreadsheet saved as CSV works:

```csv
input_value,input_unit,target_unit,student_response
84.2,Fahrenheit,Rankine,543.94
25.6,cups,liters,6.1
73.12,gallons,Kelvin,19.4
```

Then run:

```bash
unit-grader batch examples/worksheet.csv                    # print results
unit-grader batch examples/worksheet.csv -o results.csv     # save to a file
cat examples/worksheet.csv | unit-grader batch -            # read from standard input
```

The output is the same CSV with `result` and `answer` columns added, so it opens
directly in a spreadsheet:

```csv
input_value,input_unit,target_unit,student_response,result,answer
84.2,Fahrenheit,Rankine,543.94,correct,543.9
25.6,cups,liters,6.1,correct,6.1
73.12,gallons,Kelvin,19.4,invalid,
```

A summary such as `graded 3 question(s): 2 correct, 0 incorrect, 1 invalid` is
printed to standard error, so it never ends up inside the results file.

### List supported units

```bash
unit-grader units
```

Unit names are forgiving: case, extra spaces, hyphens, underscores, degree signs
and common abbreviations all work (`F`, `°F`, `degrees Fahrenheit`,
`cubic inches`, `tbsp`, `gal`, ...).

## Grading rules

| Result | When |
| --- | --- |
| `invalid` | The question can't be answered: the input value isn't a number, a unit is unknown, or the units measure different things (e.g. gallons to Kelvin). |
| `incorrect` | The question is valid, but the response is wrong or isn't a number (e.g. `dogcow`). |
| `correct` | The response matches the authoritative answer after **both** are rounded to the tenths place. |

If a question is invalid, it is reported as `invalid` even when the student's
response is also unreadable, because the problem lies with the question.

### Assumptions (to confirm with teachers)

- **Rounding** is half away from zero, the method taught in school
  (2.25 → 2.3, −2.25 → −2.3). Banker's rounding (half to even) would turn 2.25
  into 2.2 and mark some correct answers wrong.
- **Volume units are US customary:** US liquid gallon (231 in³), US customary cup
  (1/16 gallon), tablespoon (1/16 cup). Imperial units give different answers.
- **Temperatures below absolute zero** are graded like any other value for now.
- Numbers may use scientific notation (`1e2`). Comma decimal separators (`12,3`)
  are not accepted.

## Design: what I did and why

**Exact decimal arithmetic.** Conversions use `BigDecimal`, not `double`, and every
constant is exact by definition (1 inch = 2.54 cm, so 1 in³ = 0.016387064 L).
Floating-point error could otherwise push a value across a rounding boundary and
flip a student's grade. Each conversion does at most one division (to 34
significant digits), so answers are exact wherever an exact decimal answer exists.

**One base unit per category.** Each unit only knows how to convert to and from a
single base unit: liters for volume and Rankine for temperature. Rankine is the
temperature base because Kelvin, Celsius and Fahrenheit all reach it without
division. Adding a unit is one line in [`Unit.java`](src/main/java/dev/unitgrader/conversion/Unit.java),
with no N×N conversion table to keep consistent.

**Grading rules live in one place.** `Grader` takes the raw text a teacher typed and
decides `correct` / `incorrect` / `invalid`. The command line, and any future web
page or API, only collect input and display results, so the rules can't drift
between interfaces.

**A command line, because that's where the users are.** The problem says teachers
are comfortable on the command line, and grading is usually done for a whole
class at once, so `batch` mode reads and writes CSV that round-trips through a
spreadsheet. It tolerates columns in any order and the byte-order mark Excel adds
to CSV exports.

**No runtime dependencies.** Teachers only need Java to run it, and there is no
third-party code to patch. JUnit is the only (test-only) dependency.

**Tests describe the behavior.** Every example scenario from the problem is a test,
along with rounding boundaries, unit spellings, round trips for every unit pair,
invalid and malformed input, and the CLI end to end.

### Project structure

```
src/main/java/dev/unitgrader/
  conversion/   Unit definitions, name parsing, exact conversion
  grading/      Grading rules and rounding (Grader, GradeResult, Outcome)
  cli/          Command-line interface and CSV batch grading
src/test/java/  JUnit 5 tests, mirroring the packages above
examples/       A sample worksheet containing the problem's example scenarios
```

## Development

```bash
mvn verify          # compile with warnings as errors, run tests, build the jar
mvn test            # tests only
```

A coverage report is written to `target/site/jacoco/index.html`.

## CI/CD and code review

Two GitHub Actions workflows live in [`.github/workflows`](.github/workflows):

- **`ci.yml`** runs on every pull request: build and test on Java 17 and 21, a smoke
  test of the packaged jar, and a coverage report attached to the run.
- **`release.yml`** runs when a pull request is merged to `main`: it re-runs CI,
  builds the jar, and publishes it as a GitHub Release, which is how teachers get
  the new version.

Dependabot ([`.github/dependabot.yml`](.github/dependabot.yml)) opens weekly pull
requests for Maven and GitHub Actions updates, which go through the same review.

To enforce peer review, `main` has a ruleset
(**Settings → Rules → Rulesets**) that:

1. Requires a pull request before merging.
2. Requires the `build (17)` and `build (21)` CI checks to pass.
3. Blocks force pushes and deletion of `main`.

On a team, the ruleset would also require at least one approval from a code owner
(see [`.github/CODEOWNERS`](.github/CODEOWNERS)). Approvals aren't required here
because this repository has a single contributor.

Note: GitHub only enforces rulesets on private repositories for paid plans, so on
this private repository the ruleset is configured but not enforced. Every change
after the initial commit has still gone through a pull request with passing checks.

Pull requests use the template in
[`.github/pull_request_template.md`](.github/pull_request_template.md).

## Next development tasks (prioritized)

1. **Confirm the grading assumptions with teachers.** Rounding method, US versus
   imperial units, and how to treat temperatures below absolute zero should be
   their decision. A short session with two or three teachers would settle all three.
2. **Mark physically impossible temperatures as `invalid`** (below 0 K), with a
   clear reason, once teachers confirm they want it.
3. **Track students and questions.** Optional `student` and `question` columns and a
   per-student summary, so results drop straight into a gradebook.
4. **Friendlier errors and more forgiving CSV input.** Suggest the closest unit for
   typos ("did you mean Celsius?"), report the row number of a malformed CSV row,
   explain that the first line must be the header when it isn't, skip blank lines
   before the header, and skip repeated header rows so several worksheets can be
   combined and graded in one run.
5. **Raise the quality bar in CI:** enforce a coverage threshold with JaCoCo, add
   automated formatting checks (Spotless with google-java-format), and add
   property-based tests (jqwik) for round trips and rounding edge cases.
6. **Harden the supply chain:** pin GitHub Actions to commit SHAs, add the Maven
   Wrapper so builds use a pinned Maven version, generate an SBOM (CycloneDX), and
   scan dependencies (OWASP Dependency-Check or GitHub's dependency review).
7. **Semantic versioning** with a changelog, instead of build-numbered releases.
8. **Easier installation:** a native executable with GraalVM, or a Homebrew/winget
   package, so teachers don't need to install Java.
9. **Optional browser interface** for teachers who prefer it, reusing `Grader`
   unchanged.

## Notes

I used an AI coding assistant to help write this solution, as permitted. I chose
the approach and language, ran and verified the build and tests on my own machine,
set up the repository, review rules and CI/CD pipeline, and resolved the pipeline
warnings through pull requests.
