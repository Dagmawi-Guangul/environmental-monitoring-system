package com.environmental.monitoring.dto;

import java.util.ArrayList;
import java.util.List;

public class BatchSensorDataResponse {

    private int totalReceived;
    private int successCount;
    private int failureCount;
    private List<SensorDataResponse> savedReadings;
    private List<BatchError> errors;

    // Constructors
    public BatchSensorDataResponse() {
        this.savedReadings = new ArrayList<>();
        this.errors = new ArrayList<>();
    }

    public BatchSensorDataResponse(int totalReceived) {
        this.totalReceived = totalReceived;
        this.savedReadings = new ArrayList<>();
        this.errors = new ArrayList<>();
    }

    // Helper methods
    public void addSavedReading(SensorDataResponse reading) {
        savedReadings.add(reading);
        successCount++;
    }

    public void addError(int index, String message) {
        errors.add(new BatchError(index, message));
        failureCount++;
    }

    // Getters and Setters
    public int getTotalReceived() {
        return totalReceived;
    }

    public void setTotalReceived(int totalReceived) {
        this.totalReceived = totalReceived;
    }

    public int getSuccessCount() {
        return successCount;
    }

    public void setSuccessCount(int successCount) {
        this.successCount = successCount;
    }

    public int getFailureCount() {
        return failureCount;
    }

    public void setFailureCount(int failureCount) {
        this.failureCount = failureCount;
    }

    public List<SensorDataResponse> getSavedReadings() {
        return savedReadings;
    }

    public void setSavedReadings(List<SensorDataResponse> savedReadings) {
        this.savedReadings = savedReadings;
    }

    public List<BatchError> getErrors() {
        return errors;
    }

    public void setErrors(List<BatchError> errors) {
        this.errors = errors;
    }

    // Inner class for batch errors
    public static class BatchError {
        private int index;
        private String message;

        public BatchError() {
        }

        public BatchError(int index, String message) {
            this.index = index;
            this.message = message;
        }

        public int getIndex() {
            return index;
        }

        public void setIndex(int index) {
            this.index = index;
        }

        public String getMessage() {
            return message;
        }

        public void setMessage(String message) {
            this.message = message;
        }
    }
}
