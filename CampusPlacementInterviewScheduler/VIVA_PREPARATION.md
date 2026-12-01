# VIVA PREPARATION GUIDE – JAVA-P078: Campus Placement Interview Scheduler

This guide is designed so you can explain **every file, every design decision, and every Java concept** in your 3rd-semester project clearly and confidently during your viva.

---

## Part 1: Project Explanation

### 1.1 What is the Project?
The **Campus Placement Interview Scheduler (`JAVA-P078`)** is a Java console application backed by a MySQL relational database. It manages the complete placement workflow of a college Training & Placement (T&P) cell—from registering students and recruiting companies to posting job roles, forming interview panels, validating student applications, allocating conflict-free interview slots, tracking interview outcomes, and generating analytical reports.

### 1.2 What Problem Does It Solve?
During campus placement drives, multiple companies conduct interviews on the same day across different rooms or online meeting links. Managing this manually in spreadsheets causes common failures:
1. **Double-booked students:** A student gets scheduled for two companies at the same time.
2. **Double-booked panels:** Two candidates get assigned to the same interview panel at overlapping times.
3. **Eligibility mistakes:** Students below the minimum CGPA cutoff or lacking required skills accidentally get shortlisted.
4. **Lost status updates:** Placement coordinators lose track of which interviews are scheduled, rescheduled, completed, or cancelled, or forget to mark a selected student as placed.

Our application solves all of these using automated eligibility checks, JDBC database transactions, overlap detection, and Stream-based reporting.

### 1.3 Why Did We Choose This Project?
It is a real-world college management problem that naturally exercises the entire 3rd-semester Java syllabus: OOP hierarchy (`Person` -> `Student`, `Interviewer`), Collections (`ArrayList`, `HashMap`, `PriorityQueue`, `TreeMap`, `HashSet`), `Comparator` sorting, custom exceptions, JDBC with MySQL, Stream API reports, File I/O, and Multithreading (`NotificationDispatcher` and `AsyncReportExporter`).

### 1.4 How Does the Complete Application Work?
1. On startup (`Main` -> `PlacementConsoleApp`), the app reads `config/db.properties`, tests the MySQL JDBC connection, loads in-memory `HashMap` lookup caches, and starts the background `NotificationDispatcher` thread.
2. A 12-option menu lets the coordinator manage Students, Companies, Job Roles, Panels/Interviewers/Slots, Applications, Interview Scheduling, Schedule Viewing, Rescheduling, Cancellation, Status Updates, and Reports.
3. Every action flows through **Console UI (`main`) -> Service Layer (`service`) -> DAO Layer (`dao`) -> MySQL Database (`campus_placement_db`)**.
4. Whenever an interview is scheduled, rescheduled, cancelled, or updated, an event is pushed to `NotificationDispatcher`, which wakes up via `notifyAll()` and writes the timestamped log to `reports/notifications.log`.

### 1.5 Project Architecture (Layered Design)
We follow a clean **4-layer architecture** so UI, business rules, and SQL queries never mix:
- **Presentation Layer (`src/main`):** `Main.java`, `PlacementConsoleApp.java` — reads validated console input via `Scanner` + `InputValidator` and displays formatted output.
- **Service Layer (`src/service`):** `PlacementService.java`, `ReportService.java`, `NotificationDispatcher.java`, `AsyncReportExporter.java` — enforces business rules (eligibility, CGPA priority queue, Stream reports, concurrency).
- **Data Access Layer (`src/dao` & `src/database`):** `StudentDAO`, `CompanyDAO`, `JobRoleDAO`, `InterviewPanelDAO`, `ApplicationDAO`, `InterviewSlotDAO`, `InterviewDAO`, `DatabaseConnection`, `DatabaseConfig` — executes parameterized SQL via `PreparedStatement` and manages transactions.
- **Model, Exception & Utility Layers (`src/model`, `src/exception`, `src/utility`):** Reusable POJOs, interfaces, enums, custom exceptions, comparators, generics, and file utilities.

### 1.6 Database Design & Relationships (`campus_placement_db`)
The MySQL schema has **8 normalized tables**:
1. `companies` (`company_id` PK) — recruiting companies (`name` is UNIQUE).
2. `job_roles` (`role_id` PK, `company_id` FK -> `companies`) — one company has many job roles (`1:N`).
3. `interview_panels` (`panel_id` PK, `company_id` FK -> `companies`, `role_id` FK -> `job_roles` nullable) — panels belong to a company and optionally a specific role.
4. `interviewers` (`interviewer_id` PK, `panel_id` FK -> `interview_panels`) — one panel has multiple interviewers (`1:N`).
5. `students` (`student_id` PK, `roll_number` UNIQUE, `email` UNIQUE) — student profiles & placement status.
6. `applications` (`application_id` PK, `student_id` FK -> `students`, `role_id` FK -> `job_roles`, `UNIQUE(student_id, role_id)`) — resolves the `M:N` relationship between students and job roles while preventing duplicate applications.
7. `interview_slots` (`slot_id` PK, `panel_id` FK -> `interview_panels`, `CHECK(end_time > start_time)`) — available/booked time windows per panel.
8. `interviews` (`interview_id` PK, `application_id` FK -> `applications`, `slot_id` FK -> `interview_slots`) — connects an application to a specific time slot and tracks `status` (`SCHEDULED`, `COMPLETED`, `RESCHEDULED`, `CANCELLED`) and `outcome` (`PENDING`, `SELECTED`, `REJECTED`, `ON_HOLD`).

