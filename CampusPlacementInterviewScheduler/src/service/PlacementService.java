package service;

import dao.ApplicationDAO;
import dao.CompanyDAO;
import dao.InterviewDAO;
import dao.InterviewPanelDAO;
import dao.InterviewSlotDAO;
import dao.JobRoleDAO;
import dao.StudentDAO;
import exception.DatabaseException;
import exception.DuplicateRecordException;
import exception.EligibilityException;
import exception.InvalidInputException;
import exception.ResourceNotFoundException;
import exception.ScheduleConflictException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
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
import model.Student;
import utility.CollectionUtils;
import utility.EligibilityRule;
import utility.InputValidator;

/**
 * Core business service coordinating DAOs, eligibility validation,
 * HashMap lookup caches, PriorityQueue shortlisting, and notifications.
 */
public class PlacementService {
    private final StudentDAO studentDAO = new StudentDAO();
    private final CompanyDAO companyDAO = new CompanyDAO();
    private final JobRoleDAO jobRoleDAO = new JobRoleDAO();
    private final InterviewPanelDAO panelDAO = new InterviewPanelDAO();
    private final ApplicationDAO applicationDAO = new ApplicationDAO();
    private final InterviewSlotDAO slotDAO = new InterviewSlotDAO();
    private final InterviewDAO interviewDAO = new InterviewDAO();

    // HashMap caches for quick ID-based lookup
    private Map<Integer, Student> studentCache = new HashMap<>();
    private Map<Integer, Company> companyCache = new HashMap<>();
    private Map<Integer, Application> applicationCache = new HashMap<>();

    private final NotificationDispatcher notificationDispatcher;

    public PlacementService(NotificationDispatcher notificationDispatcher) {
        this.notificationDispatcher = notificationDispatcher;
    }

    public void refreshCaches() throws DatabaseException {
        studentCache = CollectionUtils.indexById(studentDAO.findAll());
        companyCache = CollectionUtils.indexById(companyDAO.findAll());
        applicationCache = CollectionUtils.indexById(applicationDAO.findAll());
    }

    public Map<Integer, Student> getStudentCache() {
        return studentCache;
    }

    public Map<Integer, Company> getCompanyCache() {
        return companyCache;
    }

    public Map<Integer, Application> getApplicationCache() {
        return applicationCache;
    }

    // ==================== STUDENT MANAGEMENT ====================

    public Student registerStudent(Student student)
            throws InvalidInputException, DatabaseException, DuplicateRecordException {
        InputValidator.validateEmail(student.getEmail());
        InputValidator.validateCgpa(student.getCgpa());
        Student saved = studentDAO.create(student);
        studentCache.put(saved.getId(), saved);
        notificationDispatcher.enqueue("Registered student: " + saved.getName() + " (" + saved.getRollNumber() + ")");
        return saved;
    }

    public List<Student> getAllStudents() throws DatabaseException {
        List<Student> list = studentDAO.findAll();
        studentCache = CollectionUtils.indexById(list);
        return list;
    }

    public Student getStudentById(int id) throws DatabaseException, ResourceNotFoundException {
        return studentDAO.findById(id);
    }

    public void updateStudent(Student student)
            throws InvalidInputException, DatabaseException, ResourceNotFoundException, DuplicateRecordException {
        InputValidator.validateEmail(student.getEmail());
        InputValidator.validateCgpa(student.getCgpa());
        studentDAO.update(student);
        studentCache.put(student.getId(), student);
    }

    public void deleteStudent(int studentId) throws DatabaseException, ResourceNotFoundException {
        studentDAO.delete(studentId);
        studentCache.remove(studentId);
    }

    // ==================== COMPANY MANAGEMENT ====================

    public Company registerCompany(Company company)
            throws InvalidInputException, DatabaseException, DuplicateRecordException {
        InputValidator.validateEmail(company.getContactEmail());
        Company saved = companyDAO.create(company);
        companyCache.put(saved.getId(), saved);
        notificationDispatcher.enqueue("Registered company: " + saved.getName());
        return saved;
    }

    public List<Company> getAllCompanies() throws DatabaseException {
        List<Company> list = companyDAO.findAll();
        companyCache = CollectionUtils.indexById(list);
        return list;
    }

    public Company getCompanyById(int companyId) throws DatabaseException, ResourceNotFoundException {
        return companyDAO.findById(companyId);
    }

    public void updateCompany(Company company)
            throws InvalidInputException, DatabaseException, ResourceNotFoundException, DuplicateRecordException {
        InputValidator.validateEmail(company.getContactEmail());
        companyDAO.update(company);
        companyCache.put(company.getId(), company);
    }

    public void deleteCompany(int companyId) throws DatabaseException, ResourceNotFoundException {
        companyDAO.delete(companyId);
        companyCache.remove(companyId);
    }

    // ==================== JOB ROLE MANAGEMENT ====================

