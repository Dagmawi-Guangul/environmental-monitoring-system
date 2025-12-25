package com.environmental.monitoring.dto;

import java.util.List;
import java.util.Map;

public class CorrelationResult {
    private List<String> metrics;
    private double[][] matrix;
    private Map<String, Map<String, Double>> correlations;
    private int sampleSize;
    private String periodStart;
    private String periodEnd;

    // Getters and Setters
    public List<String> getMetrics() { return metrics; }
    public void setMetrics(List<String> metrics) { this.metrics = metrics; }

    public double[][] getMatrix() { return matrix; }
    public void setMatrix(double[][] matrix) { this.matrix = matrix; }

    public Map<String, Map<String, Double>> getCorrelations() { return correlations; }
    public void setCorrelations(Map<String, Map<String, Double>> correlations) { this.correlations = correlations; }

    public int getSampleSize() { return sampleSize; }
    public void setSampleSize(int sampleSize) { this.sampleSize = sampleSize; }

    public String getPeriodStart() { return periodStart; }
    public void setPeriodStart(String periodStart) { this.periodStart = periodStart; }

    public String getPeriodEnd() { return periodEnd; }
    public void setPeriodEnd(String periodEnd) { this.periodEnd = periodEnd; }
}