---

## Part 2: Java Concepts Used in This Project

### 2.1 Abstraction & Inheritance
- **Definition:** Abstraction hides implementation details behind an abstract template; inheritance lets subclasses reuse fields/methods from a parent class.
- **Where Used:** `model.Person` (abstract class) is extended by `model.Student` and `model.Interviewer`.
- **Example (`src/model/Person.java` & `Student.java`):**
```java
public abstract class Person implements Identifiable {
    private int id;
    private String name;
    public abstract String getRoleSummary();
}

public class Student extends Person implements Comparable<Student> {
    @Override
    public String getRoleSummary() {
        return String.format("Student [%s | %s | CGPA: %.2f]", rollNumber, department, cgpa);
    }
}
```
- **Why Used:** Both students and interviewers are people with `id`, `name`, `email`, and `phone`. Putting those in `Person` avoids duplicate fields and allows treating both uniformly.

### 2.2 Interfaces & Polymorphism
- **Definition:** An interface defines a contract of methods a class must support; polymorphism lets one reference type (`Person` or `Schedulable`) behave differently depending on the runtime object.
- **Where Used:** `model.Identifiable`, `model.Schedulable` (implemented by `InterviewSlot` and `Interview`), and `PlacementConsoleApp.showPolymorphicDirectory()`.
- **Example (`src/model/Schedulable.java`):**
```java
public interface Schedulable {
    LocalDate getScheduleDate();
    LocalTime getStartTime();
    LocalTime getEndTime();

    default boolean overlapsWith(Schedulable other) {
        if (!this.getScheduleDate().equals(other.getScheduleDate())) return false;
        return this.getStartTime().isBefore(other.getEndTime())
                && other.getStartTime().isBefore(this.getEndTime());
    }
}
```
- **Why Used:** Any time-based entity (`InterviewSlot`, `Interview`) shares one standard overlap formula without duplicating time-comparison code.

### 2.3 Encapsulation, Constructors, `this`, and `static`
- **Definition:** Encapsulation binds data and methods together while hiding fields (`private`) behind validated getters/setters. `this` refers to the current object; `static` belongs to the class itself.
- **Where Used:** All classes in `model/`. Constructor chaining `this(...)` in `Student`, `Company`, `InterviewSlot`, `Interview`; `static` constants in `Student.MIN_VALID_CGPA`, `DatabaseConfig`, and `InputValidator`.
- **Why Used:** Protects object state and avoids magic constants scattered in code.

### 2.4 Custom Exceptions & Input Validation
- **Definition:** User-defined exception classes represent domain-specific error conditions cleanly using `try`, `catch`, `finally`, `throw`, and `throws`.
- **Where Used:** `exception.PlacementException` and subclasses `DatabaseException`, `DuplicateRecordException`, `EligibilityException`, `InvalidInputException`, `ResourceNotFoundException`, `ScheduleConflictException`; validated in `utility.InputValidator`.
- **Example (`src/service/PlacementService.java`):**
```java
if (!cgpaRule.test(student, role)) {
    throw new EligibilityException("CGPA requirement not met.");
}
```
- **Why Used:** Separates business errors (e.g., schedule clash) from technical SQL errors so the menu displays helpful messages instead of crashing.

### 2.5 Collections Framework (`ArrayList`, `HashMap`, `LinkedHashMap`, `TreeMap`, `HashSet`, `LinkedHashSet`, `TreeSet`, `Queue`, `Deque`, `PriorityQueue`, `Iterator`, `ListIterator`)
- **`ArrayList`:** Returned by all DAO `findAll()` methods (`StudentDAO.findAll()`, `InterviewDAO.findAll()`).
- **`HashMap`:** `PlacementService.studentCache`, `companyCache`, `applicationCache` populated by `CollectionUtils.indexById()` for O(1) lookup by ID.
- **`LinkedHashMap`:** `ReportService.getCompanyWiseSchedules()` preserves sorted company insertion order.
- **`TreeMap`:** `ReportService.getDateWiseScheduleSummary()` keeps interview schedules sorted chronologically by `LocalDate`.
- **`LinkedHashSet` & `HashSet`:** `Student.getNormalizedSkillSet()` keeps skills unique and ordered; `PlacementService.submitApplication()` uses `retainAll()` on a `HashSet` to check skill overlap.
- **`TreeSet`:** `ReportService.getDistinctRecruitingDepartments()` collects sorted unique department names.
- **`PriorityQueue`:** `PlacementService.getPrioritizedPendingApplications()` ranks applicants by highest CGPA first.
- **`Queue` (`LinkedList`) & `Deque` (`ArrayDeque`) & `ListIterator`:** `NotificationDispatcher` buffers outgoing messages in a `LinkedList` queue and traverses `recentHistory` backwards with `ListIterator`.

