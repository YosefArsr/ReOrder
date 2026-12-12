# ReOrder — Student Grades System

A JavaFX desktop application for managing teachers, students, grades and academic reports, with role-based workflows and encrypted local storage. No database server is required.

**Java 21 · JavaFX 21.0.8 · Maven · FXML · CSS**

## Project Origin and Development

ReOrder is a reorganized, refactored, and enhanced version of a university software project originally developed collaboratively by Section 4, Group 8, as part of the Advanced Programming course.

### Original project contributors

- مروان باسم ظفر
- فراس خالد ابن الجعيد
- عمار عادل العميري
- يوسف محمد محمودي
- أحمد موسى النعمي

### Subsequent redevelopment and AI disclosure

The subsequent restructuring, refactoring, and enhancement of ReOrder were carried out through **human-directed, AI-assisted software development**, under the direction and supervision of **Youssef Mohamed Mahmoudi (يوسف محمد محمودي)**.

Artificial intelligence was used as a software development tool to assist with code analysis, refactoring, architectural improvements, security enhancements, interface redesign, feature implementation, testing, build configuration, and technical documentation. The redevelopment objectives, requirements, design directions, and review were guided by Youssef. AI-assisted work and verification remain subject to the limitations documented in this README.

### Acknowledgments

Credit is given to all five original contributors for their collaborative university project, which provided the foundation for ReOrder. The subsequent enhancements represent a separate development effort under Youssef's direction and should not be attributed collectively to the original group.

## Overview

ReOrder evolved from a compact, fixed-size classroom application into a structured desktop project with adaptive layouts, light and dark themes, account management, encrypted records and activity history. The student data model is independent of graphical selection controls, allowing data and security logic to be used and tested without JavaFX.

- **Administrator:** register and delete teachers, review student counts and passing rates, change account names, change the administrator password and inspect account activity.
- **Teacher:** add students, edit grades (0–100), select and delete records, view reports, change their password with administrator approval and review their own activity.
- **Reports:** total students, highest and lowest grades, average grade, pass and fail rates; the passing threshold remains 60.

## Original and current project comparison

ReOrder extends the original university application while preserving its core purpose: managing teachers, students, grades and academic reports. The comparison covers the user interface, functionality, security, data management, software architecture and testing.

| Area | Original project | ReOrder |
| --- | --- | --- |
| Window layout | Fixed-size, non-resizable scenes | Resizable windows, full-screen support, F11 to enter full screen, Esc to exit, retained window size and scrolling where needed |
| Visual design | Light interface with per-view styling and fixed positions | Shared header, centered form cards, adaptive dashboard and report layouts, shared CSS, and light and dark themes |
| Administrator dashboard | Teacher management and passing-rate statistics | Teacher management, statistics, account selection, activity history, account renaming and password management |
| Teacher dashboard | Student and grade management, reports and logout | Student and grade management, reports, personal activity history and password management |
| Reports | Text-based statistics | Statistical metric cards in a responsive grid |
| Authentication | Plaintext passwords and direct comparison | PBKDF2-HMAC-SHA256 password hashing; teacher credentials are also stored in recoverable encrypted form for administrator access |
| Student records | Plaintext local records | Teacher-specific records encrypted using AES-256-GCM |
| Account management | No dedicated rename or password-change workflow | Administrator-only account renaming; administrators can change their own passwords, and teachers can change theirs with administrator approval; affected data is re-encrypted |
| Activity history | No persistent activity log | Encrypted per-account history of successful actions |
| Data persistence | Direct local-file writes | Staged file replacement and recovery for record and account changes, designed for a single running instance |
| Project organization | Java and FXML files together in the default package | Maven source and resource layout with dedicated controller, handler, model and exception packages |
| Student data model | Student data coupled with JavaFX checkbox controls | A plain Java data model containing only student ID, name, grade and assigned teacher, independent of JavaFX |
| Student selection | Checkbox controls stored inside student objects | Controller-managed selection using `CheckBoxTableCell` and `BooleanProperty`, associated with student objects rather than row positions; selection is temporary and not persisted |
| Student deletion | Displayed rows removed before saving | A filtered copy is saved before updating the displayed list, avoiding premature removal if the save reports an error |
| Testing | No included regression harness | Model, password, activity and graphical regression harnesses; model and persistence tests can run using the JDK alone |

