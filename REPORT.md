# ENSE 375 Software Testing and Validation

## Budget Expense Tracker

**Team Members**

| Name | UofR ID |
| --- | --- |
| Thomas Persson | 200525550 |
| Aldan Henry | 200533636 |
| Wei Wen Darren Liow | 200569702 |

---

## Table of Contents

1. [Introduction](#1-introduction)
2. [Design Problem](#2-design-problem)
   - [2.1 Problem Definition](#21-problem-definition)
   - [2.2 Design Requirements](#22-design-requirements)
3. [Solution](#3-solution)
4. [Team Work](#4-team-work)
5. [Project Management](#5-project-management)
6. [Conclusion and Future Work](#6-conclusion-and-future-work)
7. [References](#7-references)
8. [Appendix](#8-appendix)

---

## 1 Introduction

Managing money is a skill that many students are forced to learn very quickly. Starting university is often the first time a person becomes responsible for their own rent, groceries, transportation and tuition, and this usually happens while living on a fixed amount of money drawn from student loans, savings and a job held during the term. Because that money arrives in a few large deposits but leaves in many small amounts, it is difficult to judge how much is actually left for a given kind of spending until the money is already gone.

The traditional answer to this problem is a budget, which divides the available money into categories, gives each category a spending limit, and records expenses against those limits. Budgeting on paper or in a spreadsheet does work, but it depends entirely on the discipline of the user and it gives no warning as a limit is approached. Commercial budgeting applications automate the arithmetic instead, yet many of them require an account, display advertisements, charge a subscription fee, or store personal financial data on servers that the user does not control.

This project therefore proposes a Budget Expense Tracker, which is a small application that allows a user to create spending categories with limits, record expenses against those categories, see the remaining funds at any time, and receive a warning as a limit is approached or passed. The application is developed with test driven development, and it is organized using the Model View Controller architecture so that the logic can be tested apart from the interface. Its correctness is then established through a test suite that covers path, data flow, integration, boundary value, equivalence class, decision table, state transition and use case testing.

The remainder of this report is organized as follows. Section 2 defines the design problem, and it includes both the problem statement and the functions, objectives and constraints of the design. Section 3 then presents the solutions that the team considered, along with the final design that was chosen. After that, Section 4 documents the meetings of the team and the distribution of tasks, while Section 5 describes the schedule of the project. Finally, Section 6 concludes the report and outlines the work that could follow it.

---

## 2 Design Problem

### 2.1 Problem Definition

Students entering university typically manage their own money for the first time, and they must make a limited and largely fixed amount cover several separate kinds of spending, such as rent, groceries, transportation, tuition and personal expenses. Spending happens in many small transactions spread across a term, whereas income arrives in a small number of large deposits. As a result, a student can still have money in their account while having already overspent in one category that has to last until the next deposit arrives. Overspending in one category quietly takes money away from another, and the consequence is usually discovered at the end of the month, which is far too late to change the behaviour that caused it.

The tools that students have today do not solve this problem well. Recording expenses on paper or in a spreadsheet forces the user to build and maintain the categories and the arithmetic without help, and it gives no feedback at all until the user sits down and works the numbers out, so the habit is easily abandoned. Commercial budgeting applications do automate the tracking, yet they introduce costs of a different kind, because they commonly ask the user to create an account, connect a bank account, accept advertisements, or pay a subscription, and they place personal financial data on servers outside the control of the user. In addition, these applications are built for a general audience, so they carry far more features than a student with a handful of categories actually needs.

**Problem statement.**

No simple tool exists that is free to use, keeps financial data private, and allows a student to set spending limits for a small number of budget categories, record expenses against those categories with very little effort, see at any time how much money remains in each one, and receive a warning before a limit is passed rather than afterwards.

The design problem addressed by this project is therefore to design, build and thoroughly test a small desktop application that holds a set of budget categories and their spending limits, records expenses against those categories, keeps the remaining balance of each category up to date as expenses are added, and warns the user when a category is near its limit or beyond it. Because the purpose of the tool is to be trusted with financial decisions, the correctness of the balance and warning logic is not optional. The application must behave correctly for valid input, it must reject invalid input safely, and it must produce the right warning for every combination of conditions. Establishing that correctness through a systematically designed test suite is the main objective of this project, and for that reason the design is judged on how easily its parts can be isolated, controlled and observed by tests, just as much as on the features it offers.

The scope of the problem is deliberately limited so that the work fits within a design and development period of roughly two months. Consequently, the application serves one user, it stores its data on the local machine, and it does not connect to a bank, import transactions automatically, handle more than one currency, or offer forecasting or investment features.

### 2.2 Design Requirements

The design requirements are divided into three groups. The functions describe what the application does, the objectives describe how well it does those things, and the constraints set the limits that any acceptable design must stay within. Every requirement is written so that a test or an inspection can decide whether it has been met.

#### 2.2.1 Functions

| ID | Function |
| --- | --- |
| F1 | Create a budget category with a name and a spending limit. |
| F2 | Change the limit of an existing category, and delete a category that is no longer needed. |
| F3 | Record an expense with an amount, a date, a category and an optional description. |
| F4 | Edit or delete an expense that was recorded earlier. |
| F5 | Subtract each saved expense from the remaining funds of its category, and restore those funds when the expense is edited or deleted. |
| F6 | Display every category together with its limit, the amount spent so far and the funds that remain. |
| F7 | Warn the user when the spending in a category reaches 80 percent of its limit, and warn the user again when the limit is exceeded. |
| F8 | Validate every entry before it is saved, and reject an amount that is not a number, an amount that is zero or negative, an invalid date, and an expense without a category. |
| F9 | List the recorded expenses and filter that list by category or by date. |
| F10 | Save all categories and expenses to a file on the local machine, and load them again when the application starts. |

#### 2.2.2 Objectives

| ID | Objective | Metric |
| --- | --- | --- |
| O1 | Correct | Every calculation test in the suite passes. |
| O2 | Testable | Statement coverage of the model and controller code, measured with a coverage tool, is 90 percent or higher. |
| O3 | Robust | No invalid input class in the equivalence class tests causes an exception or changes a stored balance. |
| O4 | Simple | An expense can be recorded in three steps or fewer from the main screen. |
| O5 | Private | The application makes zero network connections during a full test run. |
| O6 | Responsive | The display updates within one second of saving an expense with 1000 expenses already stored. |
| O7 | Maintainable | Every public class and method has a comment, and the model, view and controller are kept in separate packages. |

#### 2.2.3 Constraints

Each constraint below is binary, which means that the final design either satisfies it or fails it. The last column explains how the team will check whether the constraint holds.

| ID | Category | Constraint | Verification |
| --- | --- | --- | --- |
| C1 | Economic | The application shall be built only with free tools and libraries, such as Java and JUnit, and it shall cost the user nothing to install or use. | Inspect the list of dependencies and confirm that none of them requires payment. |
| C2 | Security and Access | The application shall store all financial data only on the local machine, it shall not require an account, and it shall not open any network connection. | Search the source code for network calls, and monitor network activity while the full test suite runs. |
| C3 | Reliability | Every test case in the suite shall pass before a version is released, and no rejected input shall change a stored balance. | Run the full JUnit suite and confirm that it reports zero failures. |
| C4 | Ethics | The application shall contain no advertisements and no tracking, it shall not collect any information about the user, and it shall not share any data with third parties. | Inspect the source code and the dependency list for advertising, analytics or tracking libraries, and confirm that no data leaves the machine. |
| C5 | Societal impact | The application shall run on Windows and Linux using only a free Java runtime, so that any student with an ordinary laptop can use it. | Launch the application and complete one use case on both operating systems. |
| C6 | Sustainability and environmental factors | The application shall run entirely on the machine of the user, and it shall not depend on any server, whether local or remote. | Review the architecture and confirm that it contains no server component. |

---

## 3 Solution

The team developed three designs in turn, and each one was judged mainly on how easily it could be tested. Design 1 was the quickest idea to build, but it was very hard to test. Design 2 solved its biggest problem by separating the code into a model, a view and a controller, yet it still left several features that made the required testing techniques unreliable. Design 3 removes those remaining problems, so every testing technique required by the project has a clear and isolated part of the code to test.

### 3.1 Solution 1

**Description.** In the first design, the whole application is written as a single window class. When the user clicks a button, the code inside that button's event handler reads the values typed into the form, checks them, updates the category totals, decides whether to show a warning, and writes the updated data straight to a text file. All of the program's state is held in the fields of the window itself, so the window is the only place where the data and the rules exist.

```mermaid
flowchart LR
    U([User]) --> W["Main window class<br>reads input, validates it,<br>updates totals, shows warnings,<br>writes the data file"]
    W --> F[(Data file)]
```

**Deficiencies.** This design is quick to build, but it fails almost every testing requirement of the project, for the following reasons.

| | Deficiency | Effect on testing |
| --- | --- | --- |
| D1.1 | The calculation and warning logic sits inside button event handlers. | JUnit cannot call the logic directly, so every test would have to open the window and simulate clicks, which is slow and fragile. |
| D1.2 | One class does everything, so there are no separate units. | Integration testing is impossible because there are no units to combine, and path and data flow testing must trace paths through interface code as well as the logic. |
| D1.3 | The handler writes directly to the real data file. | Every test changes the user's real data, and tests can affect one another depending on the order in which they run. |
| D1.4 | Input is checked in scattered places within the handlers. | Equivalence class and boundary value tests cannot target one validation routine, so it is hard to show that every invalid input class is rejected. |
| D1.5 | The design does not follow the Model View Controller architecture. | It breaks a requirement of the project description, so the design cannot be accepted. |

### 3.2 Solution 2

**Description.** The second design separates the application into a model, a view and a controller, which addresses the main deficiencies of Design 1. The model holds the budget categories and the expenses, the view displays them and collects input, and the controller passes requests from the view to the model. As a result, the calculation logic now lives in ordinary model classes that JUnit can create and call without opening a window, and the units can be combined for integration testing.

```mermaid
flowchart LR
    U([User]) --> V["View<br>form, input checks,<br>red colouring when over limit"]
    V --> C["Controller<br>near limit check"]
    C --> M["Model<br>categories and expenses,<br>saves itself to file"]
    M --> F[(Data file)]
```

**How it addresses Design 1.** Moving the logic into the model solves D1.1, because tests can now call it directly. Splitting the code into three layers solves D1.2 and D1.5, since there are now separate units to integrate and the design follows the required architecture.

**Remaining deficiencies.** Even so, a closer look from the point of view of testing revealed several problems that would make the results of the test suite unreliable.

| | Deficiency | Effect on testing |
| --- | --- | --- |
| D2.1 | The model saves itself to the data file whenever it changes. | Every unit test of the model still reads and writes a real file, which makes the tests slow, leaves files behind, and makes it impossible to test the model on its own or to simulate a failed save. |
| D2.2 | Money is stored using the double type. | Values such as 0.10 cannot be stored exactly, so a total that should equal 80.00 may be stored as 79.999999. Boundary value tests at the 80 percent and 100 percent limits can therefore fail, or pass, for the wrong reason. |
| D2.3 | The warning logic is split, because the controller checks the 80 percent threshold while the view decides when a category is over its limit. | No single method produces the warning, so a decision table cannot be tested against one unit, and part of the rule can only be checked through the interface. |
| D2.4 | The state of a category is held in separate true or false flags for near limit and over limit. | Invalid combinations, such as over limit without near limit, are possible, and state transition testing has no explicit set of states to test against. |
| D2.5 | Input is validated only in the view. | Equivalence class tests must go through the interface, and the model accepts a negative or zero amount if it is called directly. |
| D2.6 | The model reads the current date from the system clock. | Tests of date filtering and of date validation give different results depending on the day they are run. |

### 3.3 Final Solution

**Description.** The final design keeps the separation into model, view and controller from Design 2, but it changes how the parts are connected so that each one can be tested in complete isolation. It overcomes every deficiency of Design 2 through the following changes.

```mermaid
flowchart LR
    U([User]) --> V["View<br>displays data,<br>forwards user actions"]
    V --> C["Controller"]
    C --> IV["Input validator"]
    C --> M["Model<br>Category, Expense, Budget,<br>BudgetStatus"]
    C --> R{{"Repository interface"}}
    R --> FR["File repository<br>used by the application"]
    R --> MR["Memory repository<br>used by unit tests"]
    FR --> F[(Data file)]
    C --> CL["Clock<br>supplied to the controller"]
```

| Deficiency in Design 2 | How Design 3 overcomes it |
| --- | --- |
| D2.1, the model saves itself to a file | Saving and loading are moved behind a repository interface. The application uses a file repository, whereas unit tests use a repository held in memory, so the model can be tested without touching the disk. The file repository is then tested on its own during integration testing. |
| D2.2, money is stored as a double | All amounts use the BigDecimal type with two decimal places, so 80 percent of a 100.00 limit is exactly 80.00 and the boundary value tests behave predictably. |
| D2.3, the warning logic is split | A single method of the Category class compares the amount spent with the limit and returns the status. Because one method makes the whole decision, it can be tested completely with a decision table. |
| D2.4, the state is held in separate flags | The status is an enumeration with exactly three values, Under Limit, Near Limit and Over Limit. Invalid combinations can no longer exist, and the three values form the states for state transition testing. |
| D2.5, input is validated only in the view | A separate input validator class checks every entry before the controller passes it to the model, and the model also refuses an amount that is zero or negative. Equivalence class tests can therefore call the validator directly. |
| D2.6, the model reads the system clock | The controller is given a clock object when it is created, so tests can fix the date to any day they choose. |

In addition, each testing technique required by the project now has a clear target within the design, which is shown in the table below.

| Testing technique | Target in Design 3 |
| --- | --- |
| Path testing and data flow testing | The method that records an expense and updates the remaining funds of its category |
| Integration testing | The controller combined with the model, the input validator and the file repository |
| Boundary value testing | The status method at 80 percent and at 100 percent of the limit, and the smallest valid amount |
| Equivalence class testing | The input validator, with valid and invalid classes for the amount, the date and the category |
| Decision table testing | The status method, using the amount spent and the limit as conditions |
| State transition testing | The three values of the budget status as expenses are added, edited and deleted |
| Use case testing | Complete user actions through the controller, such as creating a category and recording an expense |

**Design selection.** To choose between the three designs formally, the team scored each one against the objectives from Section 2.2.2 using a weighted decision matrix. Each design received a score from 1 to 5 for every objective, and the weights reflect the priority of each objective, with correctness and testability weighted most heavily because the main goal of the project is a thoroughly tested product.

| Objective | Weight | Design 1 | Design 2 | Design 3 |
| --- | --- | --- | --- | --- |
| O1 Correct | 25 | 2 | 3 | 5 |
| O2 Testable | 25 | 1 | 3 | 5 |
| O3 Robust | 15 | 2 | 3 | 5 |
| O4 Simple | 10 | 4 | 4 | 4 |
| O5 Private | 10 | 5 | 5 | 5 |
| O6 Responsive | 5 | 4 | 4 | 4 |
| O7 Maintainable | 10 | 1 | 3 | 5 |
| **Weighted total out of 500** | | **225** | **335** | **485** |

The designs were also checked against the constraints from Section 2.2.3. All three satisfy C1, C2, C4, C5 and C6, because none of them uses paid tools, a network connection, tracking or a server. However, only Design 3 satisfies C3, since Design 1 cannot be covered by an automated test suite at all, and Design 2 can still produce an incorrect balance through rounding and still accepts invalid amounts when the model is called directly.

Design 3 is therefore selected as the final design. It scores highest on every objective that depends on the internal structure of the code, and it is the only design that satisfies all six constraints. The scores for simplicity and responsiveness are equal across all three designs, because the user sees the same screens in each one. The cost of Design 3 is a small number of extra classes, which is a reasonable price for a design that can be tested completely.

#### 3.3.1 Components

The final design was implemented in Java 17 using the Model View Controller architecture, exactly as selected in Section 3.3. Each component has a single job, and each one is tested with the technique that suits it best. Fig. 1 shows how the components are connected, and the table below lists the purpose of each component and how it was tested.

```mermaid
flowchart LR
    U([Student]) --> V["View<br>BudgetView"]
    V --> C["Controller<br>BudgetController"]
    C --> IV["Input validator<br>InputValidator"]
    C --> M["Model<br>Budget, Category, Expense,<br>BudgetStatus"]
    C --> R{{"Repository interface<br>BudgetRepository"}}
    R --> FR["FileBudgetRepository"]
    R --> MR["InMemoryBudgetRepository<br>used by unit tests"]
    FR --> F[("Data file in the<br>user's home folder")]
    CL["Clock"] --> IV
    A["App launcher"] --> C
    A --> V
```

*Fig. 1. Block diagram of the final design, showing how the components are connected.*

| Component | Purpose | Testing method |
| --- | --- | --- |
| `BudgetView` | The window. It shows the budget summary, the expense list and the forms, and it shows warnings and errors in dialogs. It contains no rules of its own and only forwards what the user types to the controller. | Use case testing through the controller, and a manual check of the window |
| `BudgetController` | Receives every user action, checks the input with the validator, asks the model to make the change, saves the budget, and builds the message for the user. | Decision table testing, use case testing, and integration testing |
| `InputValidator` | Checks every amount, limit, date, category name and description before it reaches the model. It reads today's date from a clock that is passed in. | Equivalence class testing and boundary value testing |
| `Budget` | Holds every category and expense, and records, edits and deletes expenses while keeping each category's total correct. | Path testing, data flow testing, and integration testing |
| `Category` | Holds a spending limit and the amount spent, and decides the status of the category in one method. | Boundary value testing, decision table testing, and state transition testing |
| `Expense` | Holds one expense. It cannot be changed after it is created, so an edit replaces it. | Unit testing |
| `BudgetStatus` | The three states of a category, Under Limit, Near Limit and Over Limit. | State transition testing |
| `BudgetRepository` | The interface for saving and loading. `FileBudgetRepository` writes a text file on the user's computer, and `InMemoryBudgetRepository` keeps the budget in memory for tests. | Integration testing, using a temporary folder for the file repository |
| `App` | Starts the program and connects the real file repository, the system clock, the controller and the window. | Manual testing |

Fig. 2 shows the finished window. The budget summary at the top shows each category with its limit, the amount spent, the funds that remain and its status in colour, while the forms on the left are used to create categories and record expenses. The expense list at the bottom can be filtered by category and by date.

![Fig. 2. The main window of the Budget Expense Tracker](docs/main-window.png)

*Fig. 2. The main window of the Budget Expense Tracker running on Windows, with the Groceries category near its limit.*

Fig. 3 shows the warning that appears when an expense brings a category to 80 percent of its limit. The warning is shown in a dialog so that the user cannot miss it, and the same message stays in the status bar at the bottom of the window after the dialog is closed.

![Fig. 3. The near limit warning](docs/app-screenshot.png)

*Fig. 3. The warning shown when the food category reaches 85 percent of its limit.*

When spending passes the limit, the status turns red and the remaining funds become negative, as shown in Fig. 4. Invalid input is never saved. Instead, an error dialog explains what is wrong, as shown in Fig. 5 for an amount typed as letters.

![Fig. 4. A category over its limit](docs/over-limit.png)

*Fig. 4. A category over its limit, shown in red with negative remaining funds.*

![Fig. 5. The error shown for an invalid amount](docs/error-dialog.png)

*Fig. 5. The error dialog shown when the amount is not a number.*

#### 3.3.2 Environmental, Societal, Safety, and Economic Considerations

**Economic.** The application was built only with free and open source tools, namely Java, JUnit 5 [2], Maven and the JaCoCo coverage library [3], so the project cost nothing to develop and costs the user nothing to install or run. This satisfies constraint C1. Unlike many commercial budgeting applications, it has no subscription and no paid features, which matters for students who are already on a tight budget.

**Societal.** The application is aimed at students who are managing their own money for the first time. It uses plain language in every message, it shows the remaining funds in each category at a glance, and it warns the user at 80 percent of a limit so that there is still time to change their spending. It runs on an ordinary laptop with only the free Java runtime installed, which satisfies constraint C5, so no student is excluded by cost or hardware.

**Safety, security and ethics.** Financial data is personal, so the design keeps it entirely on the user's own computer. The application needs no account, never opens a network connection, and contains no advertising, tracking or data collection, which satisfies constraints C2 and C4. To protect the data from loss, the budget is first written to a temporary file and then moved into place, so a crash part way through saving cannot leave a half written file. If the data file is ever damaged, the application reports the exact line instead of starting with wrong balances. Money is stored with the BigDecimal type [4], so balances are always exact to the cent.

**Reliability.** The application was developed with test driven development, and the full suite of 164 test cases passes with no failures, which satisfies constraint C3. The tests also confirm that no rejected input can change a stored balance.

**Environmental and sustainability.** Because the application runs entirely on the user's own computer, it needs no server that runs all day and no cloud storage, which satisfies constraint C6. It is a small program that uses very little memory and processing power, and it can run for years on existing hardware without updates to any online service.

---

#### 3.3.3 Test Cases and Results

The test suite was designed technique by technique, following the methods described in [1], and every technique required by the project has its own test class written with JUnit 5 [2]. The full test plan, including the control flow graph, the definition use pairs, the equivalence classes, the boundary values, both decision tables, the state diagram and the use cases, is written in [TESTING.md](TESTING.md). The tests are run with the command `mvn test`, which compiles the code, runs every JUnit test and compares each actual output with its expected output.

| Technique | Test requirement | Test cases | Result |
| --- | --- | --- | --- |
| Path testing | Cover all four basis paths of `Budget.recordExpense`, whose cyclomatic complexity is 4 | 4 | 4 passed |
| Data flow testing | Cover all 13 definition use pairs of `Budget.recordExpense` (All DU Paths) | 6 | 6 passed |
| Equivalence class testing | Test one value from every valid and invalid class of the amount, date, category and description | 35 | 35 passed |
| Boundary value testing | Test just below, on and just above nine boundaries, including 80 and 100 percent of the limit | 45 | 45 passed |
| Decision table testing | Test every feasible rule of the status table and the record expense table | 9 | 9 passed |
| State transition testing | Cover all 14 transitions between Under, Near and Over Limit, plus one long sequence | 15 | 15 passed |
| Use case testing | Test the main flow and every alternate flow of use cases UC1 to UC5 | 14 | 14 passed |
| Integration testing | Integrate bottom up in four steps, from the model to the full stack with a real file | 19 | 19 passed |
| Unit testing | Tests written first during test driven development | 17 | 17 passed |
| **Total** | | **164** | **164 passed, 0 failed** |

Fig. 6 shows the full suite running in IntelliJ IDEA with every test passing, and Fig. 7 shows the coverage report produced by JaCoCo [3] when the command `mvn verify` is run.

![Fig. 6. All tests passing in IntelliJ IDEA](docs/test-results.png)

*Fig. 6. The result of running the full test suite in IntelliJ IDEA.*

![Fig. 7. The JaCoCo coverage report](docs/coverage-report.png)

*Fig. 7. The JaCoCo coverage report for the model, validation, repository and controller packages.*

To confirm that the suite can detect real faults, three faults were deliberately seeded into a copy of the code. Changing the warning threshold from 80 to 79 percent was caught by three tests, and changing the over limit check to include the limit itself was also caught by three tests. The third fault did not change the behaviour of the program at all, because a second check in the Category class still refused the value, so it was an equivalent fault.

The objectives from Section 2.2.2 were then measured against their metrics.

| Objective | Metric | Result | Met |
| --- | --- | --- | --- |
| O1 Correct | Every calculation test passes | All 164 tests pass, including every calculation of totals, remaining funds and status | Yes |
| O2 Testable | Statement coverage of the model and controller is at least 90 percent | 424 of the 430 executable lines in the model, validator, repository and controller were run by the tests, which is 98.6 percent. The six lines not reached are the private constructor of a helper class, a shortcut in an equality check, a safety check for a negative total that the other rules make impossible, and the handler for a data file that exists but cannot be read. | Yes |
| O3 Robust | No invalid input class causes an exception or changes a balance | All twelve invalid classes sent through the controller returned an error message and left the balance at $0.00 | Yes |
| O4 Simple | An expense can be recorded in three steps or fewer | Type the amount, choose the category and click Record expense, since today's date is filled in automatically | Yes |
| O5 Private | Zero network connections | The source code contains no class that opens a connection, and the only file written is the local data file | Yes |
| O6 Responsive | The display updates within one second with 1000 expenses stored | With 1020 expenses stored, the slowest of 20 timed saves, including writing the file and refreshing the lists, took 4.6 milliseconds | Yes |
| O7 Maintainable | Every public class and method is commented, and model, view and controller are in separate packages | Every public class and method has a comment, and the code is split into the packages model, view, controller, validation and repository | Yes |

Finally, every constraint from Section 2.2.3 was checked with the verification method stated there.

| Constraint | Verification result | Satisfied |
| --- | --- | --- |
| C1 Economic | The only dependency in the build file is JUnit 5, and the only plugins are free Maven and JaCoCo plugins | Yes |
| C2 Security and access | No account is needed, no network code exists, and data is stored only in a file in the user's home folder | Yes |
| C3 Reliability | The full JUnit suite reports 164 passed and 0 failed | Yes |
| C4 Ethics | No advertising, analytics or tracking library is used, and no data leaves the computer | Yes |
| C5 Societal impact | The application was launched and used on Linux and on Windows with only a free Java runtime, as shown in Fig. 2 and Fig. 3. | Yes |
| C6 Sustainability | The architecture in Fig. 1 contains no server component | Yes |

#### 3.3.4 Limitations

Although the final design meets every objective and constraint, it has several limitations. First, budgets do not reset each month, so a student who wants a monthly budget has to delete old expenses or raise the limits at the start of each month. Second, the application tracks spending only and does not record income, so it cannot show how much money is left overall. Third, the data file is stored as plain text without a password or encryption, so anyone with access to the computer can read it. Fourth, the application handles one user and one currency, and it cannot import transactions from a bank. Fifth, the window itself is tested by hand rather than by automated tests, although every action it performs goes through the controller, which is fully tested. Finally, the application was checked on Windows and Linux only, since macOS was outside the scope of constraint C5.

---

## 4 Team Work

### 4.1 Meeting 1

| | |
| --- | --- |
| **Time** | Thursday, September 10, 2026, from 3.30 pm to 4.30 pm |
| **Agenda** | Selection of the project and distribution of the first tasks |

| Team Member | Previous Task | Completion State | Next Task |
| --- | --- | --- | --- |
| Thomas Persson | N/A | N/A | Write the Introduction and the Problem Definition, Section 2.1 |
| Aldan Henry | N/A | N/A | Create the GitHub repository and research existing budgeting apps |
| Wei Wen Darren Liow | N/A | N/A | Write the business case |

### 4.2 Meeting 2

| | |
| --- | --- |
| **Time** | Friday, September 18, 2026, from 3.30 pm to 4.30 pm |
| **Agenda** | Review of the business case and Section 2.1, and distribution of the tasks for Section 2.2 |

| Team Member | Previous Task | Completion State | Next Task |
| --- | --- | --- | --- |
| Thomas Persson | Write the Introduction and the Problem Definition, Section 2.1 | 100% | Write the Constraints, Section 2.2.3 |
| Aldan Henry | Create the GitHub repository and research existing budgeting apps | 100% | Build the Gantt chart and the schedule, Section 5 |
| Wei Wen Darren Liow | Write the business case | 100% | Write the Functions and Objectives, Sections 2.2.1 and 2.2.2 |

### 4.3 Meeting 3

| | |
| --- | --- |
| **Time** | Friday, October 2, 2026, from 3.30 pm to 4.30 pm |
| **Agenda** | Review of Section 2.2, and distribution of the design tasks for Deliverable 3 |

| Team Member | Previous Task | Completion State | Next Task |
| --- | --- | --- | --- |
| Thomas Persson | Write the Constraints, Section 2.2.3 | 100% | Write Design 1 and its deficiencies, Section 3.1 |
| Aldan Henry | Build the Gantt chart and the schedule, Section 5 | 100% | Write Design 2 and its remaining deficiencies, Section 3.2 |
| Wei Wen Darren Liow | Write the Functions and Objectives, Sections 2.2.1 and 2.2.2 | 100% | Write Design 3 and the decision matrix, Section 3.3 |

### 4.4 Meeting 4

| | |
| --- | --- |
| **Time** | Friday, October 16, 2026, from 3.30 pm to 4.30 pm |
| **Agenda** | Review of Deliverable 3, and distribution of the implementation tasks |

| Team Member | Previous Task | Completion State | Next Task |
| --- | --- | --- | --- |
| Thomas Persson | Write Design 1 and its deficiencies, Section 3.1 | 100% | Implement the model classes with test driven development |
| Aldan Henry | Write Design 2 and its remaining deficiencies, Section 3.2 | 100% | Implement the window and the launcher |
| Wei Wen Darren Liow | Write Design 3 and the decision matrix, Section 3.3 | 100% | Set up the Maven project, and implement the controller, the validator and the repositories |

### 4.5 Meeting 5

| | |
| --- | --- |
| **Time** | Friday, November 20, 2026, from 3.30 pm to 4.30 pm |
| **Agenda** | Review of the implementation, and distribution of the testing and documentation tasks |

| Team Member | Previous Task | Completion State | Next Task |
| --- | --- | --- | --- |
| Thomas Persson | Implement the model classes with test driven development | 100% | Path testing, data flow testing and state transition testing |
| Aldan Henry | Implement the window and the launcher | 100% | Use case testing, integration testing and the manual check of the window |
| Wei Wen Darren Liow | Set up the Maven project, and implement the controller, the validator and the repositories | 100% | Boundary value, equivalence class and decision table testing, TESTING.md and Section 3.3 |

### 4.6 Meeting 6

| | |
| --- | --- |
| **Time** | Sunday, December 6, 2026, from 10.30 pm to 11.00 pm |
| **Agenda** | Review of Deliverable 4, and distribution of the final review tasks before the final submission |

| Team Member | Previous Task | Completion State | Next Task |
| --- | --- | --- | --- |
| Thomas Persson | Path testing, data flow testing and state transition testing | 100% | Refresh the window before warnings appear, add screenshots of the over limit and error states, and expand the README |
| Aldan Henry | Use case testing, integration testing and the manual check of the window | 100% | Run the full test suite and the JaCoCo coverage report, and add both screenshots as evidence |
| Wei Wen Darren Liow | Boundary value, equivalence class and decision table testing, TESTING.md and Section 3.3 | 100% | Update the report for the final review, check the repository, and make the final submission |


---

## 5 Project Management

The Gantt chart below shows every task on a timeline, with finished tasks shaded and the tasks on the critical path marked in red.

```mermaid
gantt
    title Budget Expense Tracker Project Schedule
    dateFormat YYYY-MM-DD
    axisFormat %b %d
    section Planning
    T1 Team and project selection      :done, crit, t1, 2026-09-08, 3d
    T2 Business case                   :done, t2, after t1, 6d
    T3 Problem definition              :done, crit, t3, after t1, 7d
    T4 Design requirements             :done, crit, t4, after t2 t3, 7d
    section Design
    T5 Solution 1                      :done, crit, t5, after t4, 7d
    T6 Solution 2                      :done, crit, t6, after t5, 7d
    T7 Repository and project setup    :done, t7, after t4, 7d
    T8 Final design selection          :done, crit, t8, after t6, 7d
    section Implementation
    T9 Model with TDD                  :done, crit, t9, after t7 t8, 21d
    T10 Controller                     :done, crit, t10, after t9, 7d
    T11 View                           :done, t11, after t9, 10d
    section Testing
    T12 Path and data flow             :done, t12, after t9, 14d
    T13 Black box testing              :done, crit, t13, after t10, 14d
    T14 Integration testing            :done, t14, after t10 t11, 7d
    T15 Use case testing               :done, t15, after t11, 7d
    section Reporting
    T16 TESTING.md and Section 3.3     :done, crit, t16, after t12 t13 t14 t15, 7d
    T17 Final review and submission    :done, crit, t17, after t16, 4d
```

The table below lists the same tasks with their predecessors, their duration and their slack. Slack is the number of days a task can be delayed without delaying the final submission, so a task with zero slack lies on the critical path.

| ID | Task | Predecessors | Duration | Slack | Status |
| --- | --- | --- | --- | --- | --- |
| T1 | Form the team and select the project | None | 3 days | 0 days | Complete |
| T2 | Write the business case | T1 | 6 days | 1 day | Complete |
| T3 | Write the problem definition, Section 2.1 | T1 | 7 days | 0 days | Complete |
| T4 | Write the design requirements, Section 2.2 | T2, T3 | 7 days | 0 days | Complete |
| T5 | Design Solution 1, Section 3.1 | T4 | 7 days | 0 days | Complete |
| T6 | Design Solution 2, Section 3.2 | T5 | 7 days | 0 days | Complete |
| T7 | Set up the repository, the Java project and JUnit | T4 | 7 days | 14 days | Complete |
| T8 | Select the final design, Solution 3 | T6 | 7 days | 0 days | Complete |
| T9 | Implement the model with test driven development | T7, T8 | 21 days | 0 days | Complete |
| T10 | Implement the controller | T9 | 7 days | 0 days | Complete |
| T11 | Implement the view | T9 | 10 days | 4 days | Complete |
| T12 | Path and data flow testing | T9 | 14 days | 7 days | Complete |
| T13 | Boundary value, equivalence class, decision table and state transition testing | T10 | 14 days | 0 days | Complete |
| T14 | Integration testing | T10, T11 | 7 days | 4 days | Complete |
| T15 | Use case testing | T11 | 7 days | 4 days | Complete |
| T16 | Write TESTING.md and Section 3.3 | T12, T13, T14, T15 | 7 days | 0 days | Complete |
| T17 | Final review and submission | T16 | 4 days | 0 days | Complete |

The critical path is therefore T1, T3, T4, T5, T6, T8, T9, T10, T13, T16 and T17. Any delay to one of these tasks moves the final submission by the same amount, so the team reviews its progress on these tasks at every weekly meeting. Every task, including the final review and submission in T17, is now complete, and the project finished on schedule for the final submission on December 7.


---

## 6 Conclusion and Future Work

The team designed, built and tested a Budget Expense Tracker that lets a student set spending limits for budget categories, record expenses against them, see the remaining funds at any time, and receive a warning at 80 percent of a limit and again when the limit is passed. All ten functions from Section 2.2.1 were implemented. Through three design iterations, the architecture was refined from a single window class into a Model View Controller design with a separate validator, a repository interface, exact money values and an explicit set of states, and each change was made specifically to improve testability. As a result, every testing technique required by the project has a clear target, and the final suite of 164 test cases passes completely while covering 98.6 percent of the executable lines outside the window. All seven objectives and all six constraints were met.

Several improvements would make the application more useful in the future. Budgets could reset automatically at the start of each month, and income could be recorded alongside expenses so that the student sees their overall balance. The data file could be protected with a password and encryption, and recurring expenses such as rent could be entered once and repeated automatically. Charts of spending over time would make trends easier to see, and the window could be covered by automated interface tests rather than manual checks. Each of these features could be added without changing the existing tests, because the design keeps the rules, the storage and the interface separate.

---

## 7 References

[1] P. C. Jorgensen and B. DeVries, *Software Testing: A Craftsman's Approach*, 5th ed. Boca Raton, FL, USA: CRC Press, 2021.

[2] The JUnit Team, "JUnit 5 User Guide." [Online]. Available: https://junit.org/junit5/docs/current/user-guide/

[3] Mountainminds GmbH and Contributors, "JaCoCo Java Code Coverage Library." [Online]. Available: https://www.jacoco.org/jacoco/

[4] Oracle, "Class BigDecimal," Java SE 17 API Documentation. [Online]. Available: https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/math/BigDecimal.html

---

## 8 Appendix

### 8.1 How to Install and Run the Application

The application needs the free Java Development Kit, version 17 or newer, and Apache Maven. Both are available for Windows and Linux at no cost.

1. Download or clone this repository, and open a terminal in the project folder.
2. Run the tests with the command below. All 164 tests should pass.

   ```
   mvn test
   ```

3. Build and start the application with the commands below.

   ```
   mvn package
   java -jar target/budget-expense-tracker-1.0.0.jar
   ```

4. The application can also be started from an IDE such as IntelliJ IDEA or Eclipse by opening the project as a Maven project and running the class `ca.uregina.budgettracker.App`.

The data is saved automatically after every change in a folder called `BudgetExpenseTracker` inside the user's home folder. To use a different data file, give its path when starting the application, for example `java -jar target/budget-expense-tracker-1.0.0.jar mydata.txt`.

### 8.2 How to Use the Application

1. **Create a category.** Type a name, such as Groceries, and a limit, such as 400, in the New category form, then click Add category.
2. **Record an expense.** Type the amount, check the date, which is filled in with today's date, choose the category, add a description if you like, and click Record expense. A warning appears when the category reaches 80 percent of its limit and again if it goes over.
3. **Check the summary.** The Budget summary table shows each category's limit, the amount spent, the funds that remain and its status in green, orange or red.
4. **Edit or delete an expense.** Select an expense in the Expenses list, then click Edit expense or Delete expense. The category totals update straight away.
5. **Change or delete a category.** Select a category in the summary, then click Change limit or Delete category. Deleting a category also deletes its expenses.
6. **Filter the expense list.** Choose a category, type a start date and an end date if needed, and click Apply filter.

### 8.3 Project Structure

| Folder or file | Contents |
| --- | --- |
| `src/main/java/ca/uregina/budgettracker/model` | Budget, Category, Expense, BudgetStatus and Money |
| `src/main/java/ca/uregina/budgettracker/validation` | InputValidator and ValidationResult |
| `src/main/java/ca/uregina/budgettracker/repository` | The repository interface and its file and memory versions |
| `src/main/java/ca/uregina/budgettracker/controller` | BudgetController and the result classes passed to the view |
| `src/main/java/ca/uregina/budgettracker/view` | The Swing window |
| `src/test/java/ca/uregina/budgettracker` | The test suite, with one folder for each testing technique |
| `TESTING.md` | The test plan |
| `pom.xml` | The Maven build file |
