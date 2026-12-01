package main;

import database.DatabaseConnection;
import exception.PlacementException;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Scanner;
import java.util.Set;
import model.Application;
import model.ApplicationStatus;
import model.Company;
import model.Interview;
import model.InterviewOutcome;
import model.InterviewPanel;
import model.InterviewSlot;
import model.InterviewStatus;
import model.Interviewer;
import model.JobRole;
import model.Person;
import model.Student;
import service.AsyncReportExporter;
import service.NotificationDispatcher;
import service.PlacementService;
import service.ReportService;
import utility.CollectionUtils;
import utility.FileStorageUtil;
import utility.InputValidator;
import utility.InterviewComparators;

/**
 * Menu-driven console interface for JAVA-P078 Campus Placement Interview Scheduler.
 */
public class PlacementConsoleApp {
    private final Scanner scanner;
    private final NotificationDispatcher notificationDispatcher;
    private final PlacementService placementService;
    private final ReportService reportService;
    private AsyncReportExporter lastAsyncExporter;

    public PlacementConsoleApp() {
        this.scanner = new Scanner(System.in);
        this.notificationDispatcher = new NotificationDispatcher();
        this.placementService = new PlacementService(notificationDispatcher);
        this.reportService = new ReportService(placementService);
    }

    public void start() {
        System.out.println("==========================================================");
        System.out.println("      CAMPUS PLACEMENT INTERVIEW SCHEDULER (JAVA-P078)    ");
        System.out.println("==========================================================");

        if (!DatabaseConnection.testConnection()) {
            System.out.println("[WARNING] Could not connect to MySQL database.");
            System.out.println("Please ensure MySQL is running and sql/campus_placement_schema.sql has been imported.");
            System.out.println("Check config/db.properties for your database URL, username, and password.\n");
        } else {
            System.out.println("[OK] Connected to MySQL database (campus_placement_db).");
            try {
                placementService.refreshCaches();
            } catch (PlacementException e) {
                System.out.println("[Note] Initial cache load skipped: " + e.getMessage());
            }
        }

        notificationDispatcher.start();

        boolean running = true;
        while (running) {
            printMainMenu();
            int choice = InputValidator.readIntInRange(scanner, "Enter your choice (1-12): ", 1, 12);
            try {
                switch (choice) {
                    case 1:
                        handleStudentMenu();
                        break;
                    case 2:
                        handleCompanyMenu();
                        break;
                    case 3:
                        handleJobRoleMenu();
                        break;
                    case 4:
                        handlePanelAndSlotMenu();
                        break;
                    case 5:
                        handleApplicationMenu();
                        break;
                    case 6:
                        scheduleInterviewFlow();
                        break;
                    case 7:
                        viewInterviewSchedulesFlow();
                        break;
                    case 8:
                        rescheduleInterviewFlow();
                        break;
                    case 9:
                        cancelInterviewFlow();
                        break;
                    case 10:
                        updateInterviewStatusFlow();
                        break;
                    case 11:
                        handleReportsMenu();
                        break;
                    case 12:
                        running = false;
                        break;
                    default:
                        System.out.println("Invalid option.");
                }
            } catch (PlacementException e) {
                System.out.println("\n  [Error] " + e.getMessage());
            } catch (Exception e) {
                System.out.println("\n  [Unexpected Error] " + e.getMessage());
            }
        }

        notificationDispatcher.shutdown();
        scanner.close();
        System.out.println("\nThank you for using Campus Placement Interview Scheduler. Goodbye!");
    }

    private void printMainMenu() {
        System.out.println("\n========== CAMPUS PLACEMENT INTERVIEW SCHEDULER ==========");
        System.out.println("1. Student Management");
        System.out.println("2. Company Management");
        System.out.println("3. Job Role Management");
        System.out.println("4. Interview Panel Management");
        System.out.println("5. Placement Applications");
        System.out.println("6. Schedule Interviews");
        System.out.println("7. View Interview Schedules");
        System.out.println("8. Reschedule Interview");
        System.out.println("9. Cancel Interview");
        System.out.println("10. Update Interview Status");
        System.out.println("11. Generate Reports");
        System.out.println("12. Exit");
        System.out.println("==========================================================");
    }

