package com.environmental.monitoring.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "data_aggregations",
    indexes = {
        @Index(name = "idx_aggregations_sensor_period", columnList = "sensor_id, period_type, period_start DESC"),
        @Index(name = "idx_aggregations_metric", columnList = "metric")
    },
    uniqueConstraints = {
        @UniqueConstraint(name = "uq_aggregation", columnNames = {"sensor_id", "metric", "period_type", "period_start"})
    }
)
public class DataAggregation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sensor_id", nullable = false)
    @NotNull(message = "Sensor is required")
    private Sensor sensor;

    @Column(length = 50, nullable = false)
    @NotBlank(message = "Metric is required")
    @Size(max = 50, message = "Metric must not exceed 50 characters")
    private String metric;

    @Enumerated(EnumType.STRING)
    @Column(name = "period_type", length = 20, nullable = false)
    @NotNull(message = "Period type is required")
    private PeriodType periodType;

    @Column(name = "period_start", nullable = false)
    @NotNull(message = "Period start is required")
    private LocalDateTime periodStart;

    @Column(name = "period_end", nullable = false)
    @NotNull(message = "Period end is required")
    private LocalDateTime periodEnd;

    @Column(name = "min_value", precision = 15, scale = 4)
    private BigDecimal minValue;

    @Column(name = "max_value", precision = 15, scale = 4)
    private BigDecimal maxValue;

    @Column(name = "avg_value", precision = 15, scale = 4)
    private BigDecimal avgValue;

    @Column(name = "std_deviation", precision = 15, scale = 4)
    private BigDecimal stdDeviation;

    @Column(name = "sum_value", precision = 20, scale = 4)
    private BigDecimal sumValue;

    @Column(name = "sample_count", nullable = false)
    @NotNull(message = "Sample count is required")
    @Min(value = 0, message = "Sample count must be non-negative")
    private Integer sampleCount;

    @Column(name = "first_value", precision = 15, scale = 4)
    private BigDecimal firstValue;

    @Column(name = "last_value", precision = 15, scale = 4)
    private BigDecimal lastValue;

    @Column(name = "percentile_25", precision = 15, scale = 4)
    private BigDecimal percentile25;

    @Column(name = "percentile_50", precision = 15, scale = 4)
    private BigDecimal percentile50;

    @Column(name = "percentile_75", precision = 15, scale = 4)
    private BigDecimal percentile75;

    @Column(name = "trend_slope", precision = 15, scale = 8)
    private BigDecimal trendSlope;

    @Column(length = 20)
    private String unit;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }

    // Constructors
    public DataAggregation() {
    }

    public DataAggregation(Sensor sensor, String metric, PeriodType periodType,
                          LocalDateTime periodStart, LocalDateTime periodEnd) {
        this.sensor = sensor;
        this.metric = metric;
        this.periodType = periodType;
        this.periodStart = periodStart;
        this.periodEnd = periodEnd;
        this.sampleCount = 0;
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Sensor getSensor() {
        return sensor;
    }

    public void setSensor(Sensor sensor) {
        this.sensor = sensor;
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

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    // Helper method to calculate change percentage
    public BigDecimal getChangePercentage() {
        if (firstValue == null || lastValue == null || firstValue.compareTo(BigDecimal.ZERO) == 0) {
            return null;
        }
        return lastValue.subtract(firstValue)
                .divide(firstValue, 4, java.math.RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100));
    }

    // Helper method to determine trend direction
    public String getTrendDirection() {
        if (trendSlope == null) {
            return "STABLE";
        }
        if (trendSlope.compareTo(BigDecimal.valueOf(0.01)) > 0) {
            return "INCREASING";
        } else if (trendSlope.compareTo(BigDecimal.valueOf(-0.01)) < 0) {
            return "DECREASING";
        }
        return "STABLE";
    }
}
