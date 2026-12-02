# Campus Course & Records Manager (CCRM)

## Project Overview

A Java application to manage students, instructors, courses, enrollments, grades and transcripts, with CSV import/export and timestamped backups. It ships with two front ends that share the same service layer:

- **Desktop app (Swing + AWT + NIO.2)**: a modern GUI with a dashboard, searchable tables, live GPA, transcripts you can export, copy or print, backups with restore, and file watching.
- **Console app**: the original menu-driven CLI.

![CCRM desktop app: dashboard](docs/screenshots/dashboard.png)

## How to Run

**Requirements:** JDK 8 or newer (tested with JDK 8 target on JDK 17). Check with `java -version` and `javac -version`.

Open a terminal **in the project root folder** (the folder containing `src/`, `data/` and this README) and run:

```bash
# Desktop app (recommended)
javac -encoding UTF-8 -d out -sourcepath src src/edu/ccrm/gui/GuiMain.java
java -cp out edu.ccrm.gui.GuiMain

# Console app
javac -encoding UTF-8 -d out -sourcepath src src/edu/ccrm/cli/Main.java
java -cp out edu.ccrm.cli.Main
```

No external libraries or build tool are needed; everything uses the JDK.

These commands work the same in Command Prompt, PowerShell, Git Bash, macOS and Linux.

> **Important:** always run the program from the project root. The app reads sample data from `data/`, writes backups to `backups/` and loads its fonts from `assets/fonts/`, all relative to the folder you start it from.

### Desktop app at a glance

The UI uses a calm palette: **powder blue** for navigation and table headers, **soft lavender white** for the canvas, and **warm sunset peach** for primary actions, highlights, charts and GPA figures. All icons, charts, the logo and the rounded components are drawn with Java2D, so there are no image files.

