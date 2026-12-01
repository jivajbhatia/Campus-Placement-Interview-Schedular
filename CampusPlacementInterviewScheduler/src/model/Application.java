package model;

import java.time.LocalDateTime;

/**
 * Represents a student's application to a specific job role.
 */
public class Application implements Identifiable {
    private int applicationId;
    private int studentId;
    private int roleId;
    private ApplicationStatus status;
    private String preferredSlot;
    private LocalDateTime appliedAt;

    // Joined display attributes (populated by DAO queries for easy reporting)
    private String studentName;
    private String studentRollNumber;
    private double studentCgpa;
    private String roleTitle;
    private String companyName;
    private int companyId;

    public Application() {
    }

    public Application(int applicationId, int studentId, int roleId, ApplicationStatus status,
                       String preferredSlot, LocalDateTime appliedAt) {
        this.applicationId = applicationId;
        this.studentId = studentId;
        this.roleId = roleId;
        this.status = status;
        this.preferredSlot = preferredSlot;
        this.appliedAt = appliedAt;
    }

    public Application(int studentId, int roleId, String preferredSlot) {
        this(0, studentId, roleId, ApplicationStatus.PENDING, preferredSlot, null);
    }

    @Override
    public int getId() {
        return applicationId;
    }

    public int getApplicationId() {
        return applicationId;
    }

    public void setApplicationId(int applicationId) {
        this.applicationId = applicationId;
    }

    public int getStudentId() {
        return studentId;
    }

    public void setStudentId(int studentId) {
        this.studentId = studentId;
    }

    public int getRoleId() {
        return roleId;
    }

    public void setRoleId(int roleId) {
        this.roleId = roleId;
    }

    public ApplicationStatus getStatus() {
        return status;
    }

    public void setStatus(ApplicationStatus status) {
        this.status = status;
    }

    public String getPreferredSlot() {
        return preferredSlot;
    }

    public void setPreferredSlot(String preferredSlot) {
        this.preferredSlot = preferredSlot;
    }

    public LocalDateTime getAppliedAt() {
        return appliedAt;
    }

    public void setAppliedAt(LocalDateTime appliedAt) {
        this.appliedAt = appliedAt;
    }

    public String getStudentName() {
        return studentName;
    }

    public void setStudentName(String studentName) {
        this.studentName = studentName;
    }

    public String getStudentRollNumber() {
        return studentRollNumber;
    }

    public void setStudentRollNumber(String studentRollNumber) {
        this.studentRollNumber = studentRollNumber;
    }

    public double getStudentCgpa() {
        return studentCgpa;
    }

    public void setStudentCgpa(double studentCgpa) {
        this.studentCgpa = studentCgpa;
    }

    public String getRoleTitle() {
        return roleTitle;
    }

    public void setRoleTitle(String roleTitle) {
        this.roleTitle = roleTitle;
    }

    public String getCompanyName() {
        return companyName;
    }

    public void setCompanyName(String companyName) {
        this.companyName = companyName;
    }

    public int getCompanyId() {
        return companyId;
    }

    public void setCompanyId(int companyId) {
        this.companyId = companyId;
    }

    @Override
    public String toString() {
        String sInfo = studentName != null ? (studentName + " (" + studentRollNumber + ")") : ("Student#" + studentId);
        String rInfo = roleTitle != null ? (companyName + " - " + roleTitle) : ("Role#" + roleId);
        return String.format("App ID: %-3d | Student: %-28s | CGPA: %.2f | Opportunity: %-35s | Status: %-11s | Pref: %s",
                applicationId, sInfo, studentCgpa, rInfo, status, preferredSlot);
    }
}