    // ==================== 1. STUDENT MANAGEMENT ====================

    private void handleStudentMenu() throws PlacementException {
        boolean back = false;
        while (!back) {
            System.out.println("\n--- Student Management ---");
            System.out.println("1. Register Student");
            System.out.println("2. View All Students");
            System.out.println("3. Update Student Information");
            System.out.println("4. Delete Student");
            System.out.println("5. View Student & Interviewer Role Summaries (Polymorphism)");
            System.out.println("6. Back to Main Menu");
            int ch = InputValidator.readIntInRange(scanner, "Choose option (1-6): ", 1, 6);
            switch (ch) {
                case 1:
                    registerStudentFlow();
                    break;
                case 2:
                    CollectionUtils.printList(placementService.getAllStudents(), "Registered Students");
                    break;
                case 3:
                    updateStudentFlow();
                    break;
                case 4:
                    CollectionUtils.printList(placementService.getAllStudents(), "Registered Students");
                    int delId = InputValidator.readInt(scanner, "Enter Student ID to delete: ");
                    if (InputValidator.readYesNo(scanner, "Confirm delete student #" + delId)) {
                        placementService.deleteStudent(delId);
                        System.out.println("  [Success] Student deleted.");
                    }
                    break;
                case 5:
                    showPolymorphicDirectory();
                    break;
                case 6:
                    back = true;
                    break;
            }
        }
    }

    private void registerStudentFlow() throws PlacementException {
        String roll = InputValidator.readNonEmptyString(scanner, "Roll Number: ");
        String name = InputValidator.readNonEmptyString(scanner, "Full Name: ");
        String email = InputValidator.readEmail(scanner, "Email: ");
        String phone = InputValidator.readPhone(scanner, "Phone: ");
        String dept = InputValidator.readNonEmptyString(scanner, "Department (e.g., CSE, IT, ECE): ");
        double cgpa = InputValidator.readDoubleInRange(scanner, "CGPA (0.00 - 10.00): ", 0.0, 10.0);
        String skills = InputValidator.readNonEmptyString(scanner, "Skills (comma-separated, e.g., Java, SQL, DSA): ");
        boolean eligible = InputValidator.readYesNo(scanner, "Is student eligible for placements?");

        Student saved = placementService.registerStudent(
                new Student(roll, name, email, phone, dept, cgpa, skills, eligible));
        System.out.println("  [Success] Registered Student with ID: " + saved.getId());
    }

    private void updateStudentFlow() throws PlacementException {
        CollectionUtils.printList(placementService.getAllStudents(), "Registered Students");
        int id = InputValidator.readInt(scanner, "Enter Student ID to update: ");
        Student existing = placementService.getStudentById(id);

        System.out.println("  Press Enter to keep current value shown in brackets.");
        String name = InputValidator.readOptionalString(scanner, "Name [" + existing.getName() + "]: ");
        if (!name.isEmpty()) existing.setName(name);

        String email = InputValidator.readOptionalString(scanner, "Email [" + existing.getEmail() + "]: ");
        if (!email.isEmpty()) existing.setEmail(email);

        String phone = InputValidator.readOptionalString(scanner, "Phone [" + existing.getPhone() + "]: ");
        if (!phone.isEmpty()) existing.setPhone(phone);

        String dept = InputValidator.readOptionalString(scanner, "Department [" + existing.getDepartment() + "]: ");
        if (!dept.isEmpty()) existing.setDepartment(dept);

        String cgpaRaw = InputValidator.readOptionalString(scanner, "CGPA [" + existing.getCgpa() + "]: ");
        if (!cgpaRaw.isEmpty()) {
            try {
                existing.setCgpa(Double.parseDouble(cgpaRaw));
            } catch (NumberFormatException e) {
                System.out.println("  [Warning] Invalid CGPA entered; keeping previous value.");
            }
        }

        String skills = InputValidator.readOptionalString(scanner, "Skills [" + existing.getSkills() + "]: ");
        if (!skills.isEmpty()) existing.setSkills(skills);

        existing.setEligible(InputValidator.readYesNo(scanner, "Keep/set student eligible?"));
        placementService.updateStudent(existing);
        System.out.println("  [Success] Student updated.");
    }