    public JobRole addJobRole(JobRole role)
            throws InvalidInputException, DatabaseException, DuplicateRecordException, ResourceNotFoundException {
        InputValidator.validateCgpa(role.getMinCgpa());
        if (role.getPackageLpa() <= 0 || role.getMaxOpenings() <= 0) {
            throw new InvalidInputException("Package (LPA) and openings must be positive.");
        }
        companyDAO.findById(role.getCompanyId());
        JobRole created = jobRoleDAO.create(role);
        notificationDispatcher.enqueue("Added job role '" + created.getTitle() + "' for Company #" + created.getCompanyId());
        return created;
    }

    public List<JobRole> getAllJobRoles(boolean activeOnly) throws DatabaseException {
        return jobRoleDAO.findAll(activeOnly);
    }

    public JobRole getJobRoleById(int roleId) throws DatabaseException, ResourceNotFoundException {
        return jobRoleDAO.findById(roleId);
    }

    public void updateJobRole(JobRole role)
            throws InvalidInputException, DatabaseException, ResourceNotFoundException {
        InputValidator.validateCgpa(role.getMinCgpa());
        jobRoleDAO.update(role);
    }

    public void deleteJobRole(int roleId) throws DatabaseException, ResourceNotFoundException {
        jobRoleDAO.delete(roleId);
    }

    // ==================== PANEL & INTERVIEWER MANAGEMENT ====================

    public InterviewPanel addInterviewPanel(InterviewPanel panel)
            throws DatabaseException, DuplicateRecordException, ResourceNotFoundException {
        companyDAO.findById(panel.getCompanyId());
        if (panel.getRoleId() != null) {
            jobRoleDAO.findById(panel.getRoleId());
        }
        InterviewPanel created = panelDAO.createPanel(panel);
        notificationDispatcher.enqueue("Created interview panel: " + created.getPanelName());
        return created;
    }

    public List<InterviewPanel> getAllPanels() throws DatabaseException {
        return panelDAO.findAllPanels();
    }

    public void setPanelAvailability(int panelId, boolean available)
            throws DatabaseException, ResourceNotFoundException {
        panelDAO.updatePanelAvailability(panelId, available);
    }

    public void deletePanel(int panelId) throws DatabaseException, ResourceNotFoundException {
        panelDAO.deletePanel(panelId);
    }

    public Interviewer addInterviewer(Interviewer interviewer)
            throws InvalidInputException, DatabaseException, DuplicateRecordException, ResourceNotFoundException {
        InputValidator.validateEmail(interviewer.getEmail());
        panelDAO.findPanelById(interviewer.getPanelId());
        return panelDAO.addInterviewer(interviewer);
    }

    public List<Interviewer> getInterviewersByPanel(int panelId) throws DatabaseException {
        return panelDAO.findInterviewersByPanel(panelId);
    }

    public List<Interviewer> getAllInterviewers() throws DatabaseException {
        return panelDAO.findAllInterviewers();
    }

    // ==================== PLACEMENT APPLICATIONS ====================

    /**
     * Validates student eligibility using functional EligibilityRule lambdas
     * and HashSet skill matching before recording an application.
     */
    public Application submitApplication(int studentId, int roleId, String preferredSlot)
            throws DatabaseException, ResourceNotFoundException, EligibilityException, DuplicateRecordException {
        Student student = studentDAO.findById(studentId);
        JobRole role = jobRoleDAO.findById(roleId);

        EligibilityRule activeAndEligibleRule = (s, r) -> s.isEligible() && !s.isPlaced() && r.isActive();
        EligibilityRule cgpaRule = (s, r) -> s.getCgpa() >= r.getMinCgpa();
        EligibilityRule skillRule = (s, r) -> {
            Set<String> required = r.getRequiredSkillSet();
            if (required.isEmpty()) {
                return true;
            }
            Set<String> studentSkills = new HashSet<>(s.getNormalizedSkillSet());
            studentSkills.retainAll(required);
            return !studentSkills.isEmpty();
        };

        if (!role.isActive()) {
            throw new EligibilityException("Job role '" + role.getTitle() + "' is currently closed.");
        }
        if (!student.isEligible()) {
            throw new EligibilityException("Student " + student.getName() + " is marked ineligible for placements.");
        }
        if (student.isPlaced()) {
            throw new EligibilityException("Student " + student.getName() + " is already placed.");
        }
        if (!activeAndEligibleRule.test(student, role)) {
            throw new EligibilityException("Student does not meet active placement policy.");
        }
        if (!cgpaRule.test(student, role)) {
            throw new EligibilityException(String.format(
                    "CGPA requirement not met: Student has %.2f, but '%s' requires %.2f.",
                    student.getCgpa(), role.getTitle(), role.getMinCgpa()));
        }
        if (!skillRule.test(student, role)) {
            throw new EligibilityException(
                    "Skill requirement not met: Student needs at least one skill from [" + role.getRequiredSkills() + "].");
        }

        Application app = new Application(studentId, roleId, preferredSlot);
        Application saved = applicationDAO.create(app);
        Application hydrated = applicationDAO.findById(saved.getApplicationId());
        applicationCache.put(hydrated.getId(), hydrated);
        notificationDispatcher.enqueue(
                "Application #" + hydrated.getApplicationId() + " submitted: "
                        + hydrated.getStudentName() + " -> " + hydrated.getCompanyName() + " (" + hydrated.getRoleTitle() + ")");
        return hydrated;
    }

