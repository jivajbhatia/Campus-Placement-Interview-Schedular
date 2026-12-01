package model;

import java.time.LocalDateTime;

/**
 * Represents a recruiting company registered for campus placements.
 */
public class Company implements Identifiable {
    private int companyId;
    private String name;
    private String industry;
    private String location;
    private String contactPerson;
    private String contactEmail;
    private String contactPhone;
    private LocalDateTime createdAt;

    public Company() {
    }

    public Company(int companyId, String name, String industry, String location,
                   String contactPerson, String contactEmail, String contactPhone, LocalDateTime createdAt) {
        this.companyId = companyId;
        this.name = name;
        this.industry = industry;
        this.location = location;
        this.contactPerson = contactPerson;
        this.contactEmail = contactEmail;
        this.contactPhone = contactPhone;
        this.createdAt = createdAt;
    }

    public Company(String name, String industry, String location,
                   String contactPerson, String contactEmail, String contactPhone) {
        this(0, name, industry, location, contactPerson, contactEmail, contactPhone, null);
    }

    @Override
    public int getId() {
        return companyId;
    }

    public int getCompanyId() {
        return companyId;
    }

    public void setCompanyId(int companyId) {
        this.companyId = companyId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getIndustry() {
        return industry;
    }

    public void setIndustry(String industry) {
        this.industry = industry;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public String getContactPerson() {
        return contactPerson;
    }

    public void setContactPerson(String contactPerson) {
        this.contactPerson = contactPerson;
    }

    public String getContactEmail() {
        return contactEmail;
    }

    public void setContactEmail(String contactEmail) {
        this.contactEmail = contactEmail;
    }

    public String getContactPhone() {
        return contactPhone;
    }

    public void setContactPhone(String contactPhone) {
        this.contactPhone = contactPhone;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    @Override
    public String toString() {
        return String.format("ID: %-3d | Name: %-20s | Industry: %-20s | Location: %-12s | Contact: %s (%s)",
                companyId, name, industry, location, contactPerson, contactPhone);
    }
}
