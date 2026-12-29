package com.um.floodwatch.models;

import com.google.firebase.Timestamp;

public class IncidentLog {
    private String logId;
    private String reportId;
    private String adminId;
    private String previousStatus;
    private String newStatus;
    private String actionNote;
    private Timestamp timestamp;

    public IncidentLog() {
    }

    public IncidentLog(String logId, String reportId, String adminId,
            String previousStatus, String newStatus,
            String actionNote, Timestamp timestamp) {
        this.logId = logId;
        this.reportId = reportId;
        this.adminId = adminId;
        this.previousStatus = previousStatus;
        this.newStatus = newStatus;
        this.actionNote = actionNote;
        this.timestamp = timestamp;
    }

    public String getLogId() {
        return logId;
    }

    public void setLogId(String logId) {
        this.logId = logId;
    }

    public String getReportId() {
        return reportId;
    }

    public void setReportId(String reportId) {
        this.reportId = reportId;
    }

    public String getAdminId() {
        return adminId;
    }

    public void setAdminId(String adminId) {
        this.adminId = adminId;
    }

    public String getPreviousStatus() {
        return previousStatus;
    }

    public void setPreviousStatus(String previousStatus) {
        this.previousStatus = previousStatus;
    }

    public String getNewStatus() {
        return newStatus;
    }

    public void setNewStatus(String newStatus) {
        this.newStatus = newStatus;
    }

    public String getActionNote() {
        return actionNote;
    }

    public void setActionNote(String actionNote) {
        this.actionNote = actionNote;
    }

    public Timestamp getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(Timestamp timestamp) {
        this.timestamp = timestamp;
    }
}