### 2.6 `Comparable` and `Comparator`
- **Definition:** `Comparable` defines a class's single natural order (`compareTo`); `Comparator` defines external, flexible sort orders (`compare`).
- **Where Used:** `Student implements Comparable<Student>` (by roll number), `InterviewSlot implements Comparable<InterviewSlot>` (by date/time), and `utility.InterviewComparators` (`BY_DATE_TIME`, `BY_COMPANY_NAME`, `BY_STUDENT_NAME`).
- **Example (`src/utility/InterviewComparators.java`):**
```java
public static final Comparator<Interview> BY_COMPANY_NAME =
        Comparator.comparing(
                (Interview i) -> i.getCompanyName() == null ? "" : i.getCompanyName(),
                String.CASE_INSENSITIVE_ORDER)
                .thenComparing(BY_DATE_TIME);
```
- **Why Used:** Menu Option 7 lets the user switch sort orders dynamically without modifying `Interview`.

### 2.7 Multithreading & Synchronization (`Runnable`, `Thread`, `synchronized`, `wait()`, `notifyAll()`)
- **Where Used:** `service.NotificationDispatcher` (producer-consumer background notification logger) and `service.AsyncReportExporter` (background report file exporter).
- **Example (`src/service/NotificationDispatcher.java`):**
```java
public synchronized void enqueue(String message) {
    pendingQueue.offer(formatted);
    notifyAll();
}
```
- **Why Used:** Writing log files and large summary reports in background threads keeps the interactive console menu snappy and prevents race conditions on shared queues/status fields.

### 2.8 JDBC & Transactions (`Connection`, `DriverManager`, `PreparedStatement`, `ResultSet`)
- **Where Used:** `database.DatabaseConnection` and all classes in `dao/`.
- **Example (`src/dao/InterviewDAO.java`):**
  Uses `conn.setAutoCommit(false)`, `SELECT ... FOR UPDATE`, overlap queries via `PreparedStatement`, `conn.commit()`, and `conn.rollback()` on failure.
- **Why Used:** Guarantees SQL-injection safety and atomic booking (never leaves a slot marked `is_booked = TRUE` if inserting the interview fails).

### 2.9 Lambda Expressions & Stream API
- **Where Used:** `utility.EligibilityRule` (`@FunctionalInterface`), `PlacementService.submitApplication()`, and `ReportService` (`filter()`, `map()`, `sorted()`, `distinct()`, `limit()`, `collect()`, `forEach()`).
- **Example (`src/service/ReportService.java`):**
```java
return placementService.getAllStudents().stream()
        .filter(Student::isEligible)
        .sorted((a, b) -> Double.compare(b.getCgpa(), a.getCgpa()))
        .limit(limit)
        .collect(Collectors.toList());
```

### 2.10 Generics, 2D Arrays, `StringBuilder`, and File Handling
- **Generics:** `CollectionUtils.LookupCache<K, V>`, `<T extends Identifiable> Map<Integer, T> indexById(List<T>)`, `<T> void printList(List<T>, String)`.
- **2D Array:** `ReportService.buildCompanyStatusMatrix()` returns `String[][]` of company counts across statuses.
- **File I/O:** `DatabaseConfig` (`FileInputStream`), `FileStorageUtil` (`FileWriter`/`BufferedWriter`, `FileReader`/`BufferedReader`, `FileInputStream`/`FileOutputStream` for `.bak` byte copies).

---

## Part 3: Important Viva Questions (65 Questions & Answers)

### OOP, Inheritance, Polymorphism, Abstraction & Interfaces
1. **What are the four pillars of OOP, and where did you use each?**
   - *Encapsulation:* private fields + getters/setters in `Student`, `Company`, `Interview`. *Inheritance:* `Student` and `Interviewer` extend `Person`. *Polymorphism:* `Person.getRoleSummary()` overridden by subclasses. *Abstraction:* abstract `Person` class and `Schedulable`/`Identifiable` interfaces.
2. **Why did you make `Person` an abstract class instead of a regular class?**
   - Because there is no generic "Person" record in our database—every person is either a `Student` or an `Interviewer`. Making `Person` abstract prevents direct instantiation (`new Person()`) and forces subclasses to implement `getRoleSummary()`.
3. **What is the difference between an abstract class and an interface in Java?**
   - An abstract class can have instance fields, constructors, and both concrete and abstract methods, and a class can extend only one class. An interface defines a capability contract (with `default`/`static` methods and `public static final` constants), and a class can implement multiple interfaces (e.g., `InterviewSlot implements Identifiable, Schedulable, Comparable<InterviewSlot>`).
