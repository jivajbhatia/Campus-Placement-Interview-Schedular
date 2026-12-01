package service;

import exception.DatabaseException;
import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;
import model.Application;
import model.ApplicationStatus;
import model.Interview;
import model.InterviewOutcome;
import model.InterviewStatus;
import model.Student;
import utility.FileStorageUtil;
import utility.InterviewComparators;

/**
 * Generates analytical reports using Java Stream API, Lambdas,
 * LinkedHashMap, TreeMap, TreeSet, and a 2D summary matrix.
 */
public class ReportService {
    private final PlacementService placementService;

    public ReportService(PlacementService placementService) {
        this.placementService = placementService;
    }

    /**
     * 1. Company-wise interview schedules grouped with LinkedHashMap and sorted by date/time.
     */
    public Map<String, List<Interview>> getCompanyWiseSchedules() throws DatabaseException {
        return placementService.getAllInterviews().stream()
                .sorted(InterviewComparators.BY_COMPANY_NAME)
                .collect(Collectors.groupingBy(
                        Interview::getCompanyName,
                        LinkedHashMap::new,
                        Collectors.toList()));
    }

    /**
     * 2a. Upcoming/active interviews (SCHEDULED or RESCHEDULED).
     */
    public List<Interview> getPendingInterviews() throws DatabaseException {
        return placementService.getAllInterviews().stream()
                .filter(i -> i.getStatus() == InterviewStatus.SCHEDULED
                        || i.getStatus() == InterviewStatus.RESCHEDULED)
                .sorted(InterviewComparators.BY_DATE_TIME)
                .collect(Collectors.toList());
    }

    /**
     * 2b. Applications still awaiting interview scheduling.
     */
    public List<Application> getApplicationsAwaitingInterview() throws DatabaseException {
        Set<Integer> scheduledAppIds = placementService.getAllInterviews().stream()
                .filter(i -> i.getStatus() != InterviewStatus.CANCELLED)
                .map(Interview::getApplicationId)
                .collect(Collectors.toSet());

        return placementService.getAllApplications().stream()
                .filter(a -> a.getStatus() == ApplicationStatus.PENDING
                        || a.getStatus() == ApplicationStatus.SHORTLISTED)
                .filter(a -> !scheduledAppIds.contains(a.getApplicationId()))
                .collect(Collectors.toList());
    }

    /**
     * 3. Student selection summary (selected interviews + placed students + distinct recruiting companies).
     */
    public List<Interview> getSelectedCandidatesReport() throws DatabaseException {
        return placementService.getAllInterviews().stream()
                .filter(i -> i.getOutcome() == InterviewOutcome.SELECTED)
                .sorted(InterviewComparators.BY_STUDENT_NAME)
                .collect(Collectors.toList());
    }

    public List<Student> getTopEligibleCandidates(int limit) throws DatabaseException {
        return placementService.getAllStudents().stream()
                .filter(Student::isEligible)
                .sorted((a, b) -> Double.compare(b.getCgpa(), a.getCgpa()))
                .limit(limit)
                .collect(Collectors.toList());
    }

    public Set<String> getDistinctRecruitingDepartments() throws DatabaseException {
        return placementService.getAllStudents().stream()
                .map(Student::getDepartment)
                .distinct()
                .collect(Collectors.toCollection(TreeSet::new));
    }

    /**
     * 4. Completed and Cancelled interview reports.
     */
    public List<Interview> getCompletedInterviews() throws DatabaseException {
        return placementService.getAllInterviews().stream()
                .filter(i -> i.getStatus() == InterviewStatus.COMPLETED)
                .sorted(InterviewComparators.BY_DATE_TIME)
                .collect(Collectors.toList());
    }

    public List<Interview> getCancelledInterviews() throws DatabaseException {
        return placementService.getAllInterviews().stream()
                .filter(i -> i.getStatus() == InterviewStatus.CANCELLED)
                .sorted(InterviewComparators.BY_DATE_TIME)
                .collect(Collectors.toList());
    }

    /**
     * 5. Candidate-wise interview history for a given student ID.
     */
    public List<Interview> getCandidateHistory(int studentId) throws DatabaseException {
        return placementService.getAllInterviews().stream()
                .filter(i -> i.getStudentId() == studentId)
                .sorted(InterviewComparators.BY_DATE_TIME)
                .collect(Collectors.toList());
    }

    /**
     * Date-wise interview distribution using TreeMap.
     */
    public Map<LocalDate, List<Interview>> getDateWiseScheduleSummary() throws DatabaseException {
        return placementService.getAllInterviews().stream()
                .filter(i -> i.getSlotDate() != null)
                .sorted(InterviewComparators.BY_DATE_TIME)
                .collect(Collectors.groupingBy(
                        Interview::getSlotDate,
                        TreeMap::new,
                        Collectors.toList()));
    }

