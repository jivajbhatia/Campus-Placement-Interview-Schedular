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
import model.Company;

/**
 * Data Access Object for CRUD operations on the 'companies' table.
 */
public class CompanyDAO {

    public Company create(Company company) throws DatabaseException, DuplicateRecordException {
        String sql = "INSERT INTO companies (name, industry, location, contact_person, contact_email, contact_phone) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, company.getName());
            ps.setString(2, company.getIndustry());
            ps.setString(3, company.getLocation());
            ps.setString(4, company.getContactPerson());
            ps.setString(5, company.getContactEmail());
            ps.setString(6, company.getContactPhone());

            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    company.setCompanyId(keys.getInt(1));
                }
            }
            return company;
        } catch (SQLException e) {
            if (e.getErrorCode() == 1062) {
                throw new DuplicateRecordException("Company '" + company.getName() + "' is already registered.");
            }
            throw new DatabaseException("Failed to register company: " + e.getMessage(), e);
        }
    }

    public Company findById(int companyId) throws DatabaseException, ResourceNotFoundException {
        String sql = "SELECT * FROM companies WHERE company_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, companyId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
            throw new ResourceNotFoundException("Company not found with ID: " + companyId);
        } catch (SQLException e) {
            throw new DatabaseException("Failed to fetch company: " + e.getMessage(), e);
        }
    }

    public List<Company> findAll() throws DatabaseException {
        String sql = "SELECT * FROM companies ORDER BY name";
        List<Company> companies = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                companies.add(mapRow(rs));
            }
            return companies;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to retrieve companies: " + e.getMessage(), e);
        }
    }

    public void update(Company company)
            throws DatabaseException, ResourceNotFoundException, DuplicateRecordException {
        String sql = "UPDATE companies SET name = ?, industry = ?, location = ?, "
                + "contact_person = ?, contact_email = ?, contact_phone = ? WHERE company_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, company.getName());
            ps.setString(2, company.getIndustry());
            ps.setString(3, company.getLocation());
            ps.setString(4, company.getContactPerson());
            ps.setString(5, company.getContactEmail());
            ps.setString(6, company.getContactPhone());
            ps.setInt(7, company.getCompanyId());

            int rows = ps.executeUpdate();
            if (rows == 0) {
                throw new ResourceNotFoundException("Company not found with ID: " + company.getCompanyId());
            }
        } catch (SQLException e) {
            if (e.getErrorCode() == 1062) {
                throw new DuplicateRecordException("Another company with name '" + company.getName() + "' already exists.");
            }
            throw new DatabaseException("Failed to update company: " + e.getMessage(), e);
        }
    }

    public void delete(int companyId) throws DatabaseException, ResourceNotFoundException {
        String sql = "DELETE FROM companies WHERE company_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, companyId);
            int rows = ps.executeUpdate();
            if (rows == 0) {
                throw new ResourceNotFoundException("Company not found with ID: " + companyId);
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to delete company (check active interview links): " + e.getMessage(), e);
        }
    }

    private Company mapRow(ResultSet rs) throws SQLException {
        Timestamp ts = rs.getTimestamp("created_at");
        return new Company(
                rs.getInt("company_id"),
                rs.getString("name"),
                rs.getString("industry"),
                rs.getString("location"),
                rs.getString("contact_person"),
                rs.getString("contact_email"),
                rs.getString("contact_phone"),
                ts != null ? ts.toLocalDateTime() : null
        );
    }
}