4. **How does `this` differ from `super`?**
   - `this` refers to the current class instance (used for field disambiguation like `this.rollNumber = rollNumber` or constructor chaining `this(...)`). `super` refers to the parent class (used in `Student` constructor `super(id, name, email, phone)` to initialize `Person` fields).
5. **What is the purpose of the `static` keyword in your project?**
   - `static` members belong to the class rather than an object—used for constants (`Student.MIN_VALID_CGPA`), stateless helper methods (`InputValidator.readInt(...)`, `DatabaseConnection.getConnection()`), and shared `Comparator` instances (`InterviewComparators.BY_DATE_TIME`).
6. **What is method overriding vs method overloading? Give examples from your project.**
   - *Overriding:* subclass redefines a parent method with the same signature (`Student.getRoleSummary()` and `toString()`). *Overloading:* same method name with different parameters in the same class (multiple constructors in `Student`, `Company`, `JobRole`, `Interview`).
7. **Why do we override `toString()` in model classes?**
   - So printing an object (`System.out.println(student)`) displays formatted, human-readable details instead of `model.Student@1a2b3c`.
8. **What is a `default` method in an interface? Where did you use it?**
   - A `default` method provides a concrete body inside an interface. `Schedulable.overlapsWith(Schedulable other)` implements the standard interval overlap check `[s1, e1)` vs `[s2, e2)` for all schedulable classes.
9. **Why are enums like `InterviewStatus` better than plain `String` constants?**
   - Enums provide compile-time type safety, restrict values to the four valid stages (`SCHEDULED`, `COMPLETED`, `RESCHEDULED`, `CANCELLED`), and prevent typo bugs.
10. **What is constructor chaining?**
    - Calling one constructor from another using `this(...)` or `super(...)` so initialization logic is not duplicated (e.g., `Student` insert constructor calls the full constructor via `this(0, ...)`).

### Collections Framework & Generics
11. **Why did you use `ArrayList` in DAOs instead of standard arrays (`Student[]`)?**
    - Database queries return an unknown number of rows at runtime; `ArrayList` grows dynamically and integrates directly with `Collections.sort()` and Stream API.
12. **What is the difference between `ArrayList` and `LinkedList`?**
    - `ArrayList` uses a dynamic array—O(1) random index access (`get(i)`), slower middle insert/delete. `LinkedList` uses a doubly linked list—O(1) head/tail insertion/removal (`Queue`/`Deque`), O(n) random access. We use `ArrayList` for query results and `LinkedList` as the `Queue` inside `NotificationDispatcher`.
13. **Why do we use `HashMap` in `PlacementService`?**
    - `HashMap<Integer, Student>` gives O(1) average lookup by `studentId` without scanning the whole list linearly.
14. **How does `HashMap` differ from `HashSet`?**
    - `HashMap` stores key-value pairs (`studentId -> Student`) with unique keys; `HashSet` stores only unique elements (`skills`) and internally uses a `HashMap` with a dummy value.
15. **What is the difference between `HashMap`, `LinkedHashMap`, and `TreeMap`?**
    - `HashMap` has no ordering guarantee; `LinkedHashMap` preserves insertion order (used in `ReportService.getCompanyWiseSchedules()`); `TreeMap` keeps keys sorted in natural/comparator order (used in `ReportService.getDateWiseScheduleSummary()` sorted by `LocalDate`).
16. **What is the difference between `HashSet`, `LinkedHashSet`, and `TreeSet`?**
    - `HashSet` is unordered (fastest O(1) lookup, used in skill intersection); `LinkedHashSet` preserves insertion order of skills (`Student.getNormalizedSkillSet()`); `TreeSet` stores unique elements in sorted order (`ReportService.getDistinctRecruitingDepartments()`).
17. **What is a `PriorityQueue` and how did you use it?**
    - A heap-based queue that dequeues elements according to priority rather than FIFO. In `PlacementService.getPrioritizedPendingApplications()`, we pass a `Comparator` sorting by `studentCgpa` descending so highest-CGPA applicants are processed first.
18. **What is the difference between `Queue` and `Deque`?**
    - `Queue` is typically FIFO (insert at tail, remove from head). `Deque` (double-ended queue, e.g., `ArrayDeque`) supports insertion and removal at both ends, used for `recentHistory` in `NotificationDispatcher`.
19. **What is the difference between `Iterator` and `ListIterator`?**
    - `Iterator` works on any `Collection` and traverses forward only (used in `CollectionUtils.printList()`). `ListIterator` works only on `List` and supports bidirectional traversal (`hasPrevious()`/`previous()`), used in `NotificationDispatcher.getRecentNotificationsLatestFirst()`.
20. **What are Java Generics and why are they important?**
    - Generics parameterize types (`LookupCache<K, V>`, `<T extends Identifiable> Map<Integer, T> indexById(List<T>)`), providing compile-time type safety and eliminating manual type casting (`(Student) obj`).