    /**
     * Builds a 2D array (multidimensional array) summary matrix:
     * Rows = Companies, Columns = [Company, Scheduled, Rescheduled, Completed, Cancelled, Selected].
     */
    public String[][] buildCompanyStatusMatrix() throws DatabaseException {
        Map<String, List<Interview>> byCompany = getCompanyWiseSchedules();
        List<String> companies = new ArrayList<>(byCompany.keySet());
        String[][] matrix = new String[companies.size() + 1][6];

        matrix[0] = new String[]{"Company", "Scheduled", "Rescheduled", "Completed", "Cancelled", "Selected"};
        for (int r = 0; r < companies.size(); r++) {
            String company = companies.get(r);
            List<Interview> list = byCompany.get(company);
            long scheduled = list.stream().filter(i -> i.getStatus() == InterviewStatus.SCHEDULED).count();
            long rescheduled = list.stream().filter(i -> i.getStatus() == InterviewStatus.RESCHEDULED).count();
            long completed = list.stream().filter(i -> i.getStatus() == InterviewStatus.COMPLETED).count();
            long cancelled = list.stream().filter(i -> i.getStatus() == InterviewStatus.CANCELLED).count();
            long selected = list.stream().filter(i -> i.getOutcome() == InterviewOutcome.SELECTED).count();

            matrix[r + 1][0] = company;
            matrix[r + 1][1] = String.valueOf(scheduled);
            matrix[r + 1][2] = String.valueOf(rescheduled);
            matrix[r + 1][3] = String.valueOf(completed);
            matrix[r + 1][4] = String.valueOf(cancelled);
            matrix[r + 1][5] = String.valueOf(selected);
        }
        return matrix;
    }

    /**
     * Builds a comprehensive plain-text placement report using StringBuilder.
     */
    public String buildFullTextReport() throws DatabaseException {
        StringBuilder sb = new StringBuilder();
        sb.append("====================================================================\n");
        sb.append("   CAMPUS PLACEMENT INTERVIEW SCHEDULER - SUMMARY REPORT (JAVA-P078)\n");
        sb.append("====================================================================\n\n");

        sb.append("1. COMPANY-WISE INTERVIEW MATRIX\n");
        String[][] matrix = buildCompanyStatusMatrix();
        for (String[] row : matrix) {
            sb.append(String.format("  %-22s | %-9s | %-11s | %-9s | %-9s | %-8s%n",
                    row[0], row[1], row[2], row[3], row[4], row[5]));
        }

        sb.append("\n2. PENDING / UPCOMING INTERVIEWS\n");
        List<Interview> pending = getPendingInterviews();
        if (pending.isEmpty()) {
            sb.append("  None.\n");
        } else {
            pending.forEach(i -> sb.append("  ").append(i).append("\n"));
        }

        sb.append("\n3. STUDENT SELECTION SUMMARY\n");
        List<Interview> selected = getSelectedCandidatesReport();
        if (selected.isEmpty()) {
            sb.append("  No selections recorded yet.\n");
        } else {
            selected.forEach(i -> sb.append("  ").append(i.getStudentName())
                    .append(" (").append(i.getStudentRollNumber()).append(") -> ")
                    .append(i.getCompanyName()).append(" [").append(i.getRoleTitle()).append("]\n"));
        }

        sb.append("\n4. COMPLETED INTERVIEWS\n");
        List<Interview> completed = getCompletedInterviews();
        if (completed.isEmpty()) {
            sb.append("  None.\n");
        } else {
            completed.forEach(i -> sb.append("  ").append(i).append("\n"));
        }

        sb.append("\n5. CANCELLED INTERVIEWS\n");
        List<Interview> cancelled = getCancelledInterviews();
        if (cancelled.isEmpty()) {
            sb.append("  None.\n");
        } else {
            cancelled.forEach(i -> sb.append("  ").append(i).append("\n"));
        }

        return sb.toString();
    }

    /**
     * Synchronously writes the report to disk and returns the saved file path.
     */
    public String exportReportSynchronously() throws DatabaseException, IOException {
        String content = buildFullTextReport();
        return FileStorageUtil.writeReportFile("latest_placement_report.txt", content);
    }

    /**
     * Launches a background Thread to export the full placement report asynchronously.
     */
    public AsyncReportExporter exportReportAsynchronously() throws DatabaseException {
        String content = buildFullTextReport();
        AsyncReportExporter exporter = new AsyncReportExporter(content);
        Thread exportThread = new Thread(exporter, "AsyncReportExporter-Thread");
        exportThread.start();
        return exporter;
    }
}