    private void showPolymorphicDirectory() throws PlacementException {
        List<Person> people = new ArrayList<>();
        people.addAll(placementService.getAllStudents());
        people.addAll(placementService.getAllInterviewers());
        System.out.println("\n--- Campus Placement Directory (Polymorphism Demo) ---");
        for (Person p : people) {
            System.out.println("  ID #" + p.getId() + " | " + p.getName() + " -> " + p.getRoleSummary());
        }
    }

    // ==================== 2. COMPANY MANAGEMENT ====================

    private void handleCompanyMenu() throws PlacementException {
        boolean back = false;
        while (!back) {
            System.out.println("\n--- Company Management ---");
            System.out.println("1. Register Company");
            System.out.println("2. View All Companies");
            System.out.println("3. Update Company");
            System.out.println("4. Delete Company");
            System.out.println("5. Back to Main Menu");
            int ch = InputValidator.readIntInRange(scanner, "Choose option (1-5): ", 1, 5);
            switch (ch) {
                case 1:
                    String name = InputValidator.readNonEmptyString(scanner, "Company Name: ");
                    String industry = InputValidator.readNonEmptyString(scanner, "Industry: ");
                    String location = InputValidator.readNonEmptyString(scanner, "Location: ");
                    String contactPerson = InputValidator.readNonEmptyString(scanner, "HR / Contact Person: ");
                    String contactEmail = InputValidator.readEmail(scanner, "Contact Email: ");
                    String contactPhone = InputValidator.readPhone(scanner, "Contact Phone: ");
                    Company saved = placementService.registerCompany(
                            new Company(name, industry, location, contactPerson, contactEmail, contactPhone));
                    System.out.println("  [Success] Company registered with ID: " + saved.getCompanyId());
                    break;
                case 2:
                    CollectionUtils.printList(placementService.getAllCompanies(), "Registered Companies");
                    break;
                case 3:
                    updateCompanyFlow();
                    break;
                case 4:
                    CollectionUtils.printList(placementService.getAllCompanies(), "Registered Companies");
                    int delId = InputValidator.readInt(scanner, "Enter Company ID to delete: ");
                    if (InputValidator.readYesNo(scanner, "Confirm delete company #" + delId)) {
                        placementService.deleteCompany(delId);
                        System.out.println("  [Success] Company deleted.");
                    }
                    break;
                case 5:
                    back = true;
                    break;
            }
        }
    }

    private void updateCompanyFlow() throws PlacementException {
        CollectionUtils.printList(placementService.getAllCompanies(), "Registered Companies");
        int id = InputValidator.readInt(scanner, "Enter Company ID to update: ");
        Company existing = placementService.getCompanyById(id);

        System.out.println("  Press Enter to keep current value shown in brackets.");
        String name = InputValidator.readOptionalString(scanner, "Name [" + existing.getName() + "]: ");
        if (!name.isEmpty()) existing.setName(name);

        String industry = InputValidator.readOptionalString(scanner, "Industry [" + existing.getIndustry() + "]: ");
        if (!industry.isEmpty()) existing.setIndustry(industry);

        String location = InputValidator.readOptionalString(scanner, "Location [" + existing.getLocation() + "]: ");
        if (!location.isEmpty()) existing.setLocation(location);

        String contactPerson = InputValidator.readOptionalString(scanner, "Contact Person [" + existing.getContactPerson() + "]: ");
        if (!contactPerson.isEmpty()) existing.setContactPerson(contactPerson);

        String contactEmail = InputValidator.readOptionalString(scanner, "Contact Email [" + existing.getContactEmail() + "]: ");
        if (!contactEmail.isEmpty()) existing.setContactEmail(contactEmail);

        String contactPhone = InputValidator.readOptionalString(scanner, "Contact Phone [" + existing.getContactPhone() + "]: ");
        if (!contactPhone.isEmpty()) existing.setContactPhone(contactPhone);

        placementService.updateCompany(existing);
        System.out.println("  [Success] Company updated.");
    }

    // ==================== 3. JOB ROLE MANAGEMENT ====================

