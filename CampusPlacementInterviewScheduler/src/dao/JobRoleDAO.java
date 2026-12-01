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
import java.util.ArrayList;
import java.util.List;
import model.JobRole;

/**
 * Data Access Object for CRUD operations on the 'job_roles' table.
 */
public class JobRoleDAO {

    public JobRole create(JobRole role) throws DatabaseException, DuplicateRecordException {
        String sql = "INSERT INTO job_roles (company_id, title, description, required_skills, min_cgpa, package_lpa, max_openings, is_active) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, role.getCompanyId());
            ps.setString(2, role.getTitle());
            ps.setString(3, role.getDescription());
            ps.setString(4, role.getRequiredSkills());
            ps.setDouble(5, role.getMinCgpa());
            ps.setDouble(6, role.getPackageLpa());
            ps.setInt(7, role.getMaxOpenings());
            ps.setBoolean(8, role.isActive());

            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    role.setRoleId(keys.getInt(1));
                }
            }
            return role;
        } catch (SQLException e) {
            if (e.getErrorCode() == 1062) {
                throw new DuplicateRecordException("This company already has a job role titled '" + role.getTitle() + "'.");
            }
            throw new DatabaseException("Failed to create job role: " + e.getMessage(), e);
        }
    }

    public JobRole findById(int roleId) throws DatabaseException, ResourceNotFoundException {
        String sql = "SELECT jr.*, c.name AS company_name "
                + "FROM job_roles jr JOIN companies c ON jr.company_id = c.company_id "
                + "WHERE jr.role_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, roleId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
            throw new ResourceNotFoundException("Job role not found with ID: " + roleId);
        } catch (SQLException e) {
            throw new DatabaseException("Failed to fetch job role: " + e.getMessage(), e);
        }
    }

    public List<JobRole> findAll(boolean activeOnly) throws DatabaseException {
        String sql = "SELECT jr.*, c.name AS company_name "
                + "FROM job_roles jr JOIN companies c ON jr.company_id = c.company_id "
                + (activeOnly ? "WHERE jr.is_active = TRUE " : "")
                + "ORDER BY c.name, jr.title";
        List<JobRole> roles = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                roles.add(mapRow(rs));
            }
            return roles;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to retrieve job roles: " + e.getMessage(), e);
        }
    }

    public List<JobRole> findByCompanyId(int companyId) throws DatabaseException {
        String sql = "SELECT jr.*, c.name AS company_name "
                + "FROM job_roles jr JOIN companies c ON jr.company_id = c.company_id "
                + "WHERE jr.company_id = ? ORDER BY jr.title";
        List<JobRole> roles = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, companyId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    roles.add(mapRow(rs));
                }
            }
            return roles;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to retrieve roles for company: " + e.getMessage(), e);
        }
    }

    public void update(JobRole role) throws DatabaseException, ResourceNotFoundException {
        String sql = "UPDATE job_roles SET title = ?, description = ?, required_skills = ?, "
                + "min_cgpa = ?, package_lpa = ?, max_openings = ?, is_active = ? WHERE role_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, role.getTitle());
            ps.setString(2, role.getDescription());
            ps.setString(3, role.getRequiredSkills());
            ps.setDouble(4, role.getMinCgpa());
            ps.setDouble(5, role.getPackageLpa());
            ps.setInt(6, role.getMaxOpenings());
            ps.setBoolean(7, role.isActive());
            ps.setInt(8, role.getRoleId());

            int rows = ps.executeUpdate();
            if (rows == 0) {
                throw new ResourceNotFoundException("Job role not found with ID: " + role.getRoleId());
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to update job role: " + e.getMessage(), e);
        }
    }

    public void delete(int roleId) throws DatabaseException, ResourceNotFoundException {
        String sql = "DELETE FROM job_roles WHERE role_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, roleId);
            int rows = ps.executeUpdate();
            if (rows == 0) {
                throw new ResourceNotFoundException("Job role not found with ID: " + roleId);
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to delete job role: " + e.getMessage(), e);
        }
    }

    private JobRole mapRow(ResultSet rs) throws SQLException {
        return new JobRole(
                rs.getInt("role_id"),
                rs.getInt("company_id"),
                rs.getString("company_name"),
                rs.getString("title"),
                rs.getString("description"),
                rs.getString("required_skills"),
                rs.getDouble("min_cgpa"),
                rs.getDouble("package_lpa"),
                rs.getInt("max_openings"),
                rs.getBoolean("is_active")
        );
    }
}
