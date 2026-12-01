package model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Represents a scheduled placement interview linking an Application and an InterviewSlot.
 * Implements Schedulable so interview schedules can be checked for time overlaps.
 */
public class Interview implements Identifiable, Schedulable {
    private int interviewId;
    private int applicationId;
    private int slotId;
    private InterviewStatus status;
    private InterviewOutcome outcome;
    private String remarks;
    private LocalDateTime scheduledAt;
    private LocalDateTime updatedAt;

    // Joined display fields for schedules, sorting, and reports
    private int studentId;
    private String studentName;
    private String studentRollNumber;
    private int companyId;
    private String companyName;
    private int roleId;
    private String roleTitle;
    private int panelId;
    private String panelName;
    private String roomOrLink;
    private LocalDate slotDate;
    private LocalTime startTime;
    private LocalTime endTime;

    public Interview() {
    }

    public Interview(int interviewId, int applicationId, int slotId,
                     InterviewStatus status, InterviewOutcome outcome, String remarks) {
        this.interviewId = interviewId;
        this.applicationId = applicationId;
        this.slotId = slotId;
        this.status = status;
        this.outcome = outcome;
        this.remarks = remarks;
    }

    public Interview(int applicationId, int slotId, String remarks) {
        this(0, applicationId, slotId, InterviewStatus.SCHEDULED, InterviewOutcome.PENDING, remarks);
    }

    @Override
    public int getId() {
        return interviewId;
    }

    public int getInterviewId() {
        return interviewId;
    }

    public void setInterviewId(int interviewId) {
        this.interviewId = interviewId;
    }

    public int getApplicationId() {
        return applicationId;
    }

    public void setApplicationId(int applicationId) {
        this.applicationId = applicationId;
    }

    public int getSlotId() {
        return slotId;
    }

    public void setSlotId(int slotId) {
        this.slotId = slotId;
    }

    public InterviewStatus getStatus() {
        return status;
    }

    public void setStatus(InterviewStatus status) {
        this.status = status;
    }

    public InterviewOutcome getOutcome() {
        return outcome;
    }

    public void setOutcome(InterviewOutcome outcome) {
        this.outcome = outcome;
    }

    public String getRemarks() {
        return remarks;
    }

    public void setRemarks(String remarks) {
        this.remarks = remarks;
    }

    public LocalDateTime getScheduledAt() {
        return scheduledAt;
    }

    public void setScheduledAt(LocalDateTime scheduledAt) {
        this.scheduledAt = scheduledAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public int getStudentId() {
        return studentId;
    }

    public void setStudentId(int studentId) {
        this.studentId = studentId;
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

    public int getRoleId() {
        return roleId;
    }

    public void setRoleId(int roleId) {
        this.roleId = roleId;
    }

    public String getRoleTitle() {
        return roleTitle;
    }

    public void setRoleTitle(String roleTitle) {
        this.roleTitle = roleTitle;
    }

    public int getPanelId() {
        return panelId;
    }

    public void setPanelId(int panelId) {
        this.panelId = panelId;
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

    public LocalDate getSlotDate() {
        return slotDate;
    }

    public void setSlotDate(LocalDate slotDate) {
        this.slotDate = slotDate;
    }

    @Override
    public LocalDate getScheduleDate() {
        return slotDate;
    }

    @Override
    public LocalTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalTime startTime) {
        this.startTime = startTime;
    }

    @Override
    public LocalTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalTime endTime) {
        this.endTime = endTime;
    }

    @Override
    public String toString() {
        return String.format("Int ID: %-3d | Student: %-16s (%-8s) | Company: %-18s | Role: %-22s | Date: %s %s-%s | Panel: %-20s | Status: %-11s | Outcome: %-8s",
                interviewId,
                studentName != null ? studentName : ("#" + studentId),
                studentRollNumber != null ? studentRollNumber : "-",
                companyName != null ? companyName : ("#" + companyId),
                roleTitle != null ? roleTitle : ("#" + roleId),
                slotDate != null ? slotDate.toString() : "-",
                startTime != null ? startTime.toString() : "-",
                endTime != null ? endTime.toString() : "-",
                panelName != null ? panelName : ("#" + panelId),
                status,
                outcome);
    }
}
