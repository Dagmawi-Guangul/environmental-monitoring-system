-- ======================================
-- V4: Enhance Data Aggregations Table
-- Add additional statistical columns
-- ======================================

-- Add new columns to data_aggregations table
ALTER TABLE data_aggregations ADD COLUMN IF NOT EXISTS sum_value DECIMAL(20, 4);
ALTER TABLE data_aggregations ADD COLUMN IF NOT EXISTS first_value DECIMAL(15, 4);
ALTER TABLE data_aggregations ADD COLUMN IF NOT EXISTS last_value DECIMAL(15, 4);
ALTER TABLE data_aggregations ADD COLUMN IF NOT EXISTS percentile_25 DECIMAL(15, 4);
ALTER TABLE data_aggregations ADD COLUMN IF NOT EXISTS percentile_50 DECIMAL(15, 4);
ALTER TABLE data_aggregations ADD COLUMN IF NOT EXISTS percentile_75 DECIMAL(15, 4);
ALTER TABLE data_aggregations ADD COLUMN IF NOT EXISTS trend_slope DECIMAL(15, 8);
ALTER TABLE data_aggregations ADD COLUMN IF NOT EXISTS unit VARCHAR(20);

-- Add index for trend analysis queries
CREATE INDEX IF NOT EXISTS idx_aggregations_trend ON data_aggregations(sensor_id, metric, period_type, trend_slope);

-- Comment for documentation
COMMENT ON COLUMN data_aggregations.sum_value IS 'Sum of all values in the period';
COMMENT ON COLUMN data_aggregations.first_value IS 'First recorded value in the period';
COMMENT ON COLUMN data_aggregations.last_value IS 'Last recorded value in the period';
COMMENT ON COLUMN data_aggregations.percentile_25 IS '25th percentile (first quartile)';
COMMENT ON COLUMN data_aggregations.percentile_50 IS '50th percentile (median)';
COMMENT ON COLUMN data_aggregations.percentile_75 IS '75th percentile (third quartile)';
COMMENT ON COLUMN data_aggregations.trend_slope IS 'Linear regression slope for trend detection';
COMMENT ON COLUMN data_aggregations.unit IS 'Unit of measurement for the metric';
