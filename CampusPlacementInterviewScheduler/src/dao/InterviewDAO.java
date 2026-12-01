package dao;

import database.DatabaseConnection;
import exception.DatabaseException;
import exception.EligibilityException;
import exception.ResourceNotFoundException;
import exception.ScheduleConflictException;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import model.Interview;
import model.InterviewOutcome;
import model.InterviewStatus;

/**
 * Data Access Object for managing 'interviews' with JDBC transactions
 * and overlap conflict prevention for both students and interview panels.
 */
public class InterviewDAO {

    private static final String BASE_SELECT =
            "SELECT i.*, a.student_id, a.role_id, s.name AS student_name, s.roll_number AS student_roll, "
                    + "jr.title AS role_title, c.company_id, c.name AS company_name, "
                    + "ip.panel_id, ip.panel_name, ip.room_or_link, "
                    + "sl.slot_date, sl.start_time, sl.end_time "
                    + "FROM interviews i "
                    + "JOIN applications a ON i.application_id = a.application_id "
                    + "JOIN students s ON a.student_id = s.student_id "
                    + "JOIN job_roles jr ON a.role_id = jr.role_id "
                    + "JOIN companies c ON jr.company_id = c.company_id "
                    + "JOIN interview_slots sl ON i.slot_id = sl.slot_id "
                    + "JOIN interview_panels ip ON sl.panel_id = ip.panel_id ";

    /**
     * Schedules a new interview inside a database transaction while enforcing:
     * 1) Slot availability and panel-company compatibility
     * 2) No duplicate active interview for the same application
     * 3) No overlapping interview for the student at the same date/time
     * 4) No overlapping interview for the panel at the same date/time
     */
    public Interview scheduleInterviewTransactional(int applicationId, int slotId, String remarks)
            throws DatabaseException, ResourceNotFoundException, ScheduleConflictException, EligibilityException {
        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();
            conn.setAutoCommit(false);

            // 1. Fetch application details
            int studentId;
            int roleId;
            int appCompanyId;
            boolean studentEligible;
            String appQuery = "SELECT a.student_id, a.role_id, jr.company_id, s.is_eligible, a.status "
                    + "FROM applications a "
                    + "JOIN job_roles jr ON a.role_id = jr.role_id "
                    + "JOIN students s ON a.student_id = s.student_id "
                    + "WHERE a.application_id = ? FOR UPDATE";
            try (PreparedStatement ps = conn.prepareStatement(appQuery)) {
                ps.setInt(1, applicationId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new ResourceNotFoundException("Application not found with ID: " + applicationId);
                    }
                    studentId = rs.getInt("student_id");
                    roleId = rs.getInt("role_id");
                    appCompanyId = rs.getInt("company_id");
                    studentEligible = rs.getBoolean("is_eligible");
                    String appStatus = rs.getString("status");
                    if ("REJECTED".equals(appStatus)) {
                        throw new EligibilityException("Cannot schedule interview for a REJECTED application.");
                    }
                }
            }

            if (!studentEligible) {
                throw new EligibilityException("Student is currently marked as ineligible for placement interviews.");
            }

