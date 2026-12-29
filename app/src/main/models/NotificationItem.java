package com.um.floodwatch.models;

import com.google.firebase.Timestamp;

public class NotificationItem {

    private String notificationId;
    private String reportId;
    private String title;
    private String body;
    private String severity;
    private Timestamp timestamp;
    private String targetAudience;

    public NotificationItem() {
    }

    public NotificationItem(String notificationId, String reportId, String title, String body, String severity,
            Timestamp timestamp, String targetAudience) {
        this.notificationId = notificationId;
        this.reportId = reportId;
        this.title = title;
        this.body = body;
        this.severity = severity;
        this.timestamp = timestamp;
        this.targetAudience = targetAudience;
    }

    public String getNotificationId() {
        return notificationId;
    }

    public void setNotificationId(String notificationId) {
        this.notificationId = notificationId;
    }

    public String getReportId() {
        return reportId;
    }

    public void setReportId(String reportId) {
        this.reportId = reportId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getBody() {
        return body;
    }

    public void setBody(String body) {
        this.body = body;
    }

    public String getSeverity() {
        return severity;
    }

    public void setSeverity(String severity) {
        this.severity = severity;
    }

    public Timestamp getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(Timestamp timestamp) {
        this.timestamp = timestamp;
    }

    public String getTargetAudience() {
        return targetAudience;
    }

    public void setTargetAudience(String targetAudience) {
        this.targetAudience = targetAudience;
    }
}