## Screenshots — before and after

Each row illustrates the evolution of the interface by comparing the original screen with the corresponding light and dark views of ReOrder. The screenshots illustrate visual design and workflows rather than serving as evidence of runtime verification.

### Login

| Original | Current — light | Current — dark |
| --- | --- | --- |
| ![Original login form](docs/screenshots/legacy-login.png) | ![Current centered login card, light](docs/screenshots/current-login-light.png) | ![Current centered login card, dark](docs/screenshots/current-login-dark.png) |

The new shared header and centered form replace the original fixed-size layout.

### Administrator dashboard

| Original | Current — light | Current — dark |
| --- | --- | --- |
| ![Original administrator dashboard](docs/screenshots/legacy-admin-dashboard.png) | ![Current administrator dashboard, light](docs/screenshots/current-admin-dashboard-light.png) | ![Current administrator dashboard, dark](docs/screenshots/current-admin-dashboard-dark.png) |

Teacher statistics and the original account actions remain, alongside activity and account controls. The visible password column is an inherited security limitation, not a new security feature. The screenshots use public demo credentials.

### Register teacher

| Original | Current — light | Current — dark |
| --- | --- | --- |
| ![Original teacher registration form](docs/screenshots/legacy-register-teacher.png) | ![Current teacher registration form, light](docs/screenshots/current-register-teacher-light.png) | ![Current teacher registration form, dark](docs/screenshots/current-register-teacher-dark.png) |

Registration now uses a bounded form and masks passwords during entry.

### Teacher dashboard

| Original | Current — light | Current — dark |
| --- | --- | --- |
| ![Original teacher dashboard](docs/screenshots/legacy-teacher-dashboard.png) | ![Current teacher dashboard, light](docs/screenshots/current-teacher-dashboard-light.png) | ![Current teacher dashboard, dark](docs/screenshots/current-teacher-dashboard-dark.png) |

The new dashboard preserves student and grade actions and adds a personal activity history and password change.

### Add student

| Original | Current — light | Current — dark |
| --- | --- | --- |
| ![Original add-student form](docs/screenshots/legacy-add-student.png) | ![Current add-student form, light](docs/screenshots/current-add-student-light.png) | ![Current add-student form, dark](docs/screenshots/current-add-student-dark.png) |

The form retains its original purpose and fields while using the shared form styling.

### Add or edit grades

| Original | Current — light | Current — dark |
| --- | --- | --- |
| ![Original grade editor](docs/screenshots/legacy-add-edit-grades.png) | ![Current grade editor, light](docs/screenshots/current-add-edit-grades-light.png) | ![Current grade editor, dark](docs/screenshots/current-add-edit-grades-dark.png) |

### View students

| Original | Current — light | Current — dark |
| --- | --- | --- |
| ![Original student table with selection column](docs/screenshots/legacy-view-students.png) | ![Current student table, light](docs/screenshots/current-view-students-light.png) | ![Current student table, dark](docs/screenshots/current-view-students-dark.png) |

The table still provides Select, Student ID, Student Name, Grade, Status and Delete Selected. Selection is managed by the controller independently of the student data model.

### Academic reports

| Original | Current — light | Current — dark |
| --- | --- | --- |
| ![Original statistics page](docs/screenshots/legacy-view-reports.png) | ![Current report cards, light](docs/screenshots/current-view-reports-light.png) | ![Current report cards, dark](docs/screenshots/current-view-reports-dark.png) |

The existing calculations are retained, but displayed in separate metric cards.

## New account-management workflows

### Activity selection and account rename

| Select an account | Rename dialog |
| --- | --- |
| ![Administrator account selector expanded](docs/screenshots/current-admin-account-selector.png) | ![Administrator change-name dialog](docs/screenshots/current-admin-change-name-dialog.png) |

Administrators can select an account to inspect activity and rename the login username. A rename preserves the password and re-encrypts records associated with the old username.

### Change password

| Administrator | Teacher — light | Teacher — dark |
| --- | --- | --- |
| ![Administrator password-change form](docs/screenshots/current-admin-change-password-light.png) | ![Teacher password-change form with administrator approval, light](docs/screenshots/current-teacher-change-password-light.png) | ![Teacher password-change form with administrator approval, dark](docs/screenshots/current-teacher-change-password-dark.png) |

