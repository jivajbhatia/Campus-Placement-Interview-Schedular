package model;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Represents a job role offered by a registered recruiting company.
 */
public class JobRole implements Identifiable {
    private int roleId;
    private int companyId;
    private String companyName;
    private String title;
    private String description;
    private String requiredSkills;
    private double minCgpa;
    private double packageLpa;
    private int maxOpenings;
    private boolean active;

    public JobRole() {
    }

    public JobRole(int roleId, int companyId, String companyName, String title, String description,
                   String requiredSkills, double minCgpa, double packageLpa, int maxOpenings, boolean active) {
        this.roleId = roleId;
        this.companyId = companyId;
        this.companyName = companyName;
        this.title = title;
        this.description = description;
        this.requiredSkills = requiredSkills;
        this.minCgpa = minCgpa;
        this.packageLpa = packageLpa;
        this.maxOpenings = maxOpenings;
        this.active = active;
    }

    public JobRole(int companyId, String title, String description, String requiredSkills,
                   double minCgpa, double packageLpa, int maxOpenings) {
        this(0, companyId, null, title, description, requiredSkills, minCgpa, packageLpa, maxOpenings, true);
    }

    @Override
    public int getId() {
        return roleId;
    }

    public int getRoleId() {
        return roleId;
    }

    public void setRoleId(int roleId) {
        this.roleId = roleId;
    }

    public int getCompanyId() {
        return companyId;
    }

    public void setCompanyId(int companyId) {
        this.companyId = companyId;
    }

    public String getCompanyName() {
        return companyName;
    }

    public void setCompanyName(String companyName) {
        this.companyName = companyName;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getRequiredSkills() {
        return requiredSkills;
    }

    public void setRequiredSkills(String requiredSkills) {
        this.requiredSkills = requiredSkills;
    }

    public double getMinCgpa() {
        return minCgpa;
    }

    public void setMinCgpa(double minCgpa) {
        this.minCgpa = minCgpa;
    }

    public double getPackageLpa() {
        return packageLpa;
    }

    public void setPackageLpa(double packageLpa) {
        this.packageLpa = packageLpa;
    }

    public int getMaxOpenings() {
        return maxOpenings;
    }

    public void setMaxOpenings(int maxOpenings) {
        this.maxOpenings = maxOpenings;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    /**
     * Extracts required skills as lowercase trimmed tokens.
     */
    public Set<String> getRequiredSkillSet() {
        Set<String> skillSet = new LinkedHashSet<>();
        if (requiredSkills == null || requiredSkills.trim().isEmpty()) {
            return skillSet;
        }
        for (String token : requiredSkills.split(",")) {
            String cleaned = token.trim().toLowerCase();
            if (!cleaned.isEmpty()) {
                skillSet.add(cleaned);
            }
        }
        return skillSet;
    }

    @Override
    public String toString() {
        String comp = companyName != null ? companyName : ("Company#" + companyId);
        return String.format("ID: %-3d | Company: %-18s | Role: %-25s | Min CGPA: %.2f | CTC: %.2f LPA | Openings: %-2d | Active: %-3s | Skills: %s",
                roleId, comp, title, minCgpa, packageLpa, maxOpenings, active ? "Yes" : "No", requiredSkills);
    }
}