    private void handleJobRoleMenu() throws PlacementException {
        boolean back = false;
        while (!back) {
            System.out.println("\n--- Job Role Management ---");
            System.out.println("1. Add Job Role");
            System.out.println("2. View Active Job Opportunities");
            System.out.println("3. View All Job Roles");
            System.out.println("4. Toggle Job Role Active Status");
            System.out.println("5. Delete Job Role");
            System.out.println("6. Back to Main Menu");
            int ch = InputValidator.readIntInRange(scanner, "Choose option (1-6): ", 1, 6);
            switch (ch) {
                case 1:
                    CollectionUtils.printList(placementService.getAllCompanies(), "Select Company");
                    int companyId = InputValidator.readInt(scanner, "Company ID: ");
                    String title = InputValidator.readNonEmptyString(scanner, "Job Title: ");
                    String desc = InputValidator.readNonEmptyString(scanner, "Description: ");
                    String skills = InputValidator.readNonEmptyString(scanner, "Required Skills (comma-separated): ");
                    double minCgpa = InputValidator.readDoubleInRange(scanner, "Minimum CGPA (0.00 - 10.00): ", 0.0, 10.0);
                    double pkg = InputValidator.readDoubleInRange(scanner, "Package (LPA): ", 1.0, 200.0);
                    int openings = InputValidator.readIntInRange(scanner, "Max Openings: ", 1, 500);

                    JobRole role = placementService.addJobRole(
                            new JobRole(companyId, title, desc, skills, minCgpa, pkg, openings));
                    System.out.println("  [Success] Job role added with ID: " + role.getRoleId());
                    break;
                case 2:
                    CollectionUtils.printList(placementService.getAllJobRoles(true), "Active Job Opportunities");
                    break;
                case 3:
                    CollectionUtils.printList(placementService.getAllJobRoles(false), "All Job Roles");
                    break;
                case 4:
                    CollectionUtils.printList(placementService.getAllJobRoles(false), "Job Roles");
                    int roleId = InputValidator.readInt(scanner, "Enter Role ID: ");
                    JobRole jr = placementService.getJobRoleById(roleId);
                    jr.setActive(!jr.isActive());
                    placementService.updateJobRole(jr);
                    System.out.println("  [Success] Role is now " + (jr.isActive() ? "ACTIVE" : "CLOSED") + ".");
                    break;
                case 5:
                    CollectionUtils.printList(placementService.getAllJobRoles(false), "Job Roles");
                    int delRoleId = InputValidator.readInt(scanner, "Enter Role ID to delete: ");
                    placementService.deleteJobRole(delRoleId);
                    System.out.println("  [Success] Job role deleted.");
                    break;
                case 6:
                    back = true;
                    break;
            }
        }
    }

    // ==================== 4. PANEL & SLOT MANAGEMENT ====================

    private void handlePanelAndSlotMenu() throws PlacementException {
        boolean back = false;
        while (!back) {
            System.out.println("\n--- Interview Panel & Slot Management ---");
            System.out.println("1. Register Interview Panel");
            System.out.println("2. Add Interviewer to Panel");
            System.out.println("3. View Panels & Interviewers");
            System.out.println("4. Update Panel Availability");
            System.out.println("5. Create Interview Slot");
            System.out.println("6. View Available Slots");
            System.out.println("7. View All Slots");
            System.out.println("8. Delete Unbooked Slot");
            System.out.println("9. Back to Main Menu");
            int ch = InputValidator.readIntInRange(scanner, "Choose option (1-9): ", 1, 9);
            switch (ch) {
                case 1:
                    createPanelFlow();
                    break;
                case 2:
                    addInterviewerFlow();
                    break;
                case 3:
                    viewPanelsAndInterviewers();
                    break;
                case 4:
                    CollectionUtils.printList(placementService.getAllPanels(), "Interview Panels");
                    int pid = InputValidator.readInt(scanner, "Enter Panel ID: ");
                    boolean avail = InputValidator.readYesNo(scanner, "Mark panel as available?");
                    placementService.setPanelAvailability(pid, avail);
                    System.out.println("  [Success] Panel availability updated.");
                    break;
                case 5:
                    createSlotFlow();
                    break;
                case 6:
                    CollectionUtils.printList(placementService.getAllSlots(true), "Available Interview Slots");
                    break;
                case 7:
                    CollectionUtils.printList(placementService.getAllSlots(false), "All Interview Slots");
                    break;
                case 8:
                    CollectionUtils.printList(placementService.getAllSlots(true), "Unbooked Slots");
                    int delSlotId = InputValidator.readInt(scanner, "Enter Slot ID to delete: ");
                    placementService.deleteSlot(delSlotId);
                    System.out.println("  [Success] Slot deleted.");
                    break;
                case 9:
                    back = true;
                    break;
            }
        }
    }

