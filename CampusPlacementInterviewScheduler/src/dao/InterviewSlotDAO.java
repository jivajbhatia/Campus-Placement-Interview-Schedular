package dao;

import database.DatabaseConnection;
import exception.DatabaseException;
import exception.ResourceNotFoundException;
import exception.ScheduleConflictException;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import model.InterviewSlot;

/**
 * Data Access Object for CRUD operations on the 'interview_slots' table.
 */
public class InterviewSlotDAO {

    private static final String BASE_SELECT =
            "SELECT sl.*, ip.panel_name, c.company_id, c.name AS company_name "
                    + "FROM interview_slots sl "
                    + "JOIN interview_panels ip ON sl.panel_id = ip.panel_id "
                    + "JOIN companies c ON ip.company_id = c.company_id ";

    public InterviewSlot create(InterviewSlot slot)
            throws DatabaseException, ScheduleConflictException {
        if (hasOverlappingPanelSlot(slot.getPanelId(), slot.getSlotDate(),
                slot.getStartTime(), slot.getEndTime())) {
            throw new ScheduleConflictException(
                    "Panel #" + slot.getPanelId() + " already has an overlapping slot on "
                            + slot.getSlotDate() + " between " + slot.getStartTime() + " and " + slot.getEndTime());
        }

        String sql = "INSERT INTO interview_slots (panel_id, slot_date, start_time, end_time, is_booked) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, slot.getPanelId());
            ps.setDate(2, Date.valueOf(slot.getSlotDate()));
            ps.setTime(3, Time.valueOf(slot.getStartTime()));
            ps.setTime(4, Time.valueOf(slot.getEndTime()));
            ps.setBoolean(5, slot.isBooked());

            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    slot.setSlotId(keys.getInt(1));
                }
            }
            return slot;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to create interview slot: " + e.getMessage(), e);
        }
    }

    public boolean hasOverlappingPanelSlot(int panelId, LocalDate date, LocalTime start, LocalTime end)
            throws DatabaseException {
        String sql = "SELECT COUNT(*) FROM interview_slots "
                + "WHERE panel_id = ? AND slot_date = ? AND start_time < ? AND end_time > ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, panelId);
            ps.setDate(2, Date.valueOf(date));
            ps.setTime(3, Time.valueOf(end));
            ps.setTime(4, Time.valueOf(start));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to check panel slot overlap: " + e.getMessage(), e);
        }
    }

    public InterviewSlot findById(int slotId) throws DatabaseException, ResourceNotFoundException {
        String sql = BASE_SELECT + "WHERE sl.slot_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, slotId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
            throw new ResourceNotFoundException("Interview slot not found with ID: " + slotId);
        } catch (SQLException e) {
            throw new DatabaseException("Failed to fetch interview slot: " + e.getMessage(), e);
        }
    }

    public List<InterviewSlot> findAll(boolean availableOnly) throws DatabaseException {
        String sql = BASE_SELECT
                + (availableOnly ? "WHERE sl.is_booked = FALSE AND ip.is_available = TRUE " : "")
                + "ORDER BY sl.slot_date, sl.start_time";
        List<InterviewSlot> slots = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                slots.add(mapRow(rs));
            }
            return slots;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to retrieve interview slots: " + e.getMessage(), e);
        }
    }

    public List<InterviewSlot> findAvailableByCompany(int companyId) throws DatabaseException {
        String sql = BASE_SELECT
                + "WHERE c.company_id = ? AND sl.is_booked = FALSE AND ip.is_available = TRUE "
                + "ORDER BY sl.slot_date, sl.start_time";
        List<InterviewSlot> slots = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, companyId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    slots.add(mapRow(rs));
                }
            }
            return slots;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to retrieve company slots: " + e.getMessage(), e);
        }
    }

    public void delete(int slotId) throws DatabaseException, ResourceNotFoundException {
        String sql = "DELETE FROM interview_slots WHERE slot_id = ? AND is_booked = FALSE";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, slotId);
            int rows = ps.executeUpdate();
            if (rows == 0) {
                throw new ResourceNotFoundException(
                        "Cannot delete slot #" + slotId + " (either not found or currently booked).");
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to delete interview slot: " + e.getMessage(), e);
        }
    }

    private InterviewSlot mapRow(ResultSet rs) throws SQLException {
        InterviewSlot slot = new InterviewSlot(
                rs.getInt("slot_id"),
                rs.getInt("panel_id"),
                rs.getDate("slot_date").toLocalDate(),
                rs.getTime("start_time").toLocalTime(),
                rs.getTime("end_time").toLocalTime(),
                rs.getBoolean("is_booked")
        );
        slot.setPanelName(rs.getString("panel_name"));
        slot.setCompanyId(rs.getInt("company_id"));
        slot.setCompanyName(rs.getString("company_name"));
        return slot;
    }
}
