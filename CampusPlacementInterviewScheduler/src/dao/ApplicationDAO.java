package dao;

import database.DatabaseConnection;
import exception.DatabaseException;
import exception.DuplicateRecordException;
import exception.ResourceNotFoundException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import model.Application;
import model.ApplicationStatus;

/**
 * Data Access Object for CRUD operations on the 'applications' table.
 */
public class ApplicationDAO {

    private static final String BASE_SELECT =
            "SELECT a.*, s.name AS student_name, s.roll_number AS student_roll, s.cgpa AS student_cgpa, "
                    + "jr.title AS role_title, c.company_id AS company_id, c.name AS company_name "
                    + "FROM applications a "
                    + "JOIN students s ON a.student_id = s.student_id "
                    + "JOIN job_roles jr ON a.role_id = jr.role_id "
                    + "JOIN companies c ON jr.company_id = c.company_id ";

    public Application create(Application application)
            throws DatabaseException, DuplicateRecordException {
        String sql = "INSERT INTO applications (student_id, role_id, status, preferred_slot) VALUES (?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, application.getStudentId());
            ps.setInt(2, application.getRoleId());
            ps.setString(3, application.getStatus().name());
            ps.setString(4, application.getPreferredSlot());

            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    application.setApplicationId(keys.getInt(1));
                }
            }
            return application;
        } catch (SQLException e) {
            if (e.getErrorCode() == 1062) {
                throw new DuplicateRecordException(
                        "This student has already applied for the selected job role.");
            }
            throw new DatabaseException("Failed to submit application: " + e.getMessage(), e);
        }
    }

    public Application findById(int applicationId)
            throws DatabaseException, ResourceNotFoundException {
        String sql = BASE_SELECT + "WHERE a.application_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, applicationId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
            throw new ResourceNotFoundException("Application not found with ID: " + applicationId);
        } catch (SQLException e) {
            throw new DatabaseException("Failed to fetch application: " + e.getMessage(), e);
        }
    }

    public List<Application> findAll() throws DatabaseException {
        String sql = BASE_SELECT + "ORDER BY a.application_id";
        List<Application> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to retrieve applications: " + e.getMessage(), e);
        }
    }

    public List<Application> findByStudentId(int studentId) throws DatabaseException {
        String sql = BASE_SELECT + "WHERE a.student_id = ? ORDER BY a.application_id";
        List<Application> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, studentId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to fetch student applications: " + e.getMessage(), e);
        }
    }

    public void updateStatus(int applicationId, ApplicationStatus status)
            throws DatabaseException, ResourceNotFoundException {
        String sql = "UPDATE applications SET status = ? WHERE application_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setInt(2, applicationId);
            int rows = ps.executeUpdate();
            if (rows == 0) {
                throw new ResourceNotFoundException("Application not found with ID: " + applicationId);
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to update application status: " + e.getMessage(), e);
        }
    }

    public void delete(int applicationId) throws DatabaseException, ResourceNotFoundException {
        String sql = "DELETE FROM applications WHERE application_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, applicationId);
            int rows = ps.executeUpdate();
            if (rows == 0) {
                throw new ResourceNotFoundException("Application not found with ID: " + applicationId);
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to delete application: " + e.getMessage(), e);
        }
    }

    private Application mapRow(ResultSet rs) throws SQLException {
        Timestamp ts = rs.getTimestamp("applied_at");
        Application app = new Application(
                rs.getInt("application_id"),
                rs.getInt("student_id"),
                rs.getInt("role_id"),
                ApplicationStatus.valueOf(rs.getString("status")),
                rs.getString("preferred_slot"),
                ts != null ? ts.toLocalDateTime() : null
        );
        app.setStudentName(rs.getString("student_name"));
        app.setStudentRollNumber(rs.getString("student_roll"));
        app.setStudentCgpa(rs.getDouble("student_cgpa"));
        app.setRoleTitle(rs.getString("role_title"));
        app.setCompanyId(rs.getInt("company_id"));
        app.setCompanyName(rs.getString("company_name"));
        return app;
    }
}
