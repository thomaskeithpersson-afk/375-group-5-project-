# Budget Expense Tracker

ENSE 375 Software Testing and Validation, Group 5

A desktop application that helps students stay within their budget. The student sets a spending limit for each category, such as groceries or rent, records expenses against those categories, and sees at a glance how much money is left. The application warns the student when a category reaches 80 percent of its limit and again when the limit is passed. All data stays on the student's own computer.

The application was built in Java with test driven development and the Model View Controller architecture, and it is covered by a JUnit 5 test suite of 164 test cases.

![The main window of the Budget Expense Tracker](docs/main-window.png)

## Documentation

| Document | Contents |
| --- | --- |
| [REPORT.md](REPORT.md) | The full project report, from the problem definition and design requirements to the three design iterations, the final design, the test results, team meetings and project schedule |
| [TESTING.md](TESTING.md) | The test plan, with the test requirements and test cases for path, data flow, equivalence class, boundary value, decision table, state transition, use case and integration testing |

## Running the Application

The application needs Java 17 or newer and Apache Maven, which are both free.

```
mvn test
mvn package
java -jar target/budget-expense-tracker-1.0.0.jar
```

The first command runs the whole test suite, the second builds the application, and the third starts it. Full instructions are in Section 8 of [REPORT.md](REPORT.md).

## Team

| Name | UofR ID |
| --- | --- |
| Thomas Persson | 200525550 |
| Aldan Henry | 200533636 |
| Wei Wen Darren Liow | 200569702 |