21. **What is a bounded type parameter?**
    - Restricting a generic type parameter with `extends`, such as `<T extends Identifiable>` in `CollectionUtils.indexById()`, which guarantees `item.getId()` exists on every element `T`.

### Sorting, Lambdas & Stream API
22. **Explain `Comparable` vs `Comparator` with examples from your project.**
    - `Comparable<T>` is implemented inside the model class (`Student`, `InterviewSlot`) via `compareTo()` for one natural sort order. `Comparator<T>` is external (`InterviewComparators.BY_DATE_TIME`, `BY_COMPANY_NAME`, `BY_STUDENT_NAME`) so we can sort `Interview` objects in multiple ways.
23. **How does `compareTo()` / `compare()` return values work?**
    - Returns negative if the first object comes before the second, `0` if equal, and positive if it comes after.
24. **What is a functional interface?**
    - An interface with exactly one abstract method (SAM), optionally annotated with `@FunctionalInterface`—like `utility.EligibilityRule`, which has `boolean test(Student student, JobRole role)`.
25. **What is a lambda expression?**
    - A concise anonymous implementation of a functional interface, e.g., `(s, r) -> s.getCgpa() >= r.getMinCgpa()` in `PlacementService.submitApplication()`.
26. **What is the Java Stream API and how is it different from a `Collection`?**
    - A `Collection` stores data in memory; a `Stream` is a lazy pipeline for processing data (`filter`, `map`, `sorted`, `distinct`, `limit`, `collect`) without mutating the underlying list.
27. **Explain intermediate vs terminal operations in Streams.**
    - *Intermediate* operations (`filter`, `map`, `sorted`, `distinct`, `limit`) return a new `Stream` and are lazy. *Terminal* operations (`collect`, `forEach`, `count`) trigger execution and produce a result or side effect.
28. **What does `Collectors.groupingBy` do in `ReportService`?**
    - Groups `Interview` elements by `Interview::getCompanyName` into a `LinkedHashMap<String, List<Interview>>`, producing the company-wise schedule report in one pipeline.
29. **What is a method reference (`::`)?**
    - Shorthand for a lambda that simply calls an existing method, such as `Student::isEligible` or `Interview::getCompanyName`.

### JDBC & Relational Database
30. **Explain the JDBC architecture.**
    - Java application calls the **JDBC API** (`Connection`, `PreparedStatement`, `ResultSet`), `DriverManager` selects the loaded **JDBC Driver** (`com.mysql.cj.jdbc.Driver` from `mysql-connector-j`), and the driver communicates with the MySQL database over TCP/IP.
31. **What is the role of `DriverManager`?**
    - It manages registered JDBC drivers and opens a `Connection` when given the JDBC URL, username, and password (`DriverManager.getConnection(...)`).
32. **Why is `PreparedStatement` preferred over `Statement`?**
    - (1) Prevents **SQL Injection** because user inputs are bound safely via `?` placeholders, (2) pre-compiles SQL for better performance on repeated queries, and (3) handles quotes, dates (`java.sql.Date`), and times (`java.sql.Time`) cleanly.
33. **When do you use `executeQuery()` vs `executeUpdate()`?**
    - `executeQuery()` runs `SELECT` statements and returns a `ResultSet`. `executeUpdate()` runs `INSERT`, `UPDATE`, `DELETE`, or DDL statements and returns the integer count of affected rows.
34. **What is `ResultSet` and how do you retrieve auto-generated primary keys?**
    - `ResultSet` is a cursor-based table of query results iterated via `while (rs.next())`. For auto-increment IDs, we pass `Statement.RETURN_GENERATED_KEYS` to `prepareStatement()` and call `ps.getGeneratedKeys()`.
35. **Why did you use `conn.setAutoCommit(false)` in `InterviewDAO`?**
    - Because scheduling/rescheduling an interview modifies multiple tables (`interview_slots`, `interviews`, `applications`). Disabling auto-commit creates a transaction so either all steps succeed (`commit()`) or none take effect (`rollback()`).
36. **What is `SELECT ... FOR UPDATE` in `InterviewDAO`?**
    - A pessimistic row lock inside a transaction so two concurrent actions cannot book the exact same `interview_slot` at the same instant.
37. **How does your SQL schema enforce referential integrity?**
    - Through `FOREIGN KEY` constraints (`job_roles.company_id -> companies.company_id`, `applications.student_id -> students.student_id`, `interviews.slot_id -> interview_slots.slot_id`) and `CHECK` / `UNIQUE` constraints.
38. **Why does `interviews.slot_id` use `ON DELETE RESTRICT` while `applications.student_id` uses `ON DELETE CASCADE`?**
    - Deleting a slot that already has a scheduled interview should be blocked (`RESTRICT`) to preserve interview records, whereas deleting a student cascades to remove their applications cleanly.
39. **How do you prevent overlapping interview schedules in SQL and Java?**
    - Two intervals `[s1, e1)` and `[s2, e2)` on the same date overlap iff `s1 < e2 AND e1 > s2`. `InterviewDAO` runs this check against active interviews (`SCHEDULED`, `RESCHEDULED`) for both `student_id` and `panel_id` before committing.
