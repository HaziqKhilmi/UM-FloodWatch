package com.um.floodwatch.models;

import com.google.firebase.Timestamp;

public class FloodReport {
    private String reportId;
    private String reporterId;
    private String reporterName;
    private String description;
    private String photoUrl;
    private double latitude;
    private double longitude;
    private String locationName;
    private String userSeverity;
    private String aiSeverity;
    private double aiConfidence;
    private String adminSeverity;
    private String status;
    private Timestamp createdAt;
    private Timestamp updatedAt;

    public FloodReport() {
    }

    public FloodReport(String reportId, String reporterId, String reporterName,
            String description, String photoUrl, double latitude,
            double longitude, String locationName, String userSeverity,
            String status, Timestamp createdAt, Timestamp updatedAt) {
        this.reportId = reportId;
        this.reporterId = reporterId;
        this.reporterName = reporterName;
        this.description = description;
        this.photoUrl = photoUrl;
        this.latitude = latitude;
        this.longitude = longitude;
        this.locationName = locationName;
        this.userSeverity = userSeverity;
        this.status = status;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public String getReportId() {
        return reportId;
    }

    public void setReportId(String reportId) {
        this.reportId = reportId;
    }

    public String getReporterId() {
        return reporterId;
    }

    public void setReporterId(String reporterId) {
        this.reporterId = reporterId;
    }

    public String getReporterName() {
        return reporterName;
    }

    public void setReporterName(String reporterName) {
        this.reporterName = reporterName;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getPhotoUrl() {
        return photoUrl;
    }

    public void setPhotoUrl(String photoUrl) {
        this.photoUrl = photoUrl;
    }

    public double getLatitude() {
        return latitude;
    }

    public void setLatitude(double latitude) {
        this.latitude = latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    public void setLongitude(double longitude) {
        this.longitude = longitude;
    }

    public String getLocationName() {
        return locationName;
    }

    public void setLocationName(String locationName) {
        this.locationName = locationName;
    }

    public String getUserSeverity() {
        return userSeverity;
    }

    public void setUserSeverity(String userSeverity) {
        this.userSeverity = userSeverity;
    }

    public String getAiSeverity() {
        return aiSeverity;
    }

    public void setAiSeverity(String aiSeverity) {
        this.aiSeverity = aiSeverity;
    }

    public double getAiConfidence() {
        return aiConfidence;
    }

    public void setAiConfidence(double aiConfidence) {
        this.aiConfidence = aiConfidence;
    }

    public String getAdminSeverity() {
        return adminSeverity;
    }

    public void setAdminSeverity(String adminSeverity) {
        this.adminSeverity = adminSeverity;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Timestamp getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Timestamp createdAt) {
        this.createdAt = createdAt;
    }

    public Timestamp getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Timestamp updatedAt) {
        this.updatedAt = updatedAt;
    }
}
