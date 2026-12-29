package com.um.floodwatch.utils;

public class FirestoreConstants {
    // Collection names
    public static final String COL_USERS = "users";
    public static final String COL_FLOOD_REPORTS = "floodReports";
    public static final String COL_NOTIFICATIONS = "notifications";
    public static final String COL_AI_ASSESSMENTS = "aiAssessments";
    public static final String COL_INCIDENT_LOGS = "incidentLogs";

    // User roles
    public static final String ROLE_RESIDENT = "resident";
    public static final String ROLE_ADMIN = "admin";

    // Report statuses
    public static final String STATUS_PENDING = "Pending";
    public static final String STATUS_VERIFIED = "Verified";
    public static final String STATUS_RESOLVED = "Resolved";
    public static final String STATUS_REJECTED = "Rejected";
}
