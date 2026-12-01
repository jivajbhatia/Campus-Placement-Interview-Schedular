# Campus Placement Interview Scheduler (`JAVA-P078`)

A menu-driven Java + MySQL console application built for 3rd-semester B.Tech CSE coursework to manage campus placement drives, recruiting companies, job roles, interview panels, student applications, conflict-free interview scheduling, status tracking, and analytical reports.

---

## Project Structure

```text
Jivaj/
├── .project                             # Eclipse project metadata
├── .classpath                           # Eclipse build path (src/, bin/, lib/mysql-connector-j-9.1.0.jar)
├── .settings/
│   └── org.eclipse.jdt.core.prefs       # Eclipse Java 17 compiler preferences
├── config/
│   └── db.properties                    # MySQL JDBC URL, username, password
├── lib/
│   └── mysql-connector-j-9.1.0.jar      # MySQL Connector/J JDBC driver
├── sql/
│   └── campus_placement_schema.sql      # Complete DDL schema + sample seed data
├── src/
│   ├── model/                           # Domain entities, enums, OOP interfaces & inheritance
│   ├── exception/                       # Custom checked exception hierarchy
│   ├── database/                        # JDBC configuration & connection manager
│   ├── utility/                         # Validators, Comparators, Generics, File I/O, FunctionalInterface
│   ├── dao/                             # JDBC PreparedStatement CRUD & transactional DAOs
│   ├── service/                         # Business rules, Stream API reports, background threads
│   └── main/                            # Menu-driven console UI & entry point
├── bin/                                 # Compiled .class files
├── reports/                             # Generated placement reports & notification logs
├── README.md
└── VIVA_PREPARATION.md
```

---

## Prerequisites & Database Setup

- **Java JDK:** Java 17 or higher (verified compiling targeting `--release 17` with Temurin JDK 25).
- **MySQL:** MySQL Server 8.x or 9.x (verified on local MySQL `9.7.1`).
- **JDBC Driver:** Included in `lib/mysql-connector-j-9.1.0.jar` and already linked in `.classpath`.

### 1. Initialize the MySQL Database

Run the SQL script to create `campus_placement_db`, all 8 relational tables, and sample data:

```bash
mysql -u root < sql/campus_placement_schema.sql
```

*(If your MySQL `root` user has a password, run `mysql -u root -p < sql/campus_placement_schema.sql` and update `db.password` in `config/db.properties`.)*

### 2. Import and Run in Eclipse IDE

1. Open **Eclipse IDE**.
2. Go to **File -> Import...**
3. Select **General -> Existing Projects into Workspace** and click **Next**.
4. Click **Browse...** next to *Select root directory* and choose `/Users/chiragdawra/Desktop/Jivaj`.
5. Ensure **CampusPlacementInterviewScheduler** is checked under *Projects* and click **Finish**.
6. Expand `src/main/Main.java`, right-click -> **Run As -> Java Application**.

