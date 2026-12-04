# Budget Expense Tracker Test Plan

This document describes the test plan for the Budget Expense Tracker. It explains what each test suite checks, the test requirements that were derived for each testing technique, and the test cases that satisfy them. Every test case listed here exists as a JUnit 5 test in the `src/test/java` folder, and the name of each test matches the identifier used in this document.

## Contents

1. [Overview and How to Run the Tests](#1-overview-and-how-to-run-the-tests)
2. [Path Testing](#2-path-testing)
3. [Data Flow Testing](#3-data-flow-testing)
4. [Equivalence Class Testing](#4-equivalence-class-testing)
5. [Boundary Value Testing](#5-boundary-value-testing)
6. [Decision Table Testing](#6-decision-table-testing)
7. [State Transition Testing](#7-state-transition-testing)
8. [Use Case Testing](#8-use-case-testing)
9. [Integration Testing](#9-integration-testing)
10. [Testing of the User Interface](#10-testing-of-the-user-interface)
11. [Results](#11-results)

---

## 1 Overview and How to Run the Tests

The application follows Design 3 from REPORT.md, so every part of the logic can be tested without opening the window. The model, the input validator and the controller are tested directly with JUnit, the repository is replaced by an in memory version in unit tests, and every test uses a fixed clock so that "today" is always December 3, 2026.

To run the whole suite, open a terminal in the project folder and run the command below. Maven downloads JUnit automatically the first time.

```
mvn test
```

To also produce the coverage report for objective O2, run the following command and then open `target/site/jacoco/index.html` in a browser.

```
mvn verify
```

The table below shows where the tests for each technique are kept.

| Technique | Test class | Number of test cases |
| --- | --- | --- |
| Path testing | `pathtesting/RecordExpensePathTest` | 4 |
| Data flow testing | `dataflow/RecordExpenseDataFlowTest` | 6 |
| Equivalence class testing | `equivalence/EquivalenceClassTest` | 35 |
| Boundary value testing | `boundary/BoundaryValueTest` | 45 |
| Decision table testing | `decisiontable/DecisionTableTest` | 9 |
| State transition testing | `statetransition/StateTransitionTest` | 15 |
| Use case testing | `usecase/UseCaseTest` | 14 |
| Integration testing | `integration/ModelIntegrationTest`, `FileRepositoryIntegrationTest`, `ControllerIntegrationTest` | 19 |
| Unit tests written during test driven development | `unit/ModelUnitTest`, `unit/ValidatorAndControllerUnitTest` | 17 |
| **Total** | | **164** |

Each row of a parameterized test counts as one test case, which is also how JUnit counts them.

---

## 2 Path Testing

### 2.1 Unit under test

Path testing and data flow testing are both applied to `Budget.recordExpense`, because it is the central function of the application. It receives every new expense, decides whether it can be accepted, updates the remaining funds of the category, and returns the new status. The node numbers in the comments match the graph below.

```java
public BudgetStatus recordExpense(Expense expense) {
    if (expense == null) {                                                  // node 1
        throw new IllegalArgumentException("An expense is required.");     // node 2
    }
    Category category = categories.get(expense.getCategoryName());        // node 3
    if (category == null) {                                                 // node 3
        throw new IllegalArgumentException(                                 // node 4
                "The category " + expense.getCategoryName() + " does not exist.");
    }
    BigDecimal amount = expense.getAmount();                                // node 5
    if (amount.signum() <= 0) {                                             // node 5
        throw new IllegalArgumentException("The amount must be greater than zero."); // node 6
    }
    category.addSpending(amount);                                           // node 7
    expenses.add(expense.withId(nextExpenseId++));                          // node 7
    return category.getStatus();                                            // node 8
}
```

### 2.2 Control flow graph

```mermaid
flowchart TD
    N1{"1<br>is the expense missing"}
    N2["2<br>reject, expense required"]
    N3{"3<br>look up the category<br>is it missing"}
    N4["4<br>reject, unknown category"]
    N5{"5<br>read the amount<br>is it zero or less"}
    N6["6<br>reject, amount not positive"]
    N7["7<br>add the amount to the category<br>store the expense"]
    N8["8<br>return the new status"]
    EX(("Exit"))
    N1 -- true --> N2
    N1 -- false --> N3
    N3 -- true --> N4
    N3 -- false --> N5
    N5 -- true --> N6
    N5 -- false --> N7
    N7 --> N8
    N2 --> EX
    N4 --> EX
    N6 --> EX
    N8 --> EX
```

The graph has 9 nodes, counting the exit, and 11 edges. The cyclomatic complexity is therefore V(G) = E minus N plus 2 = 11 minus 9 plus 2 = 4, which matches the three decisions plus one. Four linearly independent basis paths are needed.

### 2.3 Basis paths and test cases

| Test | Basis path | Input | Expected result |
| --- | --- | --- | --- |
| P1 | 1, 2, Exit | A missing expense | Rejected with "An expense is required.", and nothing is stored |
| P2 | 1, 3, 4, Exit | An expense of $10.00 for the category Travel, which does not exist | Rejected with "The category Travel does not exist." |
| P3 | 1, 3, 5, 6, Exit | An expense of $0.00 for Groceries | Rejected with "The amount must be greater than zero.", and Groceries still has $0.00 spent |
| P4 | 1, 3, 5, 7, 8, Exit | An expense of $25.00 for Groceries, which has a limit of $100.00 | Recorded with id 1, Groceries has $25.00 spent, and the status is Under Limit |

Together these four paths cover every node and every edge of the graph, so they also give full statement and branch coverage of the method.

---

## 3 Data Flow Testing

### 3.1 Definitions and uses

The method has three local variables. A computation use (c use) is a use in a calculation or a call, and a predicate use (p use) is a use in a decision.

| Variable | Defined at | Computation uses | Predicate uses |
| --- | --- | --- | --- |
| `expense` | 1, as the parameter | 3 (read the category name), 4 (category name in the message), 5 (read the amount), 7 (store a copy) | edges (1,2) and (1,3) |
| `category` | 3 | 7 (add the amount), 8 (read the status) | edges (3,4) and (3,5) |
| `amount` | 5 | 7 (add to the category) | edges (5,6) and (5,7) |

### 3.2 Definition use pairs

The tests follow the All DU Paths criterion. Because the method has no loops, there is exactly one definition clear path for each pair, so All DU Paths and All Uses require the same thirteen pairs.

| Pair | Variable | Definition | Use | Covered by |
| --- | --- | --- | --- | --- |
| DU1 | `expense` | 1 | p use (1,2) | DF1 |
| DU2 | `expense` | 1 | p use (1,3) | DF2 |
| DU3 | `expense` | 1 | c use 3 | DF2 |
| DU4 | `expense` | 1 | c use 4 | DF2 |
| DU5 | `expense` | 1 | c use 5 | DF3, DF4 |
| DU6 | `expense` | 1 | c use 7 | DF5 |
| DU7 | `category` | 3 | p use (3,4) | DF2 |
| DU8 | `category` | 3 | p use (3,5) | DF3, DF4 |
| DU9 | `category` | 3 | c use 7 | DF5 |
| DU10 | `category` | 3 | c use 8 | DF5 |
| DU11 | `amount` | 5 | p use (5,6) | DF3, DF4 |
| DU12 | `amount` | 5 | p use (5,7) | DF5 |
| DU13 | `amount` | 5 | c use 7 | DF5 |

### 3.3 Test cases

| Test | Input | What the test checks at the use |
| --- | --- | --- |
| DF1 | A missing expense | The predicate on `expense` takes the true branch and the call is rejected |
| DF2 | An expense for the category Rent, which does not exist | The name read from `expense` finds no category, and the same name appears in the error message |
| DF3 | An expense of $0.00 | The predicate on `amount` is true, so nothing is added to the category |
| DF4 | An expense of negative $5.00 | The same pairs as DF3 with the other kind of value that makes the predicate true |
| DF5 | An expense of $85.00 for "groceries" in lower case | The amount added at node 7 is exactly $85.00, the stored copy keeps the values of `expense` and receives id 1, and the status at node 8 comes from the same category and is Near Limit |
| DF6 | Two valid expenses | The field `nextExpenseId` defined by the first call reaches its use in the second call, so the second expense receives id 2 |

---

## 4 Equivalence Class Testing

The inputs to "record an expense" are the amount, the date, the category and the description. Each input is divided into one valid class and several invalid classes. Every class is tested with one representative value while the other inputs are kept valid, which follows the strong robust approach for single faults.

### 4.1 Amount

| Class | Description | Representative value | Expected |
| --- | --- | --- | --- |
| A1 | A number greater than zero with at most two decimal places, no more than $1,000,000.00 | 25.50 | Valid |
| A2 | Empty, or not entered at all | an empty field | Invalid |
| A3 | Only spaces | three spaces | Invalid |
| A4 | Not a number | abc | Invalid |
| A5 | Zero | 0 | Invalid |
| A6 | Negative | negative 5.00 | Invalid |
| A7 | More than two decimal places | 10.555 | Invalid |
| A8 | Above the maximum | 2000000 | Invalid |

### 4.2 Date

| Class | Description | Representative value | Expected |
| --- | --- | --- | --- |
| D1 | A real date in the format `YYYY-MM-DD` that is not in the future | 2026-11-15 | Valid |
| D2 | Empty | an empty field | Invalid |
| D3 | Wrong format | 15/11/2026 and 2026-1-5 | Invalid |
| D4 | A date that does not exist | 2026-02-30 and 2026-13-01 | Invalid |
| D5 | A date in the future | 2027-01-01 | Invalid |

### 4.3 Category

| Class | Description | Representative value | Expected |
| --- | --- | --- | --- |
| C1 | The name of an existing category, in any mix of upper and lower case | Groceries and GROCERIES | Valid |
| C2 | Blank | an empty field | Invalid |
| C3 | A category that does not exist | Travel | Invalid |
| C4 | Longer than 30 characters | ThisCategoryNameIsMuchTooLongToUse | Invalid |

### 4.4 Description

| Class | Description | Representative value | Expected |
| --- | --- | --- | --- |
| E1 | Empty or up to 100 characters | an empty field | Valid |
| E2 | Longer than 100 characters | 150 characters | Invalid |

### 4.5 Objective O3

The test `invalidInputLeavesBalanceUnchanged` sends twelve invalid classes through the controller, one at a time, and checks three things for each one. The result must be an error, the amount spent in the category must still be $0.00, and no expense may be stored. This is the metric for objective O3, which requires that no invalid input class causes an exception or changes a stored balance.

---

## 5 Boundary Value Testing

Robust boundary value analysis is used, so each boundary is tested with the value just below it, the value on it, and the value just above it. Money moves in steps of one cent, text length in steps of one character, and dates in steps of one day.

| Boundary | Where it comes from | Values tested | Expected |
| --- | --- | --- | --- |
| B1 near limit at 80 percent of a $100.00 limit | Function F7 | 79.99, 80.00, 80.01 | Under, Near, Near |
| B2 over limit above 100 percent of a $100.00 limit | Function F7 | 99.99, 100.00, 100.01 | Near, Near, Over |
| B1 and B2 with an uneven limit of $33.33 | Function F7 with rounding | 26.66, 26.67, 33.33, 33.34 | Under, Near, Near, Over |
| B3 smallest amount and limit | Function F8 | 0.00, 0.01, 0.02 | Invalid, valid, valid |
| B4 largest amount and limit | Function F8 | 999999.99, 1000000.00, 1000000.01 | Valid, valid, invalid |
| B5 decimal places | Function F8 | 12.3, 12.34, 12.345, 12.340 | Valid, valid, invalid, valid |
| B6 category name length | Function F8 | 0, 1, 2, 29, 30, 31 characters | Invalid, then valid up to 30, then invalid |
| B7 description length | Function F8 | 0, 99, 100, 101 characters | Valid up to 100, then invalid |
| B8 latest date, with today fixed at 2026-12-03 | Function F8 | 2026-12-02, 2026-12-03, 2026-12-04 | Valid, valid, invalid |
| B9 last day of the month | Function F8 | 2026-02-28, 2026-02-29, 2024-02-29, 2026-11-30, 2026-11-31 | Valid, invalid, valid, valid, invalid |

The nominal values $0.01, $50.00 and $150.00 are also tested for the status, so the boundary tests also confirm the behaviour well inside each state. The uneven limit of $33.33 matters because 80 percent of it is 26.664, which cannot be stored exactly as a double. Because Design 3 uses BigDecimal, the comparison is exact and the test gives the same result every time.

---

## 6 Decision Table Testing

### 6.1 Table 1, the status of a category

This table describes `Category.getStatus()`.

| Condition or action | R1 | R2 | R3 | R4 |
| --- | --- | --- | --- | --- |
| C1 spent is at least 80 percent of the limit | F | T | T | F |
| C2 spent is more than the limit | F | F | T | T |
| Status is Under Limit | X | | | |
| Status is Near Limit | | X | | |
| Status is Over Limit | | | X | |
| Impossible rule | | | | X |

Rule R4 can never happen, because spending more than the limit always means spending at least 80 percent of it. The three feasible rules are tested with $40.00, $90.00 and $120.00 spent against a limit of $100.00.

### 6.2 Table 2, the outcome of recording an expense

This table describes `BudgetController.recordExpense`. The conditions are checked in order, so once a condition fails the later ones do not matter, which is shown with a dash. The category Groceries has a limit of $100.00 and nothing spent before each test.

| Condition or action | R1 | R2 | R3 | R4 | R5 | R6 |
| --- | --- | --- | --- | --- | --- | --- |
| C1 amount is valid | F | T | T | T | T | T |
| C2 date is valid | | F | T | T | T | T |
| C3 category exists | | | F | T | T | T |
| C4 new spending is under 80 percent | | | | T | F | F |
| C5 new spending is over the limit | | | | F | F | T |
| Reject and explain the amount | X | | | | | |
| Reject and explain the date | | X | | | | |
| Reject and explain the category | | | X | | | |
| Record and show the remaining funds | | | | X | | |
| Record and warn that the category is near its limit | | | | | X | |
| Record and warn that the category is over its limit | | | | | | X |
| Test values (amount, date, category) | abc, 2026-12-01, Groceries | 10.00, 2026-13-01, Groceries | 10.00, 2026-12-01, Travel | 10.00, 2026-12-01, Groceries | 85.00, 2026-12-01, Groceries | 130.00, 2026-12-01, Groceries |

Blank cells in the condition rows of R1 to R3 mean "does not matter". Each test checks the kind of result (error, success or warning), part of the message, and the amount spent afterwards, which must stay at $0.00 for R1 to R3.

---

## 7 State Transition Testing

A category is always in exactly one of three states. The events that change its state are adding an expense, deleting an expense, editing an expense and changing the limit.

```mermaid
stateDiagram-v2
    [*] --> Under : category created
    Under --> Under : T1 add, T10 delete
    Under --> Near : T2 add, T14 lower limit
    Under --> Over : T3 add
    Near --> Near : T4 add
    Near --> Over : T5 add, T11 edit
    Near --> Under : T9 delete
    Over --> Over : T6 add
    Over --> Near : T7 delete
    Over --> Under : T8 delete, T12 edit, T13 raise limit
```

Every test uses the category Groceries with a limit of $100.00, so Near Limit begins at $80.00.

| Test | From | Event | To | Data |
| --- | --- | --- | --- | --- |
| T1 | Under | Add an expense | Under | $0.00 spent, add $30.00 |
| T2 | Under | Add an expense | Near | $50.00 spent, add $30.00 |
| T3 | Under | Add an expense | Over | $10.00 spent, add $95.00 |
| T4 | Near | Add an expense | Near | $85.00 spent, add $15.00 to reach exactly $100.00 |
| T5 | Near | Add an expense | Over | $90.00 spent, add $10.01 |
| T6 | Over | Add an expense | Over | $120.00 spent, add $5.00 |
| T7 | Over | Delete an expense | Near | $90.00 and $20.00 spent, delete the $20.00 |
| T8 | Over | Delete an expense | Under | $30.00 and $90.00 spent, delete the $90.00 |
| T9 | Near | Delete an expense | Under | $60.00 and $25.00 spent, delete the $25.00 |
| T10 | Under | Delete an expense | Under | $20.00 and $30.00 spent, delete the $30.00, and $80.00 remains |
| T11 | Near | Edit an expense | Over | Change $85.00 to $110.00 |
| T12 | Over | Edit an expense | Under | Change $140.00 to $40.00 |
| T13 | Over | Raise the limit | Under | $120.00 spent, raise the limit to $200.00 |
| T14 | Under | Lower the limit | Near | $45.00 spent, lower the limit to $50.00 |

Every possible pair of states is covered, including all three states returning to themselves, so the tests reach full transition coverage (0 switch coverage). A further test follows the sequence Under, Near, Over, Near, Under to check that a long chain of events leaves the totals correct.

---

## 8 Use Case Testing

The actor in every use case is a student using the application on their own computer. Each use case is tested through the controller, exactly as the window would call it.

### UC1 Create a budget category

| Part | Description |
| --- | --- |
| Precondition | The application is open |
| Main flow | 1. The student enters a name and a limit. 2. The student clicks Add category. 3. The category appears in the summary with the full limit remaining and the status Under Limit. |
| Alternate flow A1 | A category with the same name already exists, in any case. The category is not created and an error is shown. |
| Alternate flow A2 | The limit is not valid. The category is not created and an error is shown. |
| Postcondition | The category is saved to the data file |
| Tests | `uc1MainFlow`, `uc1DuplicateName`, `uc1InvalidLimit` |

### UC2 Record an expense

| Part | Description |
| --- | --- |
| Precondition | At least one category exists |
| Main flow | 1. The student enters the amount, date, category and an optional description. 2. The student clicks Record expense. 3. The expense is stored and the remaining funds of the category go down by the amount. 4. A message shows the money left. |
| Alternate flow A1 | An input is not valid. Nothing is stored and the problem is explained. |
| Alternate flow A2 | The category reaches 80 percent of its limit. The expense is stored and a warning shows the percentage used. |
| Alternate flow A3 | The category goes over its limit. The expense is stored and a warning shows how much it is over by. |
| Postcondition | The expense is saved to the data file |
| Tests | `uc2MainFlow`, `uc2InvalidAmount`, `uc2NearLimitWarning`, `uc2OverLimitWarning` |

### UC3 Edit or delete an expense

| Part | Description |
| --- | --- |
| Precondition | At least one expense exists |
| Main flow | 1. The student selects an expense and clicks Edit expense. 2. The student changes the values and confirms. 3. The old amount is returned to the old category and the new amount is taken from the new category. |
| Alternate flow A1 | The student moves the expense to a different category. Both categories are updated. |
| Alternate flow A2 | The student deletes the expense. Its amount is returned to its category. |
| Alternate flow A3 | The expense no longer exists. An error is shown and nothing changes. |
| Tests | `uc3EditExpense`, `uc3MoveExpense`, `uc3DeleteExpense`, `uc3MissingExpense` |

### UC4 View the summary and filter expenses

| Part | Description |
| --- | --- |
| Main flow | 1. The student chooses a category and a date range. 2. The student clicks Apply filter. 3. Only matching expenses are listed, oldest first. |
| Alternate flow A1 | A filter date is not valid, or the start date is after the end date. An error is shown. |
| Tests | `uc4FilterExpenses`, `uc4InvalidFilter` |

### UC5 Close and reopen the application

| Part | Description |
| --- | --- |
| Main flow | 1. The student creates a category and records an expense. 2. The student closes the application. 3. The student opens it again and sees the same categories, expenses and remaining funds. |
| Tests | `uc5DataSurvivesRestart`, which uses a real data file in a temporary folder |

---

## 9 Integration Testing

The units were integrated bottom up, starting from the classes that depend on nothing else. Each step adds one layer and checks the interface between the new layer and the ones already tested.

```mermaid
flowchart BT
    I1["I1<br>Budget with Category and Expense"]
    I2["I2<br>Model with the file repository"]
    I3["I3<br>Controller with validator, model<br>and memory repository"]
    I4["I4<br>Controller with the whole stack<br>and the real data file"]
    I1 --> I2
    I1 --> I3
    I2 --> I4
    I3 --> I4
```

| Step | Test class | What is checked |
| --- | --- | --- |
| I1 | `ModelIntegrationTest` | The totals kept by each Category always equal the sum of the Expense objects in the Budget after any sequence of adds, edits, moves and deletes. A failed edit leaves both categories unchanged, and 0.10 plus 0.20 is exactly 0.30. |
| I2 | `FileRepositoryIntegrationTest` | A budget saved to a file and loaded again is identical. Commas, quotes and accents survive, a missing file loads as an empty budget, a damaged file is reported with its line number, and a location that cannot be written is reported as a failed save. |
| I3 | `ControllerIntegrationTest` | Every successful change is saved exactly once and rejected input is not saved. A failed save is reported to the user instead of crashing, using a repository that always fails. |
| I4 | `ControllerIntegrationTest` | A session through the controller writes the expected lines to the real data file, and a damaged file stops the application from starting with wrong data. |

Each integration test that uses the disk writes to a temporary folder created by JUnit, so the tests never touch the user's real data and never depend on each other.

---

## 10 Testing of the User Interface

The window in the `view` package contains no rules of its own. It only passes the text typed by the user to the controller and shows the result, so all of its behaviour is already covered by the use case tests above. The window is therefore excluded from the coverage measurement and was checked by hand using the steps below.

| Step | Action | Expected result |
| --- | --- | --- |
| V1 | Start the application with a data file containing four categories | The summary lists all four with their limit, spent, remaining and status |
| V2 | Look at the status column | Under Limit is green, Near Limit is orange and Over Limit is red |
| V3 | Record an expense that passes 80 percent | A warning dialog appears and the row turns orange |
| V4 | Type letters in the amount field and record | An error dialog explains the problem and nothing is added |
| V5 | Select an expense and click Delete expense | The expense disappears and the remaining funds go back up |
| V6 | Close and reopen the application | All data is still there |

A screenshot of the window taken during step V1 is shown in REPORT.md.

---

## 11 Results

All 164 test cases were executed and all 164 passed.

| Technique | Test cases | Passed | Failed |
| --- | --- | --- | --- |
| Path testing | 4 | 4 | 0 |
| Data flow testing | 6 | 6 | 0 |
| Equivalence class testing | 35 | 35 | 0 |
| Boundary value testing | 45 | 45 | 0 |
| Decision table testing | 9 | 9 | 0 |
| State transition testing | 15 | 15 | 0 |
| Use case testing | 14 | 14 | 0 |
| Integration testing | 19 | 19 | 0 |
| Unit tests | 17 | 17 | 0 |
| **Total** | **164** | **164** | **0** |

To check that the suite can actually find faults, three deliberate errors were added to a copy of the code, one at a time, and the suite was run against each one.

| Seeded fault | Result |
| --- | --- |
| The near limit threshold changed from 80 percent to 79 percent | Detected by 3 tests, two boundary value tests at $79.99 and $26.66 and one unit test |
| The over limit check changed from "more than the limit" to "at least the limit" | Detected by 3 tests, two boundary value tests at exactly the limit and state transition test T4 |
| The model's check for a zero amount changed to accept zero | Not detected, because `Category.addSpending` also refuses zero, so the behaviour of the program does not change. This is an equivalent fault. |