Teacher password rotation requires administrator approval because of the inherited recoverable-credential design. The administrator changes their own password without that extra approval field. Successful changes require signing in again.

## Project architecture

```text
ReOrder/
├── pom.xml                         Maven build and JavaFX dependencies
├── README.md                       Project overview and comparison
├── Data/                           Ready-to-use demonstration dataset
│   ├── users.txt                   Demo user accounts
│   ├── students.txt                Encrypted student records
│   └── activity.txt                Encrypted activity logs
├── docs/
│   └── screenshots/               Original and current interface screenshots
├── src/main/
│   ├── java/
│   │   ├── Launcher.java           Application entry point
│   │   ├── Main.java               JavaFX application lifecycle
│   │   ├── controller/             UI interactions, navigation and selection
│   │   ├── handlers/               Persistence, encryption and account management
│   │   ├── model/                  Plain data models (StudentModel and TeacherModel)
│   │   └── exceptions/             Input-validation exception
│   └── resources/
│       ├── CSS/                    Common, light and dark styles
│       └── FXML/                   Nine view definitions
└── tests/                          Standalone regression test harnesses
```

The design follows an MVC-style separation of responsibilities. FXML and CSS describe the view; controllers handle interactions; models represent data; handlers manage persistence, cryptography and session/account operations. The architecture is not a formal MVC framework.


### Demo accounts

ReOrder comes with a ready-to-use demonstration dataset stored in the `Data/` directory, containing one administrator, three teachers, 45 students, and 99 activity records.

| Role | Username | Password | Students |
| --- | --- | --- | ---: |
| Administrator | `Ahmed` | `admin123` | — |
| Teacher | `Mohamed` | `teacher123` | 15 |
| Teacher | `Omar` | `omar123` | 15 |
| Teacher | `Sara` | `sara123` | 15 |

All demonstration data is synthetic and intended for exploring the application's features, including student management, academic reports, encrypted storage, and activity history.

#### Starting with a clean dataset

To remove the demonstration data and start from scratch, close the application, delete the `Data/` directory, and restart the application.

ReOrder will automatically recreate the directory with the default administrator (`Ahmed`) and teacher (`Mohamed`) accounts, without any student records.

**Important:** Back up any personal data before deleting the directory. The included credentials are publicly available and intended exclusively for demonstration purposes. Never publish real user data or private credentials.


## Getting started

Requirements: JDK 21 or a compatible newer JDK, Apache Maven, a graphical desktop and internet access on the first build. Maven downloads JavaFX; a separate SDK is not necessary.

Open the folder containing `pom.xml` in VS Code (the [Extension Pack for Java](https://marketplace.visualstudio.com/items?itemName=vscjava.vscode-java-pack) is useful), then run:

```powershell
java -version
mvn -version
mvn clean javafx:run
```

To compile and package without launching:

```powershell
mvn clean package
```

Launch through the JavaFX Maven plugin.

## Verification

| Check | Result |
| --- | --- |
| Student model regression | 4/4 passed, JDK 21 |
| Password-change regression | 22/22 passed, JDK 21 |
| Activity and account-name regression | 21/21 passed, JDK 21 |
| FXML XML syntax and screenshot links | Checked statically |
| Complete Maven build and JavaFX rendering | Not verified by the documented tests |
| Graphical selection, sorting and deletion regression | Included in `UiRegression.java`; not executed |

The 47 passing checks were executed through standalone Java regression programs. They are not integrated into the standard `mvn test` lifecycle.

## Security and known limitations

ReOrder is an educational application, not a production-ready student information system. The administrator can still recover and view teacher passwords; deterministic username-derived salts, 65,536 PBKDF2 iterations, public demo credentials and the local trust model are inherited limitations. Activity payloads are encrypted, but local logs are not tamper-proof. Staged recovery is designed for one running instance, not guaranteed power-loss durability or concurrent writers. Back up `Data/` with the application closed.

At the captured window size, the administrator Change Name button label appears truncated. The screenshots do not establish accessibility compliance or comprehensive runtime testing.