    public List<Application> getAllApplications() throws DatabaseException {
        List<Application> apps = applicationDAO.findAll();
        applicationCache = CollectionUtils.indexById(apps);
        return apps;
    }

    /**
     * Uses a PriorityQueue to rank pending/shortlisted applications by highest CGPA first.
     */
    public PriorityQueue<Application> getPrioritizedPendingApplications() throws DatabaseException {
        PriorityQueue<Application> pq = new PriorityQueue<>(
                Comparator.comparingDouble(Application::getStudentCgpa).reversed()
                        .thenComparingInt(Application::getApplicationId));
        for (Application app : applicationDAO.findAll()) {
            if (app.getStatus() == ApplicationStatus.PENDING || app.getStatus() == ApplicationStatus.SHORTLISTED) {
                pq.offer(app);
            }
        }
        return pq;
    }

    public void updateApplicationStatus(int applicationId, ApplicationStatus status)
            throws DatabaseException, ResourceNotFoundException {
        applicationDAO.updateStatus(applicationId, status);
    }

    // ==================== SLOTS & INTERVIEW SCHEDULING ====================

    public InterviewSlot createInterviewSlot(int panelId, LocalDate date, LocalTime start, LocalTime end)
            throws InvalidInputException, DatabaseException, ResourceNotFoundException, ScheduleConflictException {
        if (!end.isAfter(start)) {
            throw new InvalidInputException("End time must be after start time.");
        }
        panelDAO.findPanelById(panelId);
        InterviewSlot slot = slotDAO.create(new InterviewSlot(panelId, date, start, end));
        notificationDispatcher.enqueue(
                "Created interview slot #" + slot.getSlotId() + " for Panel #" + panelId + " on " + date + " " + start + "-" + end);
        return slotDAO.findById(slot.getSlotId());
    }

    public List<InterviewSlot> getAllSlots(boolean availableOnly) throws DatabaseException {
        return slotDAO.findAll(availableOnly);
    }

    public List<InterviewSlot> getAvailableSlotsForCompany(int companyId) throws DatabaseException {
        return slotDAO.findAvailableByCompany(companyId);
    }

    public void deleteSlot(int slotId) throws DatabaseException, ResourceNotFoundException {
        slotDAO.delete(slotId);
    }

    public Interview scheduleInterview(int applicationId, int slotId, String remarks)
            throws DatabaseException, ResourceNotFoundException, ScheduleConflictException, EligibilityException {
        Interview interview = interviewDAO.scheduleInterviewTransactional(applicationId, slotId, remarks);
        notificationDispatcher.enqueue(
                "SCHEDULED Interview #" + interview.getInterviewId() + ": "
                        + interview.getStudentName() + " with " + interview.getCompanyName()
                        + " on " + interview.getSlotDate() + " at " + interview.getStartTime());
        return interview;
    }

    public Interview rescheduleInterview(int interviewId, int newSlotId, String remarks)
            throws DatabaseException, ResourceNotFoundException, ScheduleConflictException {
        Interview interview = interviewDAO.rescheduleInterviewTransactional(interviewId, newSlotId, remarks);
        notificationDispatcher.enqueue(
                "RESCHEDULED Interview #" + interview.getInterviewId() + ": "
                        + interview.getStudentName() + " moved to "
                        + interview.getSlotDate() + " at " + interview.getStartTime());
        return interview;
    }

    public Interview cancelInterview(int interviewId, String remarks)
            throws DatabaseException, ResourceNotFoundException, ScheduleConflictException {
        Interview interview = interviewDAO.cancelInterviewTransactional(interviewId, remarks);
        notificationDispatcher.enqueue(
                "CANCELLED Interview #" + interview.getInterviewId() + " for "
                        + interview.getStudentName() + " (" + interview.getCompanyName() + ")");
        return interview;
    }

    public Interview updateInterviewStatus(int interviewId, InterviewStatus status, InterviewOutcome outcome, String remarks)
            throws DatabaseException, ResourceNotFoundException {
        Interview updated = interviewDAO.updateStatusAndOutcomeTransactional(interviewId, status, outcome, remarks);
        notificationDispatcher.enqueue(
                "UPDATED Interview #" + updated.getInterviewId() + " -> Status: "
                        + status + ", Outcome: " + outcome + " (" + updated.getStudentName() + ")");
        return updated;
    }

    public List<Interview> getAllInterviews() throws DatabaseException {
        return interviewDAO.findAll();
    }

    public List<Interview> getSortedInterviews(Comparator<Interview> comparator) throws DatabaseException {
        List<Interview> list = interviewDAO.findAll();
        list.sort(comparator);
        return list;
    }

    public Interview getInterviewById(int interviewId) throws DatabaseException, ResourceNotFoundException {
        return interviewDAO.findById(interviewId);
    }

    public Application getApplicationById(int applicationId) throws DatabaseException, ResourceNotFoundException {
        return applicationDAO.findById(applicationId);
    }
}