    private void createPanelFlow() throws PlacementException {
        CollectionUtils.printList(placementService.getAllCompanies(), "Companies");
        int companyId = InputValidator.readInt(scanner, "Company ID: ");
        CollectionUtils.printList(placementService.getAllJobRoles(false), "Job Roles");
        String roleInput = InputValidator.readOptionalString(scanner, "Job Role ID (press Enter if general panel): ");
        Integer roleId = null;
        if (!roleInput.isEmpty()) {
            try {
                roleId = Integer.parseInt(roleInput);
            } catch (NumberFormatException e) {
                System.out.println("  [Warning] Invalid Role ID ignored; creating general panel.");
            }
        }
        String panelName = InputValidator.readNonEmptyString(scanner, "Panel Name (e.g., Technical Panel B): ");
        String venue = InputValidator.readNonEmptyString(scanner, "Room Number or Meeting Link: ");
        boolean available = InputValidator.readYesNo(scanner, "Is panel currently available?");
        InterviewPanel created = placementService.addInterviewPanel(
                new InterviewPanel(companyId, roleId, panelName, venue, available));
        System.out.println("  [Success] Panel created with ID: " + created.getPanelId());
    }

    private void addInterviewerFlow() throws PlacementException {
        CollectionUtils.printList(placementService.getAllPanels(), "Interview Panels");
        int panelId = InputValidator.readInt(scanner, "Panel ID: ");
        String name = InputValidator.readNonEmptyString(scanner, "Interviewer Name: ");
        String email = InputValidator.readEmail(scanner, "Email: ");
        String phone = InputValidator.readPhone(scanner, "Phone: ");
        String designation = InputValidator.readNonEmptyString(scanner, "Designation: ");
        String expertise = InputValidator.readNonEmptyString(scanner, "Expertise (e.g., Java, System Design): ");

        Interviewer saved = placementService.addInterviewer(
                new Interviewer(panelId, name, email, phone, designation, expertise));
        System.out.println("  [Success] Interviewer added with ID: " + saved.getId());
    }

    private void viewPanelsAndInterviewers() throws PlacementException {
        List<InterviewPanel> panels = placementService.getAllPanels();
        System.out.println("\n--- Interview Panels & Members ---");
        if (panels.isEmpty()) {
            System.out.println("  No panels registered.");
            return;
        }
        for (InterviewPanel panel : panels) {
            System.out.println("  " + panel);
            List<Interviewer> members = placementService.getInterviewersByPanel(panel.getPanelId());
            if (members.isEmpty()) {
                System.out.println("      -> No interviewers assigned yet.");
            } else {
                for (Interviewer member : members) {
                    System.out.println("      -> " + member.getRoleSummary() + " | Email: " + member.getEmail());
                }
            }
        }
    }

    private void createSlotFlow() throws PlacementException {
        CollectionUtils.printList(placementService.getAllPanels(), "Interview Panels");
        int panelId = InputValidator.readInt(scanner, "Panel ID: ");
        LocalDate date = InputValidator.readDate(scanner, "Slot Date");
        LocalTime start = InputValidator.readTime(scanner, "Start Time");
        LocalTime end = InputValidator.readTime(scanner, "End Time");

        InterviewSlot slot = placementService.createInterviewSlot(panelId, date, start, end);
        System.out.println("  [Success] Created Slot #" + slot.getSlotId() + ": " + slot);
    }

    // ==================== 5. PLACEMENT APPLICATIONS ====================