40. **Why is `db.properties` kept external instead of hardcoding credentials in Java?**
    - Externalizing `db.url`, `db.username`, and `db.password` in `config/db.properties` lets you change MySQL credentials without recompiling Java code.

### Exception Handling
41. **What is the difference between checked and unchecked exceptions?**
    - *Checked* exceptions (`SQLException`, `IOException`, our `PlacementException`) must be declared with `throws` or caught in `try-catch`. *Unchecked* exceptions (`NullPointerException`, `NumberFormatException`) inherit from `RuntimeException`.
42. **Why did you create custom exception classes?**
    - Custom exceptions like `EligibilityException` and `ScheduleConflictException` make business errors explicit and allow `PlacementConsoleApp` to show clear, contextual error messages.
43. **Explain `throw` vs `throws`.**
    - `throw` explicitly creates and raises an exception object inside a method (`throw new EligibilityException(...)`). `throws` declares in the method signature that the method may pass that exception to its caller.
44. **What is `try-with-resources` and how does it replace `finally`?**
    - Any resource implementing `AutoCloseable` (`Connection`, `PreparedStatement`, `ResultSet`, `BufferedWriter`) declared inside `try (...)` is automatically closed when the block exits, even if an exception occurs, preventing resource leaks.
45. **Why does `InputValidator` catch `NumberFormatException` in a `while (true)` loop?**
    - If a user types `"abc"` when asked for an integer menu choice, `Integer.parseInt` throws `NumberFormatException`. Catching it inside a loop re-prompts safely instead of terminating the program.

### Multithreading & Concurrency
46. **What is the difference between extending `Thread` and implementing `Runnable`?**
    - Implementing `Runnable` separates the task from the thread runner and leaves your class free to extend another class (since Java only allows single class inheritance). Both `NotificationDispatcher` and `AsyncReportExporter` implement `Runnable`.
47. **Explain the Java thread lifecycle.**
    - `NEW` (created) -> `RUNNABLE` (`start()` called) -> `BLOCKED` / `WAITING` / `TIMED_WAITING` (waiting on lock, `wait()`, or `sleep()`) -> `TERMINATED` (when `run()` completes).
48. **What is a race condition and how did you prevent it?**
    - A race condition occurs when multiple threads read/modify shared data simultaneously (e.g., `pendingQueue` in `NotificationDispatcher` or `completed` status in `AsyncReportExporter`). We prevent it using `synchronized` methods/blocks so only one thread accesses the shared state at a time.
49. **Why do we call `wait()` inside a `while` loop instead of an `if` statement?**
    - Because of *spurious wakeups* and the possibility that another consumer took the item before this thread re-acquired the lock. Re-checking `while (pendingQueue.isEmpty() && running)` guarantees safety.
50. **What is the difference between `notify()` and `notifyAll()`?**
    - `notify()` wakes one arbitrary waiting thread; `notifyAll()` wakes all threads waiting on that monitor, which is safer when shutting down or signaling multiple waiters.
51. **Why is `NotificationDispatcher`'s thread marked `setDaemon(true)`?**
    - So if the main application exits unexpectedly, a background daemon thread will not prevent the JVM from shutting down, while on normal Exit we also call `shutdown()`.

### File Handling, Arrays & Strings
52. **What is the difference between byte streams (`FileInputStream`/`FileOutputStream`) and character streams (`FileReader`/`FileWriter`)?**
    - Byte streams read/write raw 8-bit bytes (used in `DatabaseConfig` for properties and `FileStorageUtil.backupReportBytes()` for `.bak` copies). Character streams handle 16-bit Unicode characters and text lines (used with `BufferedWriter`/`BufferedReader` for `.txt` reports and logs).
53. **Why wrap `FileWriter` in `BufferedWriter` and `FileReader` in `BufferedReader`?**
    - Buffering reduces physical disk I/O calls and adds convenient methods like `readLine()` and `newLine()`.
54. **Why use `StringBuilder` instead of `String` concatenation (`+`) inside loops in `ReportService`?**
    - `String` is immutable, so `+` inside a loop creates many temporary objects (`O(n^2)` copying). `StringBuilder` is mutable and appends in amortized `O(1)`.
55. **Where did you use a multidimensional array and why?**
    - `ReportService.buildCompanyStatusMatrix()` uses a `String[][]` 2D grid where rows represent companies and columns represent interview stages (`Scheduled`, `Rescheduled`, `Completed`, `Cancelled`, `Selected`).

### SQL & Project-Specific Questions
56. **What MySQL error code identifies a duplicate unique key violation?**
    - Error code `1062` (`Duplicate entry ... for key ...`), which our DAOs catch from `SQLException.getErrorCode()` and convert into `DuplicateRecordException`.
