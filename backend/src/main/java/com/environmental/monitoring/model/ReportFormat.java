package com.environmental.monitoring.model;

/**
 * Enum representing report output formats
 */
public enum ReportFormat {
    PDF("application/pdf", ".pdf"),
    CSV("text/csv", ".csv"),
    JSON("application/json", ".json"),
    EXCEL("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", ".xlsx");

    private final String mimeType;
    private final String extension;

    ReportFormat(String mimeType, String extension) {
        this.mimeType = mimeType;
        this.extension = extension;
    }

    public String getMimeType() {
        return mimeType;
    }

    public String getExtension() {
        return extension;
    }
}
