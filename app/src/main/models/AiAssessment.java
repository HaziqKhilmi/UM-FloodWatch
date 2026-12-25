package com.um.floodwatch.models;

import com.google.firebase.Timestamp;

public class AiAssessment {
    private String assessmentId;
    private String reportId;
    private String predictedClass;
    private double confidence;
    private Timestamp inferredAt;
    private String modelIdentifier;

    public AiAssessment() {
    }

    public AiAssessment(String assessmentId, String reportId, String predictedClass,
            double confidence, Timestamp inferredAt, String modelIdentifier) {
        this.assessmentId = assessmentId;
        this.reportId = reportId;
        this.predictedClass = predictedClass;
        this.confidence = confidence;
        this.inferredAt = inferredAt;
        this.modelIdentifier = modelIdentifier;
    }

    public String getAssessmentId() {
        return assessmentId;
    }

    public void setAssessmentId(String assessmentId) {
        this.assessmentId = assessmentId;
    }

    public String getReportId() {
        return reportId;
    }

    public void setReportId(String reportId) {
        this.reportId = reportId;
    }

    public String getPredictedClass() {
        return predictedClass;
    }

    public void setPredictedClass(String predictedClass) {
        this.predictedClass = predictedClass;
    }

    public double getConfidence() {
        return confidence;
    }

    public void setConfidence(double confidence) {
        this.confidence = confidence;
    }

    public Timestamp getInferredAt() {
        return inferredAt;
    }

    public void setInferredAt(Timestamp inferredAt) {
        this.inferredAt = inferredAt;
    }

    public String getModelIdentifier() {
        return modelIdentifier;
    }

    public void setModelIdentifier(String modelIdentifier) {
        this.modelIdentifier = modelIdentifier;
    }
}