57. **How does your project handle skill matching when a student applies for a job?**
    - `Student.getNormalizedSkillSet()` splits comma-separated skills, trims whitespace, lowercases them into a `LinkedHashSet`, and `PlacementService` computes intersection (`retainAll`) with `JobRole.getRequiredSkillSet()`.
58. **What happens automatically when an interview is marked `COMPLETED` with outcome `SELECTED`?**
    - Inside `InterviewDAO.updateStatusAndOutcomeTransactional()`, the interview status becomes `COMPLETED`, outcome becomes `SELECTED`, the `applications` row becomes `SELECTED`, and `students.is_placed` is updated to `TRUE`.
59. **What happens to an `InterviewSlot` when an interview is cancelled?**
    - `InterviewDAO.cancelInterviewTransactional()` marks the interview `CANCELLED` and sets `interview_slots.is_booked = FALSE` so another eligible student can use that slot.
60. **Can a student apply for two different companies, and what happens if they get scheduled at the same time?**
    - Yes, a student can apply to multiple roles across different companies (`UNIQUE(student_id, role_id)` only blocks applying twice to the exact same role). However, `InterviewDAO` checks `student_id` across all companies and blocks overlapping interview times with `ScheduleConflictException`.
61. **Why is `is_placed` checked during new applications?**
    - To enforce a fair campus placement policy (already placed students cannot apply for additional drives unless eligibility is updated).
62. **How do you test `Main` and verify database connectivity?**
    - `DatabaseConnection.testConnection()` opens a JDBC connection on startup and checks `!conn.isClosed()`.
63. **What SQL `JOIN` types did you use in your DAOs?**
    - `INNER JOIN` when the relationship is mandatory (e.g., `applications` -> `students`, `job_roles`, `companies`) and `LEFT JOIN` in `InterviewPanelDAO` because `interview_panels.role_id` can be `NULL` for general panels.
64. **Why do you use Wrapper classes like `Integer` for `InterviewPanel.roleId`?**
    - Primitive `int` cannot hold `null`, whereas `Integer roleId` cleanly represents optional (`NULL` in SQL) general panels using `ps.setNull(2, Types.INTEGER)`.
65. **If your professor asks to add a new sorting order (e.g., by Interview Status), how easy is it?**
    - Just add a one-line `Comparator<Interview>` constant in `InterviewComparators.java` and pass it to `placementService.getSortedInterviews(...)`—zero changes needed to models, DAOs, or SQL.

---

## Part 4: Code Walkthrough & End-to-End Data Flow

### 4.1 Important Classes One by One
1. **`main.Main` & `main.PlacementConsoleApp`**:
   - Displays the 12-option menu and routes each choice to dedicated flow methods (`registerStudentFlow()`, `scheduleInterviewFlow()`, `handleReportsMenu()`).
   - Catches `PlacementException` cleanly at the top loop so any business/DB error displays `[Error] ...` and returns to the menu.
2. **`service.PlacementService`**:
   - Holds `HashMap` caches (`studentCache`, `companyCache`, `applicationCache`).
   - Validates business rules (`submitApplication` checks CGPA, eligibility, placement status, and skills via `EligibilityRule` lambdas).
   - Calls `NotificationDispatcher.enqueue(...)` after state-changing operations.
3. **`dao.InterviewDAO`**:
   - The most critical transactional class.
   - `scheduleInterviewTransactional`: locks application and slot rows (`FOR UPDATE`), checks panel availability, company/role match, student time conflict, and panel time conflict, then marks the slot booked, inserts the interview, and updates application status inside one transaction.
   - `rescheduleInterviewTransactional`: validates new slot conflicts, frees old slot, books new slot, updates status to `RESCHEDULED`.
   - `cancelInterviewTransactional`: sets status to `CANCELLED` and frees the slot.
   - `updateStatusAndOutcomeTransactional`: updates stage/outcome and propagates `SELECTED` to `applications` and `students.is_placed`.
4. **`service.ReportService`**:
   - Uses Stream API over `getAllInterviews()`, `getAllApplications()`, and `getAllStudents()` to generate all 5 required reports, the 2D `String[][]` matrix, and triggers `AsyncReportExporter`.
5. **`service.NotificationDispatcher` & `service.AsyncReportExporter`**:
   - `NotificationDispatcher` runs on a background daemon thread using `synchronized`, `wait()`, and `notifyAll()` to write `reports/notifications.log`.
   - `AsyncReportExporter` runs on a worker thread to write `.txt` and `.bak` report files using `FileWriter`, `FileInputStream`, and `FileOutputStream`.

