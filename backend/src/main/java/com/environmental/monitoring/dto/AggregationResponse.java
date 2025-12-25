package com.environmental.monitoring.dto;

import com.environmental.monitoring.model.DataAggregation;
import com.environmental.monitoring.model.PeriodType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Response DTO for data aggregations
 */
public class AggregationResponse {

    private Long id;
    private Long sensorId;
    private String sensorName;
    private String metric;
    private PeriodType periodType;
    private String periodTypeDisplay;
    private LocalDateTime periodStart;
    private LocalDateTime periodEnd;
    private BigDecimal minValue;
    private BigDecimal maxValue;
    private BigDecimal avgValue;
    private BigDecimal stdDeviation;
    private BigDecimal sumValue;
    private Integer sampleCount;
    private BigDecimal firstValue;
    private BigDecimal lastValue;
    private BigDecimal percentile25;
    private BigDecimal percentile50;
    private BigDecimal percentile75;
    private BigDecimal trendSlope;
    private String trendDirection;
    private BigDecimal changePercentage;
    private String unit;
    private LocalDateTime createdAt;

    // Constructors
    public AggregationResponse() {
    }

    // Static factory method
    public static AggregationResponse fromEntity(DataAggregation entity) {
        AggregationResponse response = new AggregationResponse();
        response.setId(entity.getId());
        response.setSensorId(entity.getSensor().getId());
        response.setSensorName(entity.getSensor().getName());
        response.setMetric(entity.getMetric());
        response.setPeriodType(entity.getPeriodType());
        response.setPeriodTypeDisplay(entity.getPeriodType().getDisplayName());
        response.setPeriodStart(entity.getPeriodStart());
        response.setPeriodEnd(entity.getPeriodEnd());
        response.setMinValue(entity.getMinValue());
        response.setMaxValue(entity.getMaxValue());
        response.setAvgValue(entity.getAvgValue());
        response.setStdDeviation(entity.getStdDeviation());
        response.setSumValue(entity.getSumValue());
        response.setSampleCount(entity.getSampleCount());
        response.setFirstValue(entity.getFirstValue());
        response.setLastValue(entity.getLastValue());
        response.setPercentile25(entity.getPercentile25());
        response.setPercentile50(entity.getPercentile50());
        response.setPercentile75(entity.getPercentile75());
        response.setTrendSlope(entity.getTrendSlope());
        response.setTrendDirection(entity.getTrendDirection());
        response.setChangePercentage(entity.getChangePercentage());
        response.setUnit(entity.getUnit());
        response.setCreatedAt(entity.getCreatedAt());
        return response;
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getSensorId() {
        return sensorId;
    }

    public void setSensorId(Long sensorId) {
        this.sensorId = sensorId;
    }

    public String getSensorName() {
        return sensorName;
    }

    public void setSensorName(String sensorName) {
        this.sensorName = sensorName;
    }

    public String getMetric() {
        return metric;
    }

    public void setMetric(String metric) {
        this.metric = metric;
    }

    public PeriodType getPeriodType() {
        return periodType;
    }

    public void setPeriodType(PeriodType periodType) {
        this.periodType = periodType;
    }

    public String getPeriodTypeDisplay() {
        return periodTypeDisplay;
    }

    public void setPeriodTypeDisplay(String periodTypeDisplay) {
        this.periodTypeDisplay = periodTypeDisplay;
    }

    public LocalDateTime getPeriodStart() {
        return periodStart;
    }

    public void setPeriodStart(LocalDateTime periodStart) {
        this.periodStart = periodStart;
    }

    public LocalDateTime getPeriodEnd() {
        return periodEnd;
    }

    public void setPeriodEnd(LocalDateTime periodEnd) {
        this.periodEnd = periodEnd;
    }

    public BigDecimal getMinValue() {
        return minValue;
    }

    public void setMinValue(BigDecimal minValue) {
        this.minValue = minValue;
    }

    public BigDecimal getMaxValue() {
        return maxValue;
    }

    public void setMaxValue(BigDecimal maxValue) {
        this.maxValue = maxValue;
    }

    public BigDecimal getAvgValue() {
        return avgValue;
    }

    public void setAvgValue(BigDecimal avgValue) {
        this.avgValue = avgValue;
    }

    public BigDecimal getStdDeviation() {
        return stdDeviation;
    }

    public void setStdDeviation(BigDecimal stdDeviation) {
        this.stdDeviation = stdDeviation;
    }

    public BigDecimal getSumValue() {
        return sumValue;
    }

    public void setSumValue(BigDecimal sumValue) {
        this.sumValue = sumValue;
    }

    public Integer getSampleCount() {
        return sampleCount;
    }

    public void setSampleCount(Integer sampleCount) {
        this.sampleCount = sampleCount;
    }

    public BigDecimal getFirstValue() {
        return firstValue;
    }

    public void setFirstValue(BigDecimal firstValue) {
        this.firstValue = firstValue;
    }

    public BigDecimal getLastValue() {
        return lastValue;
    }

    public void setLastValue(BigDecimal lastValue) {
        this.lastValue = lastValue;
    }

    public BigDecimal getPercentile25() {
        return percentile25;
    }

    public void setPercentile25(BigDecimal percentile25) {
        this.percentile25 = percentile25;
    }

    public BigDecimal getPercentile50() {
        return percentile50;
    }

    public void setPercentile50(BigDecimal percentile50) {
        this.percentile50 = percentile50;
    }

    public BigDecimal getPercentile75() {
        return percentile75;
    }

    public void setPercentile75(BigDecimal percentile75) {
        this.percentile75 = percentile75;
    }

    public BigDecimal getTrendSlope() {
        return trendSlope;
    }

    public void setTrendSlope(BigDecimal trendSlope) {
        this.trendSlope = trendSlope;
    }

    public String getTrendDirection() {
        return trendDirection;
    }

    public void setTrendDirection(String trendDirection) {
        this.trendDirection = trendDirection;
    }

    public BigDecimal getChangePercentage() {
        return changePercentage;
    }

    public void setChangePercentage(BigDecimal changePercentage) {
        this.changePercentage = changePercentage;
    }

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
