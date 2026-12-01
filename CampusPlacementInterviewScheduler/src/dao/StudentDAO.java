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
import model.Student;

/**
 * Data Access Object for CRUD operations on the 'students' table.
 */
public class StudentDAO {

    public Student create(Student student) throws DatabaseException, DuplicateRecordException {
        String sql = "INSERT INTO students (roll_number, name, email, phone, department, cgpa, skills, is_eligible, is_placed) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, student.getRollNumber());
            ps.setString(2, student.getName());
            ps.setString(3, student.getEmail());
            ps.setString(4, student.getPhone());
            ps.setString(5, student.getDepartment());
            ps.setDouble(6, student.getCgpa());
            ps.setString(7, student.getSkills());
            ps.setBoolean(8, student.isEligible());
            ps.setBoolean(9, student.isPlaced());

            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    student.setId(keys.getInt(1));
                }
            }
            return student;
        } catch (SQLException e) {
            if (e.getErrorCode() == 1062) {
                throw new DuplicateRecordException(
                        "A student with roll number '" + student.getRollNumber()
                                + "' or email '" + student.getEmail() + "' already exists.");
            }
            throw new DatabaseException("Failed to register student: " + e.getMessage(), e);
        }
    }

    public Student findById(int studentId) throws DatabaseException, ResourceNotFoundException {
        String sql = "SELECT * FROM students WHERE student_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, studentId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
            throw new ResourceNotFoundException("Student not found with ID: " + studentId);
        } catch (SQLException e) {
            throw new DatabaseException("Failed to fetch student: " + e.getMessage(), e);
        }
    }

    public Student findByRollNumber(String rollNumber) throws DatabaseException {
        String sql = "SELECT * FROM students WHERE roll_number = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, rollNumber);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
            return null;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to look up roll number: " + e.getMessage(), e);
        }
    }

    public List<Student> findAll() throws DatabaseException {
        String sql = "SELECT * FROM students ORDER BY roll_number";
        List<Student> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to retrieve students: " + e.getMessage(), e);
        }
    }

    public void update(Student student)
            throws DatabaseException, ResourceNotFoundException, DuplicateRecordException {
        String sql = "UPDATE students SET roll_number = ?, name = ?, email = ?, phone = ?, "
                + "department = ?, cgpa = ?, skills = ?, is_eligible = ?, is_placed = ? "
                + "WHERE student_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, student.getRollNumber());
            ps.setString(2, student.getName());
            ps.setString(3, student.getEmail());
            ps.setString(4, student.getPhone());
            ps.setString(5, student.getDepartment());
            ps.setDouble(6, student.getCgpa());
            ps.setString(7, student.getSkills());
            ps.setBoolean(8, student.isEligible());
            ps.setBoolean(9, student.isPlaced());
            ps.setInt(10, student.getId());

            int rows = ps.executeUpdate();
            if (rows == 0) {
                throw new ResourceNotFoundException("Student not found with ID: " + student.getId());
            }
        } catch (SQLException e) {
            if (e.getErrorCode() == 1062) {
                throw new DuplicateRecordException("Roll number or email already belongs to another student.");
            }
            throw new DatabaseException("Failed to update student: " + e.getMessage(), e);
        }
    }

    public void delete(int studentId) throws DatabaseException, ResourceNotFoundException {
        String sql = "DELETE FROM students WHERE student_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, studentId);
            int rows = ps.executeUpdate();
            if (rows == 0) {
                throw new ResourceNotFoundException("Student not found with ID: " + studentId);
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to delete student: " + e.getMessage(), e);
        }
    }

    private Student mapRow(ResultSet rs) throws SQLException {
        return new Student(
                rs.getInt("student_id"),
                rs.getString("roll_number"),
                rs.getString("name"),
                rs.getString("email"),
                rs.getString("phone"),
                rs.getString("department"),
                rs.getDouble("cgpa"),
                rs.getString("skills"),
                rs.getBoolean("is_eligible"),
                rs.getBoolean("is_placed")
        );
    }
}