**Typography:** the UI uses the [Inter](https://rsms.me/inter/) typeface, bundled in `assets/fonts/` (SIL Open Font License, see `assets/fonts/LICENSE.txt`) so it looks the same on every machine without installing anything. It's loaded at startup by `InterFont.java` with `Font.createFont` and registered with AWT's `GraphicsEnvironment`. If the folder is missing (for example when you start the app from a different directory), the app falls back to the system font and prints a note to the console.

| Students | Enrollments & Grades | Transcripts |
|---|---|---|
| ![Students screen](docs/screenshots/students.png) | ![Enrollments and grades screen](docs/screenshots/enrollments.png) | ![Transcript screen](docs/screenshots/transcript.png) |

<sub>Screenshots use fictional demo data.</sub>

| Screen | What you can do |
|---|---|
| **Dashboard** | Headline counts, courses-by-department and grade-distribution charts, top performers, quick actions |
| **Students** | Search by name/email/reg. no/ID, filter by status, add, edit, deactivate/reactivate, jump to enrollments or transcript |
| **Instructors** | Add/edit faculty and see the courses each one teaches |
| **Courses** | Filter by department and semester, add/edit courses, assign instructors |
| **Enrollments & Grades** | Pick a student, enroll them in courses, record grades (double-click a row), see GPA update live |
| **Transcripts** | A formatted transcript with GPA and standing; **Export .txt**, **Copy** to the clipboard, or **Print** |
| **Data & Backups** | Save, reload, import/export any CSV, create timestamped backups, restore a backup, activity log |

Handy details: the data folder loads automatically on start; `Ctrl+S` saves, `Ctrl+1`-`Ctrl+7` switch screens and `Ctrl+N` adds a record on the Students, Instructors and Courses screens. Right-click a table row for its actions. The app warns about unsaved changes when you close it, and if a CSV in `data/` is edited by another program while the app is open, a banner offers to reload it.

### Quick start (console app)

1. Start the app and choose **5. File Operations → 1. Load All Sample Data**. This imports `data/instructors.csv`, `data/students.csv` and `data/courses.csv` (instructors are loaded first so courses can be linked to them).
2. Go back and try **2. Manage Courses → 2. List All Courses**, then **4. Manage Enrollment & Grades** to enroll a student, record a grade and view a transcript.
3. Use **5. File Operations → 8. Create Backup** to copy `data/` into `backups/backup_<timestamp>/`.

When prompted for a file path during import/export, press **Enter** to use the default file in `data/`.

### Data file formats (CSV, no header row)

| File | Columns |
|---|---|
| `data/students.csv` | `id,fullName,email,regNo,status` (status = `ACTIVE` / `INACTIVE`) |
| `data/instructors.csv` | `id,fullName,email` |
| `data/courses.csv` | `code,title,credits,instructorId,semester,department` (`instructorId` may be empty; semester = `FALL` / `SPRING` / `SUMMER`) |
| `data/enrollments.csv` | `studentId,courseCode,grade` (grade may be empty; `S`/`A`/`B`/`C`/`D`/`F`). Written by the desktop app so grades are kept between runs |

Invalid or duplicate lines are skipped with a message instead of stopping the import. Values must not contain commas.

### Behaviour notes

- Invalid input (letters where a number is expected, unknown semester or grade) is rejected and you are asked again; the program does not crash.
- Duplicate student IDs, instructor IDs and course codes are rejected, and a student cannot be enrolled in the same course twice. INACTIVE students cannot be enrolled.
- A new enrollment has no grade (`N/A`) until one is recorded; GPA is calculated from graded courses only.
- If you enter an instructor ID that does not exist while adding a course or assigning an instructor, you are offered the chance to add that instructor on the spot.
- All data is kept in memory. In the console app, use Export (or Backup) to save it before exiting; in the desktop app press **Save** (`Ctrl+S`).
- The desktop app saves each file to a temporary file and then moves it into place (`Files.move` with `ATOMIC_MOVE`), so a crash mid-save never leaves a half-written CSV.

## Architecture

```
src/edu/ccrm
├── domain/    Student, Instructor, Course, Enrollment, enums       (model)
├── service/   *Service interfaces + *ServiceImpl                   (business rules)
├── io/        CSV import/export and backups using NIO.2            (persistence)
├── config/    AppConfig singleton (data & backup folder paths)
├── cli/       Console front end
└── gui/       Desktop front end
    ├── GuiMain, MainFrame       entry point, window, sidebar navigation, shortcuts
    ├── AppContext               owns services, change events, atomic saves, activity log
    ├── DataFolderWatcher        NIO.2 WatchService on the data folder (debounced)
    ├── theme/Theme, InterFont   colour palette, bundled Inter font, Swing UI defaults
    ├── components/              RoundedPanel, ModernButton, ModernTextField, custom
    │                            ScrollBar/ComboBox UIs, Tables, BarChart, StatCard,
    │                            Toast, StyledDialog/FormDialog, vector Icons
    └── views/                   one class per screen (RecordsView is the shared
                                 search + table base for Students/Instructors/Courses)
```

Both front ends call the same service interfaces, so business rules (duplicate checks, INACTIVE students can't enroll, GPA over graded courses only) live in one place.

## Evolution of Java

| Version | Release Date | Key Features |
|---|---|---|
| JDK 1.0 | 1996-01-23 | Initial release |
| JDK 1.1 | 1997-02-19 | Inner classes, JDBC, RMI, Reflection |
| J2SE 1.2 | 1998-12-08 | Swing, Collections Framework, JIT Compiler |
| J2SE 1.3 | 2000-05-08 | HotSpot JVM, JNDI |
| J2SE 1.4 | 2002-02-06 | Regular expressions, non-blocking I/O, assertions |
| Java SE 5 | 2004-09-30 | Generics, annotations, autoboxing, enums, varargs |
| Java SE 6 | 2006-12-11 | Performance improvements, scripting support |
| Java SE 7 | 2011-07-28 | try-with-resources, diamond operator, switch on strings |
| Java SE 8 | 2014-03-18 | Lambda expressions, Stream API, new Date-Time API |
| Java SE 9 | 2017-09-21 | Module system (Project Jigsaw), JShell |
| Java SE 10 | 2018-03-20 | Local variable type inference (var) |
| Java SE 11 | 2018-09-25 | Standardized HTTP client, ZGC |
| Java SE 17 | 2021-09-14 | Sealed classes, pattern matching for switch |
| Java SE 21 | 2023-09-19 | Virtual threads, record patterns |

## Java ME vs SE vs EE

| Edition | Full Name | Purpose | Use Cases |
|---|---|---|---|
| Java SE | Standard Edition | Core Java platform for general-purpose applications | Desktop, server, and console applications |
| Java EE | Enterprise Edition | For large-scale, distributed, and web applications | Web services, enterprise applications, and backend systems |
| Java ME | Micro Edition | For resource-constrained and embedded devices | Mobile phones, set-top boxes, and IoT devices |

## JDK/JRE/JVM Explanation

| Component | Full Name | Description |
|---|---|---|
| JVM | Java Virtual Machine | An abstract machine that executes Java bytecode. It provides a platform-independent way of executing code. |
| JRE | Java Runtime Environment | The part of the JDK that provides the minimum requirements for executing a Java application. It includes the JVM, core classes, and supporting files. |
| JDK | Java Development Kit | A software development kit that provides the tools and libraries necessary to develop, compile, and run Java applications. It includes the JRE and development tools like the compiler and debugger. |

## Windows Install Steps

1.  **Download the JDK 8 Installer:**
    *   Go to the [Oracle Java SE 8 Archive Downloads page](https://www.oracle.com/java/technologies/javase/javase-jdk8-downloads.html).
    *   Accept the license agreement and download the Windows x64 installer (`.exe` file).
2.  **Run the Installer:**
    *   Double-click the downloaded `.exe` file to start the installation.
    *   Follow the on-screen prompts and accept the default settings.
3.  **Set Environment Variables:**
    *   Open **System Properties** -> **Advanced system settings** -> **Environment Variables**.
    *   Under **System variables**, click **New...**.
    *   Set **Variable name** to `JAVA_HOME` and **Variable value** to the JDK installation path (e.g., `C:\Program Files\Java\jdk1.8.0_XXX`).
    *   Edit the **Path** variable and add `%JAVA_HOME%\bin`.
4.  **Verify Installation:**
    *   Open a new Command Prompt and run `java -version` and `javac -version`.
    *   You should see the installed Java version.

## Eclipse Setup Steps

1.  **Install Eclipse:**
    *   Download and install the "Eclipse IDE for Java Developers" from the [Eclipse website](https://www.eclipse.org/downloads/).
2.  **Create a New Java Project:**
    *   Go to **File** -> **New** -> **Java Project**.
    *   Enter a project name (e.g., `CCRM`).
    *   Select "Use an execution environment JRE" and choose `JavaSE-1.8`.
3.  **Import Existing Source Code:**
    *   Right-click on the `src` folder in the Project Explorer.
    *   Select **Import...** -> **General** -> **File System**.
    *   Browse to the `src` directory of the CCRM project and select the `edu` folder.
4.  **Run the Application:**
    *   Right-click on `GuiMain.java` (desktop app) or `Main.java` (console app) in the Package Explorer.
    *   Select **Run As** -> **Java Application**.

## Syllabus Topic Mapping

| Syllabus Topic | File/Class/Method |
|---|---|
| Object-Oriented Programming | `Person.java`, `Student.java`, `Course.java`, `Instructor.java` |
| Encapsulation | Private fields and public getters/setters in domain classes |
| Inheritance | `Student` and `Instructor` classes extend `Person` |
| Polymorphism | `View` subclasses (each screen overrides `refresh()`, `title()`, `icon()`); service interfaces with swappable implementations |
| Abstraction | `Person` class is an abstract representation of a person |
| Interfaces | `StudentService.java`, `CourseService.java`, etc. and their `...Impl` classes |
| Collections Framework | `List`, `ArrayList` used in `Student.java`, `CliMenu.java`, etc. |
| Exception Handling | `try-catch` in `BackupServiceImpl.java`, `ImportExportServiceImpl.java`, and input validation helpers in `CliMenu.java` |
| File I/O | `ImportExportServiceImpl.java`, `BackupServiceImpl.java` |
| Enums | `Semester.java`, `Grade.java`, `StudentStatus.java` |
| Switch Statement | `CliMenu.java` for menu navigation |
| Singleton Pattern | `AppConfig.java` |
| Java Swing | `gui/views/*`, `MainFrame.java`: `JTable` + `TableRowSorter`/`RowFilter`, `CardLayout`, `JLayeredPane` toasts, custom `ComponentUI` delegates (`ModernScrollBarUI`, `ModernComboBoxUI`), `SwingWorker` |
| AWT / Java2D | Custom painting with `Graphics2D`, `GradientPaint`, `AlphaComposite` (`RoundedPanel`, `BarChart`, `Icons`, `Toast`); native `FileDialog`; clipboard (`Toolkit`, `StringSelection`); printing; `Desktop.open` |
| NIO.2 | `Files`/`Path` readers and writers, atomic save with `Files.move(..., ATOMIC_MOVE)` (`AppContext`), `Files.walk` + `BasicFileAttributes` (`BackupServiceImpl`), `WatchService` (`DataFolderWatcher`) |
| Concurrency | `SwingWorker` for backups, the watcher on a daemon thread, results handed back to the Swing event thread |
| Design patterns | Observer (`AppContext` change listeners), Template Method (`RecordsView`), Strategy-style column definitions (`ListTableModel.Column`) |

## Notes

- To enable assertions, use the `-ea` flag when running the application from the project root: `java -ea -cp out edu.ccrm.cli.Main`.