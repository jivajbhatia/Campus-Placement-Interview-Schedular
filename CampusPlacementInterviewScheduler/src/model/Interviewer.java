package model;

/**
 * Represents an interviewer belonging to an interview panel.
 * Demonstrates inheritance by extending Person and polymorphism via getRoleSummary().
 */
public class Interviewer extends Person {
    private int panelId;
    private String designation;
    private String expertise;

    public Interviewer() {
        super();
    }

    public Interviewer(int id, int panelId, String name, String email, String phone,
                       String designation, String expertise) {
        super(id, name, email, phone);
        this.panelId = panelId;
        this.designation = designation;
        this.expertise = expertise;
    }

    public Interviewer(int panelId, String name, String email, String phone,
                       String designation, String expertise) {
        this(0, panelId, name, email, phone, designation, expertise);
    }

    public int getPanelId() {
        return panelId;
    }

    public void setPanelId(int panelId) {
        this.panelId = panelId;
    }

    public String getDesignation() {
        return designation;
    }

    public void setDesignation(String designation) {
        this.designation = designation;
    }

    public String getExpertise() {
        return expertise;
    }

    public void setExpertise(String expertise) {
        this.expertise = expertise;
    }

    @Override
    public String getRoleSummary() {
        return String.format("Interviewer [%s | %s | Expertise: %s]", getName(), designation, expertise);
    }

    @Override
    public String toString() {
        return String.format("ID: %-3d | Panel ID: %-3d | Name: %-18s | Role: %-18s | Expertise: %s | Email: %s",
                getId(), panelId, getName(), designation, expertise, getEmail());
    }
}
