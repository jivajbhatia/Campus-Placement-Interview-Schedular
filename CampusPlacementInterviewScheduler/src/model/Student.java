package model;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Represents a student participating in campus placements.
 * Inherits common identity fields from Person and implements Comparable
 * for natural ordering by roll number.
 */
public class Student extends Person implements Comparable<Student> {
    public static final double MIN_VALID_CGPA = 0.0;
    public static final double MAX_VALID_CGPA = 10.0;

    private String rollNumber;
    private String department;
    private double cgpa;
    private String skills;
    private boolean eligible;
    private boolean placed;

    public Student() {
        super();
    }

    public Student(int id, String rollNumber, String name, String email, String phone,
                   String department, double cgpa, String skills, boolean eligible, boolean placed) {
        super(id, name, email, phone);
        this.rollNumber = rollNumber;
        this.department = department;
        this.cgpa = cgpa;
        this.skills = skills;
        this.eligible = eligible;
        this.placed = placed;
    }

    public Student(String rollNumber, String name, String email, String phone,
                   String department, double cgpa, String skills, boolean eligible) {
        this(0, rollNumber, name, email, phone, department, cgpa, skills, eligible, false);
    }

    public String getRollNumber() {
        return rollNumber;
    }

    public void setRollNumber(String rollNumber) {
        this.rollNumber = rollNumber;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    public double getCgpa() {
        return cgpa;
    }

    public void setCgpa(double cgpa) {
        this.cgpa = cgpa;
    }

    public String getSkills() {
        return skills;
    }

    public void setSkills(String skills) {
        this.skills = skills;
    }

    public boolean isEligible() {
        return eligible;
    }

    public void setEligible(boolean eligible) {
        this.eligible = eligible;
    }

    public boolean isPlaced() {
        return placed;
    }

    public void setPlaced(boolean placed) {
        this.placed = placed;
    }

    /**
     * Parses comma-separated skills into an ordered Set of lowercase trimmed skill tokens.
     * Demonstrates LinkedHashSet and String manipulation.
     */
    public Set<String> getNormalizedSkillSet() {
        Set<String> skillSet = new LinkedHashSet<>();
        if (skills == null || skills.trim().isEmpty()) {
            return skillSet;
        }
        for (String token : skills.split(",")) {
            String cleaned = token.trim().toLowerCase();
            if (!cleaned.isEmpty()) {
                skillSet.add(cleaned);
            }
        }
        return skillSet;
    }

    @Override
    public String getRoleSummary() {
        return String.format("Student [%s | %s | CGPA: %.2f | %s]",
                rollNumber, department, cgpa, placed ? "PLACED" : (eligible ? "ELIGIBLE" : "INELIGIBLE"));
    }

    @Override
    public int compareTo(Student other) {
        if (this.rollNumber == null && other.rollNumber == null) {
            return 0;
        }
        if (this.rollNumber == null) {
            return -1;
        }
        if (other.rollNumber == null) {
            return 1;
        }
        return this.rollNumber.compareToIgnoreCase(other.rollNumber);
    }

    @Override
    public String toString() {
        return String.format("ID: %-3d | Roll: %-10s | Name: %-18s | Dept: %-5s | CGPA: %.2f | Eligible: %-3s | Placed: %-3s | Skills: %s",
                getId(), rollNumber, getName(), department, cgpa,
                eligible ? "Yes" : "No", placed ? "Yes" : "No", skills);
    }
}
