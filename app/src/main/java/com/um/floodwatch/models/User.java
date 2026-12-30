package com.um.floodwatch.models;

import com.google.firebase.Timestamp;

public class User {
    private String userId;
    private String fullname;
    private String email;
    private String role;
    private Timestamp createdAt;

    public User() {
    }

    public User(String userId, String fullname, String email, String role, Timestamp createdAt) {
        this.userId = userId;
        this.fullname = fullname;
        this.email = email;
        this.role = role;
        this.createdAt = createdAt;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getFullname() {
        return fullname;
    }

    public void setFullname(String fullname) {
        this.fullname = fullname;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public Timestamp getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Timestamp createdAt) {
        this.createdAt = createdAt;
    }
}