    private void handleApplicationMenu() throws PlacementException {
        boolean back = false;
        while (!back) {
            System.out.println("\n--- Placement Applications ---");
            System.out.println("1. Apply Student for Job Role (with Eligibility Check)");
            System.out.println("2. View All Applications");
            System.out.println("3. View Prioritized Pending Queue (Highest CGPA First)");
            System.out.println("4. Update Application Status");
            System.out.println("5. Back to Main Menu");
            int ch = InputValidator.readIntInRange(scanner, "Choose option (1-5): ", 1, 5);
            switch (ch) {
                case 1:
                    CollectionUtils.printList(placementService.getAllStudents(), "Students");
                    int studentId = InputValidator.readInt(scanner, "Student ID: ");
                    CollectionUtils.printList(placementService.getAllJobRoles(true), "Active Job Opportunities");
                    int roleId = InputValidator.readInt(scanner, "Job Role ID: ");
                    String pref = InputValidator.readNonEmptyString(
                            scanner, "Interview Preference (e.g., Morning / Afternoon): ");
                    Application app = placementService.submitApplication(studentId, roleId, pref);
                    System.out.println("  [Success] Application submitted: " + app);
                    break;
                case 2:
                    CollectionUtils.printList(placementService.getAllApplications(), "Placement Applications");
                    break;
                case 3:
                    PriorityQueue<Application> pq = placementService.getPrioritizedPendingApplications();
                    System.out.println("\n--- Priority Shortlist Queue (Highest CGPA First) ---");
                    if (pq.isEmpty()) {
                        System.out.println("  No pending or shortlisted applications.");
                    } else {
                        while (!pq.isEmpty()) {
                            System.out.println("  " + pq.poll());
                        }
                    }
                    break;
                case 4:
                    CollectionUtils.printList(placementService.getAllApplications(), "Placement Applications");
                    int appId = InputValidator.readInt(scanner, "Application ID: ");
                    System.out.println("  1. PENDING  2. SHORTLISTED  3. REJECTED  4. SELECTED");
                    int st = InputValidator.readIntInRange(scanner, "New Status (1-4): ", 1, 4);
                    ApplicationStatus status = ApplicationStatus.values()[st - 1];
                    placementService.updateApplicationStatus(appId, status);
                    System.out.println("  [Success] Application status updated to " + status + ".");
                    break;
                case 5:
                    back = true;
                    break;
            }
        }
    }

    // ==================== 6-10. INTERVIEW SCHEDULING & TRACKING ====================

    private void scheduleInterviewFlow() throws PlacementException {
        List<Application> awaiting = reportService.getApplicationsAwaitingInterview();
        CollectionUtils.printList(awaiting, "Applications Awaiting Interview");
        if (awaiting.isEmpty()) {
            System.out.println("  Submit a new application first (Option 5).");
            return;
        }
        int appId = InputValidator.readInt(scanner, "Enter Application ID to schedule: ");
        Application selectedApp = placementService.getApplicationById(appId);

        List<InterviewSlot> companySlots = placementService.getAvailableSlotsForCompany(selectedApp.getCompanyId());
        CollectionUtils.printList(companySlots, "Available Slots for " + selectedApp.getCompanyName());
        if (companySlots.isEmpty()) {
            System.out.println("  No available slots for this company. Create a slot in Option 4 -> 5.");
            return;
        }

        int slotId = InputValidator.readInt(scanner, "Enter Slot ID to allocate: ");
        String remarks = InputValidator.readOptionalString(scanner, "Remarks (optional): ");
        if (remarks.isEmpty()) {
            remarks = "Technical & HR Round";
        }

        Interview interview = placementService.scheduleInterview(appId, slotId, remarks);
        System.out.println("  [Success] Interview scheduled: " + interview);
    }

    private void viewInterviewSchedulesFlow() throws PlacementException {
        System.out.println("\n--- View Interview Schedules (Sorted via Comparator) ---");
        System.out.println("1. Sort by Date & Time");
        System.out.println("2. Sort by Company Name");
        System.out.println("3. Sort by Student Name");
        int ch = InputValidator.readIntInRange(scanner, "Choose sort order (1-3): ", 1, 3);

        List<Interview> sorted;
        switch (ch) {
            case 2:
                sorted = placementService.getSortedInterviews(InterviewComparators.BY_COMPANY_NAME);
                CollectionUtils.printList(sorted, "Interview Schedules (Sorted by Company Name)");
                break;
            case 3:
                sorted = placementService.getSortedInterviews(InterviewComparators.BY_STUDENT_NAME);
                CollectionUtils.printList(sorted, "Interview Schedules (Sorted by Student Name)");
                break;
            default:
                sorted = placementService.getSortedInterviews(InterviewComparators.BY_DATE_TIME);
                CollectionUtils.printList(sorted, "Interview Schedules (Sorted by Date & Time)");
                break;
        }
    }

