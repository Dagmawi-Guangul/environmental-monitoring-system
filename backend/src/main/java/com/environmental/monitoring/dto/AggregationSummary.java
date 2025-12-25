package com.environmental.monitoring.dto;

import com.environmental.monitoring.model.PeriodType;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Summary DTO for aggregation statistics across multiple periods
 */
public class AggregationSummary {

    private Long sensorId;
    private String sensorName;
    private String metric;
    private String unit;
    private Map<PeriodType, AggregationResponse> latestByPeriod;
    private List<TrendPoint> trendData;
    private MovingAverages movingAverages;

    // Constructors
    public AggregationSummary() {
    }

    // Getters and Setters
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

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public Map<PeriodType, AggregationResponse> getLatestByPeriod() {
        return latestByPeriod;
    }

    public void setLatestByPeriod(Map<PeriodType, AggregationResponse> latestByPeriod) {
        this.latestByPeriod = latestByPeriod;
    }

    public List<TrendPoint> getTrendData() {
        return trendData;
    }

    public void setTrendData(List<TrendPoint> trendData) {
        this.trendData = trendData;
    }

    public MovingAverages getMovingAverages() {
        return movingAverages;
    }

    public void setMovingAverages(MovingAverages movingAverages) {
        this.movingAverages = movingAverages;
    }

    /**
     * Represents a single point in trend data
     */
    public static class TrendPoint {
        private Long timestamp;
        private BigDecimal value;
        private BigDecimal movingAverage;

        public TrendPoint() {
        }

        public TrendPoint(Long timestamp, BigDecimal value, BigDecimal movingAverage) {
            this.timestamp = timestamp;
            this.value = value;
            this.movingAverage = movingAverage;
        }

        public Long getTimestamp() {
            return timestamp;
        }

        public void setTimestamp(Long timestamp) {
            this.timestamp = timestamp;
        }

        public BigDecimal getValue() {
            return value;
        }

        public void setValue(BigDecimal value) {
            this.value = value;
        }

        public BigDecimal getMovingAverage() {
            return movingAverage;
        }

        public void setMovingAverage(BigDecimal movingAverage) {
            this.movingAverage = movingAverage;
        }
    }

    /**
     * Contains various moving averages for a metric
     */
    public static class MovingAverages {
        private BigDecimal sma5;   // Simple Moving Average - 5 periods
        private BigDecimal sma10;  // Simple Moving Average - 10 periods
        private BigDecimal sma20;  // Simple Moving Average - 20 periods
        private BigDecimal ema5;   // Exponential Moving Average - 5 periods
        private BigDecimal ema10;  // Exponential Moving Average - 10 periods

        public MovingAverages() {
        }

        public BigDecimal getSma5() {
            return sma5;
        }

        public void setSma5(BigDecimal sma5) {
            this.sma5 = sma5;
        }

        public BigDecimal getSma10() {
            return sma10;
        }

        public void setSma10(BigDecimal sma10) {
            this.sma10 = sma10;
        }

        public BigDecimal getSma20() {
            return sma20;
        }

        public void setSma20(BigDecimal sma20) {
            this.sma20 = sma20;
        }

        public BigDecimal getEma5() {
            return ema5;
        }

        public void setEma5(BigDecimal ema5) {
            this.ema5 = ema5;
        }

        public BigDecimal getEma10() {
            return ema10;
        }

        public void setEma10(BigDecimal ema10) {
            this.ema10 = ema10;
        }
    }
}