### 4.2 Flow of Data (Example: Scheduling an Interview)
1. **User Input (`PlacementConsoleApp.scheduleInterviewFlow`)**: User selects an awaiting `Application ID` and a compatible `Slot ID` via `InputValidator.readInt()`.
2. **Service Call (`PlacementService.scheduleInterview`)**: Delegates to `InterviewDAO.scheduleInterviewTransactional(...)` and on success enqueues a notification string to `NotificationDispatcher`.
3. **DAO Transaction (`InterviewDAO`)**: Opens JDBC `Connection` via `DatabaseConnection.getConnection()`, disables auto-commit, executes `PreparedStatement` queries for row locks and overlap checks, updates `interview_slots.is_booked = TRUE`, inserts into `interviews`, updates `applications.status = 'SHORTLISTED'`, commits, and returns the hydrated `Interview` object.
4. **Output (`PlacementConsoleApp`)**: Prints `[Success] Interview scheduled: ...` while `NotificationDispatcher` asynchronously logs the event to `reports/notifications.log`.

---

## Part 5: Demonstration Preparation

### 5.1 Step-by-Step Live Demo Sequence for Your Professor
Follow this exact 5-minute flow during your evaluation:
1. **Show the Project Structure in Eclipse:** Point out the clean separation of `model`, `exception`, `database`, `utility`, `dao`, `service`, and `main`, plus `sql/campus_placement_schema.sql` and `config/db.properties`.
2. **Run `main.Main`:** Highlight `[OK] Connected to MySQL database (campus_placement_db).`
3. **Show OOP Polymorphism (Option 1 -> 5):** Displays both `Student` and `Interviewer` objects through a `List<Person>` reference calling overridden `getRoleSummary()`.
4. **Demonstrate Input & Eligibility Validation:**
   - Type `abc` at the menu prompt to show safe `Scanner` validation without crashing.
   - Go to **Option 5 -> 1** and try applying **Student ID 5 (`Rohan Gupta`, CGPA 6.40)** to **Role ID 1 (`Software Engineer Intern`, min CGPA 7.00)** -> shows `EligibilityException`!
   - Then apply **Student ID 4 (`Sneha Reddy`, CGPA 8.20)** to **Role ID 1** -> succeeds!
5. **Demonstrate Conflict-Free Scheduling (Option 6):**
   - Schedule an interview for **Application ID 6** (`Aarav Sharma`, Role 3 FinEdge) on **Slot ID 5 or 6**; try scheduling an overlapping slot for the same student at `2026-12-05 09:30-10:30` if available to demonstrate `ScheduleConflictException`.
6. **Demonstrate Sorting with `Comparator` (Option 7):**
   - View schedules sorted by Date & Time (1), then by Company Name (2), then by Student Name (3).
7. **Demonstrate Reschedule / Cancel / Status Update (Options 8, 9, 10):**
   - Reschedule an active interview and show how the old slot becomes available again.
   - Mark a completed interview as `COMPLETED` + `SELECTED` and show in **Option 1 -> 2** that the student's `Placed` flag automatically changed to `Yes`.
8. **Demonstrate Streams, 2D Matrix, Multithreading & File I/O (Option 11):**
   - Show Company-wise schedules (1), Company x Status 2D Matrix (6), Export Report Asynchronously (7), View Exported Report via `FileReader` (8), and View Background Notifications (9).

### 5.2 Tricky Questions Your Professor Might Ask (to Verify You Wrote & Understand the Code)
1. **"Show me exactly where you prevented a student from having two interviews at the same time."**
   - *Answer:* Open `src/dao/InterviewDAO.java` and point to `hasStudentConflict(...)`. Explain the condition `sl.start_time < ? AND sl.end_time > ?` combined with `i.status IN ('SCHEDULED', 'RESCHEDULED')` and `i.interview_id <> ?`.
2. **"What happens if your program crashes right after setting `is_booked = TRUE` and before inserting the `interviews` row?"**
   - *Answer:* It cannot leave partial data because `conn.setAutoCommit(false)` wraps both statements in a single JDBC transaction, and `rollbackQuietly(conn)` reverts `is_booked` if any exception occurs.
3. **"Why did you pass `interviewId` as `excludeInterviewId` in `hasStudentConflict`?"**
   - *Answer:* When *scheduling* a new interview we pass `-1`, so all active interviews are checked. When *rescheduling* an existing interview, we pass its own `interviewId` so it does not conflict with its own old slot if the time ranges overlap.
4. **"Where did you actually use `wait()` and `notifyAll()`—did you just write them in a dummy class?"**
   - *Answer:* Open `src/service/NotificationDispatcher.java`. Show `enqueue()` calling `notifyAll()` when `PlacementService` records a scheduling/application event, and `run()` calling `wait()` when `pendingQueue` is empty before writing to `reports/notifications.log`.
5. **"If I change `db.password` in MySQL, which file do I edit?"**
   - *Answer:* Only `config/db.properties` (`db.password=...`), read at startup by `database.DatabaseConfig` using `FileInputStream`. No Java file needs recompilation.
6. **"Why does `ReportService` use `LinkedHashMap` in one method and `TreeMap` in another?"**
   - *Answer:* `getCompanyWiseSchedules()` already sorted the stream by company name, so `LinkedHashMap` preserves that sorted company order. `getDateWiseScheduleSummary()` groups by `LocalDate`, so `TreeMap` automatically keeps dates sorted chronologically.