    private void rescheduleInterviewFlow() throws PlacementException {
        List<Interview> pending = reportService.getPendingInterviews();
        CollectionUtils.printList(pending, "Active Interviews Eligible for Rescheduling");
        if (pending.isEmpty()) {
            return;
        }
        int interviewId = InputValidator.readInt(scanner, "Enter Interview ID to reschedule: ");
        Interview current = placementService.getInterviewById(interviewId);

        List<InterviewSlot> slots = placementService.getAvailableSlotsForCompany(current.getCompanyId());
        CollectionUtils.printList(slots, "Available Slots for " + current.getCompanyName());
        if (slots.isEmpty()) {
            System.out.println("  No alternate slots available. Create a slot first in Option 4.");
            return;
        }

        int newSlotId = InputValidator.readInt(scanner, "Enter New Slot ID: ");
        String remarks = InputValidator.readNonEmptyString(scanner, "Reason / Remarks for rescheduling: ");
        Interview updated = placementService.rescheduleInterview(interviewId, newSlotId, remarks);
        System.out.println("  [Success] Interview rescheduled: " + updated);
    }

    private void cancelInterviewFlow() throws PlacementException {
        List<Interview> pending = reportService.getPendingInterviews();
        CollectionUtils.printList(pending, "Active Interviews");
        if (pending.isEmpty()) {
            return;
        }
        int interviewId = InputValidator.readInt(scanner, "Enter Interview ID to cancel: ");
        String remarks = InputValidator.readNonEmptyString(scanner, "Cancellation reason: ");
        if (InputValidator.readYesNo(scanner, "Confirm cancellation of Interview #" + interviewId)) {
            Interview cancelled = placementService.cancelInterview(interviewId, remarks);
            System.out.println("  [Success] Interview cancelled and slot freed: " + cancelled);
        }
    }

    private void updateInterviewStatusFlow() throws PlacementException {
        CollectionUtils.printList(placementService.getAllInterviews(), "All Interviews");
        int interviewId = InputValidator.readInt(scanner, "Enter Interview ID to update: ");

        System.out.println("  Select Stage: 1. SCHEDULED  2. COMPLETED  3. RESCHEDULED  4. CANCELLED");
        int st = InputValidator.readIntInRange(scanner, "Stage (1-4): ", 1, 4);
        InterviewStatus status = InterviewStatus.values()[st - 1];

        System.out.println("  Select Outcome: 1. PENDING  2. SELECTED  3. REJECTED  4. ON_HOLD");
        int oc = InputValidator.readIntInRange(scanner, "Outcome (1-4): ", 1, 4);
        InterviewOutcome outcome = InterviewOutcome.values()[oc - 1];

        String remarks = InputValidator.readNonEmptyString(scanner, "Feedback / Remarks: ");
        Interview updated = placementService.updateInterviewStatus(interviewId, status, outcome, remarks);
        System.out.println("  [Success] Updated Interview: " + updated);
    }

    // ==================== 11. REPORTS & SUMMARIES ====================

