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
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import model.InterviewPanel;
import model.Interviewer;

/**
 * Data Access Object for managing 'interview_panels' and 'interviewers'.
 */
public class InterviewPanelDAO {

    public InterviewPanel createPanel(InterviewPanel panel)
            throws DatabaseException, DuplicateRecordException {
        String sql = "INSERT INTO interview_panels (company_id, role_id, panel_name, room_or_link, is_available) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, panel.getCompanyId());
            if (panel.getRoleId() != null) {
                ps.setInt(2, panel.getRoleId());
            } else {
                ps.setNull(2, Types.INTEGER);
            }
            ps.setString(3, panel.getPanelName());
            ps.setString(4, panel.getRoomOrLink());
            ps.setBoolean(5, panel.isAvailable());

            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    panel.setPanelId(keys.getInt(1));
                }
            }
            return panel;
        } catch (SQLException e) {
            if (e.getErrorCode() == 1062) {
                throw new DuplicateRecordException(
                        "Panel '" + panel.getPanelName() + "' already exists for this company.");
            }
            throw new DatabaseException("Failed to create interview panel: " + e.getMessage(), e);
        }
    }

    public InterviewPanel findPanelById(int panelId)
            throws DatabaseException, ResourceNotFoundException {
        String sql = "SELECT ip.*, c.name AS company_name, jr.title AS role_title "
                + "FROM interview_panels ip "
                + "JOIN companies c ON ip.company_id = c.company_id "
                + "LEFT JOIN job_roles jr ON ip.role_id = jr.role_id "
                + "WHERE ip.panel_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, panelId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapPanelRow(rs);
                }
            }
            throw new ResourceNotFoundException("Interview panel not found with ID: " + panelId);
        } catch (SQLException e) {
            throw new DatabaseException("Failed to fetch panel: " + e.getMessage(), e);
        }
    }

    public List<InterviewPanel> findAllPanels() throws DatabaseException {
        String sql = "SELECT ip.*, c.name AS company_name, jr.title AS role_title "
                + "FROM interview_panels ip "
                + "JOIN companies c ON ip.company_id = c.company_id "
                + "LEFT JOIN job_roles jr ON ip.role_id = jr.role_id "
                + "ORDER BY c.name, ip.panel_name";
        List<InterviewPanel> panels = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                panels.add(mapPanelRow(rs));
            }
            return panels;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to retrieve panels: " + e.getMessage(), e);
        }
    }

    public void updatePanelAvailability(int panelId, boolean available)
            throws DatabaseException, ResourceNotFoundException {
        String sql = "UPDATE interview_panels SET is_available = ? WHERE panel_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, available);
            ps.setInt(2, panelId);
            int rows = ps.executeUpdate();
            if (rows == 0) {
                throw new ResourceNotFoundException("Interview panel not found with ID: " + panelId);
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to update panel availability: " + e.getMessage(), e);
        }
    }

    public void deletePanel(int panelId) throws DatabaseException, ResourceNotFoundException {
        String sql = "DELETE FROM interview_panels WHERE panel_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, panelId);
            int rows = ps.executeUpdate();
            if (rows == 0) {
                throw new ResourceNotFoundException("Interview panel not found with ID: " + panelId);
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to delete panel (ensure no booked interviews depend on it): " + e.getMessage(), e);
        }
    }

    public Interviewer addInterviewer(Interviewer interviewer)
            throws DatabaseException, DuplicateRecordException {
        String sql = "INSERT INTO interviewers (panel_id, name, email, phone, designation, expertise) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, interviewer.getPanelId());
            ps.setString(2, interviewer.getName());
            ps.setString(3, interviewer.getEmail());
            ps.setString(4, interviewer.getPhone());
            ps.setString(5, interviewer.getDesignation());
            ps.setString(6, interviewer.getExpertise());

            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    interviewer.setId(keys.getInt(1));
                }
            }
            return interviewer;
        } catch (SQLException e) {
            if (e.getErrorCode() == 1062) {
                throw new DuplicateRecordException(
                        "An interviewer with email '" + interviewer.getEmail() + "' already exists.");
            }
            throw new DatabaseException("Failed to add interviewer: " + e.getMessage(), e);
        }
    }

    public List<Interviewer> findInterviewersByPanel(int panelId) throws DatabaseException {
        String sql = "SELECT * FROM interviewers WHERE panel_id = ? ORDER BY name";
        List<Interviewer> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, panelId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapInterviewerRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to retrieve interviewers: " + e.getMessage(), e);
        }
    }

    public List<Interviewer> findAllInterviewers() throws DatabaseException {
        String sql = "SELECT * FROM interviewers ORDER BY panel_id, name";
        List<Interviewer> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapInterviewerRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to retrieve interviewers: " + e.getMessage(), e);
        }
    }

    private InterviewPanel mapPanelRow(ResultSet rs) throws SQLException {
        int roleIdVal = rs.getInt("role_id");
        Integer roleId = rs.wasNull() ? null : roleIdVal;
        return new InterviewPanel(
                rs.getInt("panel_id"),
                rs.getInt("company_id"),
                rs.getString("company_name"),
                roleId,
                rs.getString("role_title"),
                rs.getString("panel_name"),
                rs.getString("room_or_link"),
                rs.getBoolean("is_available")
        );
    }

    private Interviewer mapInterviewerRow(ResultSet rs) throws SQLException {
        return new Interviewer(
                rs.getInt("interviewer_id"),
                rs.getInt("panel_id"),
                rs.getString("name"),
                rs.getString("email"),
                rs.getString("phone"),
                rs.getString("designation"),
                rs.getString("expertise")
        );
    }
}