            // 2. Ensure application doesn't already have an active interview
            String dupCheck = "SELECT COUNT(*) FROM interviews WHERE application_id = ? AND status IN ('SCHEDULED', 'RESCHEDULED')";
            try (PreparedStatement ps = conn.prepareStatement(dupCheck)) {
                ps.setInt(1, applicationId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next() && rs.getInt(1) > 0) {
                        throw new ScheduleConflictException(
                                "Application #" + applicationId + " already has an active interview. Use Reschedule instead.");
                    }
                }
            }

            // 3. Lock and validate slot + panel
            int panelId;
            int slotCompanyId;
            Integer panelRoleId;
            boolean slotBooked;
            boolean panelAvailable;
            LocalDate slotDate;
            LocalTime startTime;
            LocalTime endTime;

            String slotQuery = "SELECT sl.panel_id, sl.slot_date, sl.start_time, sl.end_time, sl.is_booked, "
                    + "ip.company_id, ip.role_id, ip.is_available "
                    + "FROM interview_slots sl "
                    + "JOIN interview_panels ip ON sl.panel_id = ip.panel_id "
                    + "WHERE sl.slot_id = ? FOR UPDATE";
            try (PreparedStatement ps = conn.prepareStatement(slotQuery)) {
                ps.setInt(1, slotId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new ResourceNotFoundException("Interview slot not found with ID: " + slotId);
                    }
                    panelId = rs.getInt("panel_id");
                    slotDate = rs.getDate("slot_date").toLocalDate();
                    startTime = rs.getTime("start_time").toLocalTime();
                    endTime = rs.getTime("end_time").toLocalTime();
                    slotBooked = rs.getBoolean("is_booked");
                    slotCompanyId = rs.getInt("company_id");
                    int pr = rs.getInt("role_id");
                    panelRoleId = rs.wasNull() ? null : pr;
                    panelAvailable = rs.getBoolean("is_available");
                }
            }

            if (!panelAvailable) {
                throw new ScheduleConflictException("Interview panel #" + panelId + " is currently unavailable.");
            }
            if (slotBooked) {
                throw new ScheduleConflictException("Interview slot #" + slotId + " is already booked.");
            }
            if (slotCompanyId != appCompanyId) {
                throw new ScheduleConflictException(
                        "Selected slot belongs to a different company than the job application.");
            }
            if (panelRoleId != null && panelRoleId != roleId) {
                throw new ScheduleConflictException(
                        "Selected panel is assigned to a different job role.");
            }

            // 4. Prevent overlapping student schedule
            if (hasStudentConflict(conn, studentId, slotDate, startTime, endTime, -1)) {
                throw new ScheduleConflictException(
                        "Student already has another interview scheduled on " + slotDate
                                + " overlapping " + startTime + " - " + endTime + ".");
            }

            // 5. Prevent overlapping panel schedule
            if (hasPanelConflict(conn, panelId, slotDate, startTime, endTime, -1)) {
                throw new ScheduleConflictException(
                        "Panel #" + panelId + " already has an interview on " + slotDate
                                + " overlapping " + startTime + " - " + endTime + ".");
            }

            // 6. Book slot and insert interview
            try (PreparedStatement ps = conn.prepareStatement("UPDATE interview_slots SET is_booked = TRUE WHERE slot_id = ?")) {
                ps.setInt(1, slotId);
                ps.executeUpdate();
            }

            int interviewId = 0;
            String insertSql = "INSERT INTO interviews (application_id, slot_id, status, outcome, remarks) "
                    + "VALUES (?, ?, 'SCHEDULED', 'PENDING', ?)";
            try (PreparedStatement ps = conn.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, applicationId);
                ps.setInt(2, slotId);
                ps.setString(3, remarks);
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        interviewId = keys.getInt(1);
                    }
                }
            }

            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE applications SET status = 'SHORTLISTED' WHERE application_id = ? AND status = 'PENDING'")) {
                ps.setInt(1, applicationId);
                ps.executeUpdate();
            }

            conn.commit();
            return findById(interviewId);
        } catch (SQLException e) {
            rollbackQuietly(conn);
            throw new DatabaseException("Failed to schedule interview: " + e.getMessage(), e);
        } catch (RuntimeException | ResourceNotFoundException | ScheduleConflictException | EligibilityException e) {
            rollbackQuietly(conn);
            throw e;
        } finally {
            closeQuietly(conn);
        }
    }

    /**
     * Reschedules an interview to a new slot inside a transaction, freeing the old slot
     * and checking student/panel overlap conflicts on the new slot.
     */
    public Interview rescheduleInterviewTransactional(int interviewId, int newSlotId, String remarks)
            throws DatabaseException, ResourceNotFoundException, ScheduleConflictException {
        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();
            conn.setAutoCommit(false);

            int oldSlotId;
            int studentId;
            int appCompanyId;
            int roleId;
            String currentStatus;

            String fetchSql = "SELECT i.slot_id, i.status, a.student_id, a.role_id, jr.company_id "
                    + "FROM interviews i "
                    + "JOIN applications a ON i.application_id = a.application_id "
                    + "JOIN job_roles jr ON a.role_id = jr.role_id "
                    + "WHERE i.interview_id = ? FOR UPDATE";
            try (PreparedStatement ps = conn.prepareStatement(fetchSql)) {
                ps.setInt(1, interviewId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new ResourceNotFoundException("Interview not found with ID: " + interviewId);
                    }
                    oldSlotId = rs.getInt("slot_id");
                    currentStatus = rs.getString("status");
                    studentId = rs.getInt("student_id");
                    roleId = rs.getInt("role_id");
                    appCompanyId = rs.getInt("company_id");
                }
            }

            if ("COMPLETED".equals(currentStatus) || "CANCELLED".equals(currentStatus)) {
                throw new ScheduleConflictException(
                        "Cannot reschedule an interview that is already " + currentStatus + ".");
            }
            if (oldSlotId == newSlotId) {
                throw new ScheduleConflictException("New slot ID must be different from the current slot.");
            }

            // Lock and check new slot
            int newPanelId;
            int newSlotCompanyId;
            Integer newPanelRoleId;
            boolean newSlotBooked;
            boolean newPanelAvailable;
            LocalDate newDate;
            LocalTime newStart;
            LocalTime newEnd;

            String slotSql = "SELECT sl.panel_id, sl.slot_date, sl.start_time, sl.end_time, sl.is_booked, "
                    + "ip.company_id, ip.role_id, ip.is_available "
                    + "FROM interview_slots sl "
                    + "JOIN interview_panels ip ON sl.panel_id = ip.panel_id "
                    + "WHERE sl.slot_id = ? FOR UPDATE";
            try (PreparedStatement ps = conn.prepareStatement(slotSql)) {
                ps.setInt(1, newSlotId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new ResourceNotFoundException("Target slot not found with ID: " + newSlotId);
                    }
                    newPanelId = rs.getInt("panel_id");
                    newDate = rs.getDate("slot_date").toLocalDate();
                    newStart = rs.getTime("start_time").toLocalTime();
                    newEnd = rs.getTime("end_time").toLocalTime();
                    newSlotBooked = rs.getBoolean("is_booked");
                    newSlotCompanyId = rs.getInt("company_id");
                    int pr = rs.getInt("role_id");
                    newPanelRoleId = rs.wasNull() ? null : pr;
                    newPanelAvailable = rs.getBoolean("is_available");
                }
            }

            if (!newPanelAvailable || newSlotBooked) {
                throw new ScheduleConflictException("Target slot #" + newSlotId + " is unavailable or already booked.");
            }
            if (newSlotCompanyId != appCompanyId) {
                throw new ScheduleConflictException("Target slot belongs to a different company.");
            }
            if (newPanelRoleId != null && newPanelRoleId != roleId) {
                throw new ScheduleConflictException("Target panel is assigned to a different job role.");
            }
            if (hasStudentConflict(conn, studentId, newDate, newStart, newEnd, interviewId)) {
                throw new ScheduleConflictException(
                        "Student already has another interview overlapping " + newDate + " " + newStart + "-" + newEnd);
            }
            if (hasPanelConflict(conn, newPanelId, newDate, newStart, newEnd, interviewId)) {
                throw new ScheduleConflictException(
                        "Panel already has another interview overlapping " + newDate + " " + newStart + "-" + newEnd);
            }

            // Free old slot, book new slot, update interview
            try (PreparedStatement ps = conn.prepareStatement("UPDATE interview_slots SET is_booked = FALSE WHERE slot_id = ?")) {
                ps.setInt(1, oldSlotId);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = conn.prepareStatement("UPDATE interview_slots SET is_booked = TRUE WHERE slot_id = ?")) {
                ps.setInt(1, newSlotId);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE interviews SET slot_id = ?, status = 'RESCHEDULED', remarks = ? WHERE interview_id = ?")) {
                ps.setInt(1, newSlotId);
                ps.setString(2, remarks);
                ps.setInt(3, interviewId);
                ps.executeUpdate();
            }

            conn.commit();
            return findById(interviewId);
        } catch (SQLException e) {
            rollbackQuietly(conn);
            throw new DatabaseException("Failed to reschedule interview: " + e.getMessage(), e);
        } catch (RuntimeException | ResourceNotFoundException | ScheduleConflictException e) {
            rollbackQuietly(conn);
            throw e;
        } finally {
            closeQuietly(conn);
        }
    }

    /**
     * Cancels an interview and frees its booked interview slot.
     */
    public Interview cancelInterviewTransactional(int interviewId, String remarks)
            throws DatabaseException, ResourceNotFoundException, ScheduleConflictException {
        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();
            conn.setAutoCommit(false);

            int slotId;
            String currentStatus;
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT slot_id, status FROM interviews WHERE interview_id = ? FOR UPDATE")) {
                ps.setInt(1, interviewId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new ResourceNotFoundException("Interview not found with ID: " + interviewId);
                    }
                    slotId = rs.getInt("slot_id");
                    currentStatus = rs.getString("status");
                }
            }

            if ("COMPLETED".equals(currentStatus)) {
                throw new ScheduleConflictException("Cannot cancel an interview that is already COMPLETED.");
            }
            if ("CANCELLED".equals(currentStatus)) {
                throw new ScheduleConflictException("Interview #" + interviewId + " is already CANCELLED.");
            }

            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE interviews SET status = 'CANCELLED', remarks = ? WHERE interview_id = ?")) {
                ps.setString(1, remarks);
                ps.setInt(2, interviewId);
                ps.executeUpdate();
            }

            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE interview_slots SET is_booked = FALSE WHERE slot_id = ?")) {
                ps.setInt(1, slotId);
                ps.executeUpdate();
            }

            conn.commit();
            return findById(interviewId);
        } catch (SQLException e) {
            rollbackQuietly(conn);
            throw new DatabaseException("Failed to cancel interview: " + e.getMessage(), e);
        } catch (RuntimeException | ResourceNotFoundException | ScheduleConflictException e) {
            rollbackQuietly(conn);
            throw e;
        } finally {
            closeQuietly(conn);
        }
    }

    /**
     * Updates interview status and outcome. If outcome is SELECTED, updates the application
     * and marks the student as placed.
     */
    public Interview updateStatusAndOutcomeTransactional(
            int interviewId, InterviewStatus newStatus, InterviewOutcome outcome, String remarks)
            throws DatabaseException, ResourceNotFoundException {
        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();
            conn.setAutoCommit(false);

            int applicationId;
            int studentId;
            int slotId;
            String fetch = "SELECT i.application_id, i.slot_id, a.student_id "
                    + "FROM interviews i JOIN applications a ON i.application_id = a.application_id "
                    + "WHERE i.interview_id = ? FOR UPDATE";
            try (PreparedStatement ps = conn.prepareStatement(fetch)) {
                ps.setInt(1, interviewId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new ResourceNotFoundException("Interview not found with ID: " + interviewId);
                    }
                    applicationId = rs.getInt("application_id");
                    slotId = rs.getInt("slot_id");
                    studentId = rs.getInt("student_id");
                }
            }

            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE interviews SET status = ?, outcome = ?, remarks = ? WHERE interview_id = ?")) {
                ps.setString(1, newStatus.name());
                ps.setString(2, outcome.name());
                ps.setString(3, remarks);
                ps.setInt(4, interviewId);
                ps.executeUpdate();
            }

            if (newStatus == InterviewStatus.CANCELLED) {
                try (PreparedStatement ps = conn.prepareStatement("UPDATE interview_slots SET is_booked = FALSE WHERE slot_id = ?")) {
                    ps.setInt(1, slotId);
                    ps.executeUpdate();
                }
            } else if (newStatus == InterviewStatus.COMPLETED) {
                if (outcome == InterviewOutcome.SELECTED) {
                    try (PreparedStatement ps = conn.prepareStatement("UPDATE applications SET status = 'SELECTED' WHERE application_id = ?")) {
                        ps.setInt(1, applicationId);
                        ps.executeUpdate();
                    }
                    try (PreparedStatement ps = conn.prepareStatement("UPDATE students SET is_placed = TRUE WHERE student_id = ?")) {
                        ps.setInt(1, studentId);
                        ps.executeUpdate();
                    }
                } else if (outcome == InterviewOutcome.REJECTED) {
                    try (PreparedStatement ps = conn.prepareStatement("UPDATE applications SET status = 'REJECTED' WHERE application_id = ?")) {
                        ps.setInt(1, applicationId);
                        ps.executeUpdate();
                    }
                }
            }

            conn.commit();
            return findById(interviewId);
        } catch (SQLException e) {
            rollbackQuietly(conn);
            throw new DatabaseException("Failed to update interview status: " + e.getMessage(), e);
        } catch (RuntimeException | ResourceNotFoundException e) {
            rollbackQuietly(conn);
            throw e;
        } finally {
            closeQuietly(conn);
        }
    }

    public Interview findById(int interviewId) throws DatabaseException, ResourceNotFoundException {
        String sql = BASE_SELECT + "WHERE i.interview_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, interviewId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
            throw new ResourceNotFoundException("Interview not found with ID: " + interviewId);
        } catch (SQLException e) {
            throw new DatabaseException("Failed to fetch interview: " + e.getMessage(), e);
        }
    }

    public List<Interview> findAll() throws DatabaseException {
        String sql = BASE_SELECT + "ORDER BY sl.slot_date, sl.start_time";
        List<Interview> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to retrieve interviews: " + e.getMessage(), e);
        }
    }

    private boolean hasStudentConflict(Connection conn, int studentId, LocalDate date,
                                       LocalTime start, LocalTime end, int excludeInterviewId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM interviews i "
                + "JOIN applications a ON i.application_id = a.application_id "
                + "JOIN interview_slots sl ON i.slot_id = sl.slot_id "
                + "WHERE a.student_id = ? "
                + "AND i.status IN ('SCHEDULED', 'RESCHEDULED') "
                + "AND i.interview_id <> ? "
                + "AND sl.slot_date = ? "
                + "AND sl.start_time < ? AND sl.end_time > ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, studentId);
            ps.setInt(2, excludeInterviewId);
            ps.setDate(3, Date.valueOf(date));
            ps.setTime(4, Time.valueOf(end));
            ps.setTime(5, Time.valueOf(start));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    private boolean hasPanelConflict(Connection conn, int panelId, LocalDate date,
                                     LocalTime start, LocalTime end, int excludeInterviewId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM interviews i "
                + "JOIN interview_slots sl ON i.slot_id = sl.slot_id "
                + "WHERE sl.panel_id = ? "
                + "AND i.status IN ('SCHEDULED', 'RESCHEDULED') "
                + "AND i.interview_id <> ? "
                + "AND sl.slot_date = ? "
                + "AND sl.start_time < ? AND sl.end_time > ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, panelId);
            ps.setInt(2, excludeInterviewId);
            ps.setDate(3, Date.valueOf(date));
            ps.setTime(4, Time.valueOf(end));
            ps.setTime(5, Time.valueOf(start));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    private Interview mapRow(ResultSet rs) throws SQLException {
        Interview interview = new Interview(
                rs.getInt("interview_id"),
                rs.getInt("application_id"),
                rs.getInt("slot_id"),
                InterviewStatus.valueOf(rs.getString("status")),
                InterviewOutcome.valueOf(rs.getString("outcome")),
                rs.getString("remarks")
        );
        Timestamp schedTs = rs.getTimestamp("scheduled_at");
        Timestamp updTs = rs.getTimestamp("updated_at");
        interview.setScheduledAt(schedTs != null ? schedTs.toLocalDateTime() : null);
        interview.setUpdatedAt(updTs != null ? updTs.toLocalDateTime() : null);

        interview.setStudentId(rs.getInt("student_id"));
        interview.setStudentName(rs.getString("student_name"));
        interview.setStudentRollNumber(rs.getString("student_roll"));
        interview.setCompanyId(rs.getInt("company_id"));
        interview.setCompanyName(rs.getString("company_name"));
        interview.setRoleId(rs.getInt("role_id"));
        interview.setRoleTitle(rs.getString("role_title"));
        interview.setPanelId(rs.getInt("panel_id"));
        interview.setPanelName(rs.getString("panel_name"));
        interview.setRoomOrLink(rs.getString("room_or_link"));
        interview.setSlotDate(rs.getDate("slot_date").toLocalDate());
        interview.setStartTime(rs.getTime("start_time").toLocalTime());
        interview.setEndTime(rs.getTime("end_time").toLocalTime());
        return interview;
    }

    private void rollbackQuietly(Connection conn) {
        if (conn != null) {
            try {
                conn.rollback();
            } catch (SQLException ignored) {
            }
        }
    }

    private void closeQuietly(Connection conn) {
        if (conn != null) {
            try {
                conn.setAutoCommit(true);
                conn.close();
            } catch (SQLException ignored) {
            }
        }
    }
}