    private void handleReportsMenu() throws PlacementException {
        boolean back = false;
        while (!back) {
            System.out.println("\n--- Reports & Summaries ---");
            System.out.println("1. Company-wise Interview Schedules");
            System.out.println("2. Pending Interview Lists & Unscheduled Applications");
            System.out.println("3. Student Selection Summary & Top Candidates");
            System.out.println("4. Completed & Cancelled Interview Reports");
            System.out.println("5. Candidate-wise Interview History");
            System.out.println("6. Company x Status 2D Summary Matrix");
            System.out.println("7. Export Full Report Asynchronously (Multithreading + File I/O)");
            System.out.println("8. View Last Exported Report (FileReader)");
            System.out.println("9. View Recent Background Notifications");
            System.out.println("10. Back to Main Menu");

            int ch = InputValidator.readIntInRange(scanner, "Choose report (1-10): ", 1, 10);
            switch (ch) {
                case 1:
                    Map<String, List<Interview>> byCompany = reportService.getCompanyWiseSchedules();
                    System.out.println("\n--- Company-wise Interview Schedules ---");
                    if (byCompany.isEmpty()) {
                        System.out.println("  No interviews found.");
                    } else {
                        byCompany.forEach((company, list) -> {
                            System.out.println("\n  [Company: " + company + " | Count: " + list.size() + "]");
                            list.forEach(i -> System.out.println("    " + i));
                        });
                    }
                    break;
                case 2:
                    CollectionUtils.printList(reportService.getPendingInterviews(), "Pending / Active Interviews");
                    CollectionUtils.printList(reportService.getApplicationsAwaitingInterview(),
                            "Applications Awaiting Interview Slot");
                    break;
                case 3:
                    CollectionUtils.printList(reportService.getSelectedCandidatesReport(), "Selected Candidates");
                    CollectionUtils.printList(reportService.getTopEligibleCandidates(5),
                            "Top 5 Eligible Candidates by CGPA");
                    Set<String> depts = reportService.getDistinctRecruitingDepartments();
                    System.out.println("\n  Participating Departments (TreeSet): " + depts);
                    break;
                case 4:
                    CollectionUtils.printList(reportService.getCompletedInterviews(), "Completed Interviews");
                    CollectionUtils.printList(reportService.getCancelledInterviews(), "Cancelled Interviews");
                    break;
                case 5:
                    CollectionUtils.printList(placementService.getAllStudents(), "Students");
                    int sid = InputValidator.readInt(scanner, "Enter Student ID for history: ");
                    CollectionUtils.printList(reportService.getCandidateHistory(sid),
                            "Interview History for Student #" + sid);
                    break;
                case 6:
                    String[][] matrix = reportService.buildCompanyStatusMatrix();
                    System.out.println("\n--- Company x Status Summary Matrix (2D Array) ---");
                    for (String[] row : matrix) {
                        System.out.printf("  %-22s | %-9s | %-11s | %-9s | %-9s | %-8s%n",
                                row[0], row[1], row[2], row[3], row[4], row[5]);
                    }
                    break;
                case 7:
                    lastAsyncExporter = reportService.exportReportAsynchronously();
                    System.out.println("  [Info] Background report export thread started...");
                    waitBriefForExport(lastAsyncExporter);
                    break;
                case 8:
                    readBackExportedReport();
                    break;
                case 9:
                    List<String> notes = notificationDispatcher.getRecentNotificationsLatestFirst();
                    CollectionUtils.printList(notes, "Recent Background Notifications (Latest First)");
                    break;
                case 10:
                    back = true;
                    break;
            }
        }
    }

    private void waitBriefForExport(AsyncReportExporter exporter) {
        for (int i = 0; i < 15 && !exporter.isCompleted(); i++) {
            try {
                Thread.sleep(50);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        if (exporter.isCompleted()) {
            if (exporter.getLastError() != null) {
                System.out.println("  [Error] Export failed: " + exporter.getLastError());
            } else {
                System.out.println("  [Success] Report saved to: " + exporter.getLastExportedPath());
                System.out.println("  [Success] Backup saved to: " + exporter.getLastBackupPath());
            }
        } else {
            System.out.println("  [Info] Export is still running in background.");
        }
    }

    private void readBackExportedReport() {
        if (lastAsyncExporter == null || lastAsyncExporter.getLastExportedPath() == null) {
            System.out.println("  No exported report in this session yet. Use option 7 first.");
            return;
        }
        try {
            String content = FileStorageUtil.readTextFile(lastAsyncExporter.getLastExportedPath());
            System.out.println("\n--- Contents of " + lastAsyncExporter.getLastExportedPath() + " ---");
            System.out.println(content);
        } catch (IOException e) {
            System.out.println("  [Error] Failed to read report file: " + e.getMessage());
        }
    }
}
