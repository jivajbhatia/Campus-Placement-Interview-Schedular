package model;

/**
 * Represents an interview panel associated with a company and optionally a specific job role.
 */
public class InterviewPanel implements Identifiable {
    private int panelId;
    private int companyId;
    private String companyName;
    private Integer roleId;
    private String roleTitle;
    private String panelName;
    private String roomOrLink;
    private boolean available;

    public InterviewPanel() {
    }

    public InterviewPanel(int panelId, int companyId, String companyName, Integer roleId,
                          String roleTitle, String panelName, String roomOrLink, boolean available) {
        this.panelId = panelId;
        this.companyId = companyId;
        this.companyName = companyName;
        this.roleId = roleId;
        this.roleTitle = roleTitle;
        this.panelName = panelName;
        this.roomOrLink = roomOrLink;
        this.available = available;
    }

    public InterviewPanel(int companyId, Integer roleId, String panelName, String roomOrLink, boolean available) {
        this(0, companyId, null, roleId, null, panelName, roomOrLink, available);
    }

    @Override
    public int getId() {
        return panelId;
    }

    public int getPanelId() {
        return panelId;
    }

    public void setPanelId(int panelId) {
        this.panelId = panelId;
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

    public Integer getRoleId() {
        return roleId;
    }

    public void setRoleId(Integer roleId) {
        this.roleId = roleId;
    }

    public String getRoleTitle() {
        return roleTitle;
    }

    public void setRoleTitle(String roleTitle) {
        this.roleTitle = roleTitle;
    }

    public String getPanelName() {
        return panelName;
    }

    public void setPanelName(String panelName) {
        this.panelName = panelName;
    }

    public String getRoomOrLink() {
        return roomOrLink;
    }

    public void setRoomOrLink(String roomOrLink) {
        this.roomOrLink = roomOrLink;
    }

    public boolean isAvailable() {
        return available;
    }

    public void setAvailable(boolean available) {
        this.available = available;
    }

    @Override
    public String toString() {
        String comp = companyName != null ? companyName : ("Company#" + companyId);
        String role = roleTitle != null ? roleTitle : (roleId != null ? "Role#" + roleId : "General");
        return String.format("ID: %-3d | Panel: %-22s | Company: %-18s | Role: %-22s | Venue: %-30s | Available: %s",
                panelId, panelName, comp, role, roomOrLink, available ? "Yes" : "No");
    }
}