*(Note: Because `config/db.properties` and `reports/` use relative paths, Eclipse's default working directory—the project root—works out of the box.)*

### 3. Compile & Run from Terminal (Optional)

```bash
javac --release 17 -cp lib/mysql-connector-j-9.1.0.jar -d bin src/*/*.java
java -cp bin:lib/mysql-connector-j-9.1.0.jar main.Main
```

---

## Java Course Handout (CHO) Concept Mapping

| Concept | Where Implemented | Purpose in Application |
|---|---|---|
| **Classes, Objects, `this`, `static`, Encapsulation** | `model.Person`, `model.Student`, `model.Company`, `model.JobRole`, `model.InterviewPanel`, `model.InterviewSlot`, `model.Application`, `model.Interview` | Domain modeling with private fields, constructor chaining, and `static` validation constants |
| **Inheritance & Abstraction** | `model.Person` (abstract) -> `model.Student`, `model.Interviewer` | Shares common identity (`id`, `name`, `email`, `phone`) and enforces `getRoleSummary()` |
| **Polymorphism & Interfaces** | `model.Identifiable`, `model.Schedulable`, `PlacementConsoleApp.showPolymorphicDirectory()` | Uniform ID indexing, default overlap-detection logic, and polymorphic directory summaries |
| **Multidimensional Arrays** | `ReportService.buildCompanyStatusMatrix()` | `String[][]` matrix summarizing Scheduled, Rescheduled, Completed, Cancelled, and Selected counts per company |
| **Strings, `StringBuilder`, Wrappers** | `Student.getNormalizedSkillSet()`, `ReportService.buildFullTextReport()`, `InputValidator` | Skill parsing, formatted report generation, and safe numeric parsing (`Integer`, `Double`) |
| **Custom Exceptions & Validation** | `exception.PlacementException` + 6 subclasses (`DatabaseException`, `DuplicateRecordException`, `EligibilityException`, `InvalidInputException`, `ResourceNotFoundException`, `ScheduleConflictException`) | Clean, specific error handling without crashing the console menu |
| **`ArrayList` & `LinkedList`** | All DAOs (`findAll()`), `NotificationDispatcher` (`LinkedList` queue) | Dynamic lists of database records and FIFO notification queue |
| **`HashMap`, `LinkedHashMap`, `TreeMap`** | `PlacementService` caches, `ReportService.getCompanyWiseSchedules()`, `ReportService.getDateWiseScheduleSummary()` | O(1) ID lookup caches, order-preserving company grouping, and date-sorted schedules |
| **`HashSet`, `LinkedHashSet`, `TreeSet`** | `Student.getNormalizedSkillSet()`, `PlacementService.submitApplication()`, `ReportService.getDistinctRecruitingDepartments()` | Unique ordered skills, skill intersection checks, and sorted unique department names |
| **`Queue`, `Deque`, `PriorityQueue`** | `NotificationDispatcher` (`Queue`, `ArrayDeque`), `PlacementService.getPrioritizedPendingApplications()` (`PriorityQueue`) | Async notification buffering, recent history, and CGPA-prioritized shortlisting |
| **`Iterator` & `ListIterator`** | `utility.CollectionUtils`, `NotificationDispatcher.getRecentNotificationsLatestFirst()` | Generic list printing, ID indexing, and reverse traversal of notifications |
| **`Comparable` & `Comparator`** | `Student`, `InterviewSlot`, `utility.InterviewComparators` (`BY_DATE_TIME`, `BY_COMPANY_NAME`, `BY_STUDENT_NAME`) | Natural sorting by roll number/date and custom multi-field interview sorting |
| **Multithreading (`Runnable`, `synchronized`, `wait`, `notifyAll`)** | `service.NotificationDispatcher`, `service.AsyncReportExporter` | Background notification log writer and non-blocking report file exporter |
| **JDBC (`Connection`, `DriverManager`, `PreparedStatement`, `ResultSet`)** | `database.DatabaseConnection`, all classes in `dao/` | Secure CRUD operations and atomic transactions for scheduling, rescheduling, cancelling, and outcome updates |
| **Lambda Expressions & Stream API** | `utility.EligibilityRule`, `service.PlacementService`, `service.ReportService` | Functional eligibility rules and `.stream().filter().map().sorted().distinct().limit().collect()` reports |
| **Generics** | `utility.CollectionUtils.LookupCache<K, V>`, `indexById(List<T>)`, `printList(List<T>, String)` | Type-safe generic cache and reusable collection utilities |
| **File Handling (`FileReader`, `FileWriter`, `FileInputStream`, `FileOutputStream`)** | `database.DatabaseConfig`, `utility.FileStorageUtil` | Reading `config/db.properties`, exporting/reading text reports, and byte-level `.bak` report backups |

---

## Testing Checklist

- [x] **Compilation:** `javac --release 17 -Xlint:all -Werror` passed with 0 errors and 0 warnings.
- [x] **Database Schema & Seed Data:** `sql/campus_placement_schema.sql` executed cleanly on MySQL `9.7.1`.
- [x] **Student CRUD & Duplicate Prevention:** Registered, updated, deleted student; verified `DuplicateRecordException` on duplicate roll number.
- [x] **Company, Job Role, Panel & Interviewer CRUD:** Verified creation and retrieval with foreign-key integrity.
- [x] **Eligibility Validation:** Verified `EligibilityException` rejects students below minimum CGPA.
- [x] **Overlap Prevention:** Verified `ScheduleConflictException` blocks overlapping panel slots and overlapping student interviews across different companies.
- [x] **Scheduling, Rescheduling, Cancellation & Status Update:** Verified transactional slot booking/freeing and automatic `is_placed = TRUE` update on `SELECTED` outcome.
- [x] **Sorting & Reports:** Verified `InterviewComparators`, Stream API reports, `PriorityQueue`, and 2D summary matrix.
- [x] **Multithreading & File I/O:** Verified `AsyncReportExporter`, `FileReader` readback, `.bak` backup, `NotificationDispatcher`, and interactive console menu navigation via `main.Main`.
