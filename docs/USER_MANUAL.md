# Environmental Monitoring System - User Manual

## Table of Contents

1. [Getting Started](#getting-started)
2. [Dashboard Overview](#dashboard-overview)
3. [Sensor Management](#sensor-management)
4. [Sensor Map](#sensor-map)
5. [Alerts & Notifications](#alerts--notifications)
6. [Historical Data](#historical-data)
7. [Data Analytics](#data-analytics)
8. [Reports](#reports)
9. [User Account](#user-account)
10. [Keyboard Shortcuts](#keyboard-shortcuts)
11. [Troubleshooting](#troubleshooting)

---

## Getting Started

### System Requirements

- **Browser**: Modern web browser (Chrome 90+, Firefox 88+, Safari 14+, Edge 90+)
- **Screen Resolution**: Minimum 1024x768, recommended 1920x1080
- **JavaScript**: Must be enabled
- **Cookies**: Must be enabled for authentication

### Accessing the System

1. Open your web browser
2. Navigate to the system URL (provided by your administrator)
3. You will see the login screen

### Logging In

1. Enter your **username** or **email address**
2. Enter your **password**
3. Click **Sign In**

**Default Test Credentials:**
| Role | Username | Password |
|------|----------|----------|
| Administrator | admin | admin123 |
| Operator | operator | operator123 |
| Viewer | viewer | viewer123 |

### User Roles

| Role | Permissions |
|------|-------------|
| **Viewer** | View dashboard, sensors, data, reports (read-only) |
| **Operator** | Viewer + Create/edit sensors, submit data, manage alerts |
| **Admin** | Operator + User management, system configuration |

---

## Dashboard Overview

The Dashboard is your main control center for monitoring environmental data in real-time.

### Navigation

The top navigation bar provides quick access to all system pages:

| Icon | Page | Description |
|------|------|-------------|
| <i class="fas fa-chart-line"></i> | Dashboard | Real-time overview |
| <i class="fas fa-satellite-dish"></i> | Sensors | Sensor management |
| <i class="fas fa-map-marked-alt"></i> | Map | Geographic view |
| <i class="fas fa-bell"></i> | Alerts | Alert management |
| <i class="fas fa-history"></i> | History | Historical data |
| <i class="fas fa-chart-bar"></i> | Analytics | Data analysis |
| <i class="fas fa-file-alt"></i> | Reports | Report generation |

### Statistics Cards

At the top of the dashboard, you'll see four summary cards:

1. **Active Sensors** - Number of currently operational sensors
2. **Healthy** - Sensors operating within normal parameters
3. **Active Alerts** - Current unresolved alerts
4. **Data Points Today** - Total readings received today

### Real-time Charts

The dashboard displays four main charts:

1. **Air Quality Index** - PM2.5, PM10, and AQI trends
2. **Temperature & Humidity** - Weather conditions
3. **Water Quality** - pH, turbidity, dissolved oxygen
4. **Current Readings** - Gauge displays for latest values

**Chart Controls:**
- Use the dropdown to change the time range (1 hour, 24 hours, 7 days, 30 days)
- Charts update automatically when new data arrives
- Hover over data points to see exact values

### Action Buttons

- **Refresh** - Manually refresh all dashboard data
- **Export** - Export current data to CSV

---

## Sensor Management

The Sensors page allows you to view, add, edit, and manage all environmental sensors.

### Viewing Sensors

Sensors are displayed in a grid or table format showing:
- Sensor name and type
- Current status (Active, Inactive, Maintenance, Failed)
- Location coordinates
- Last reading timestamp
- Current values

### Adding a New Sensor

1. Click the **Add Sensor** button
2. Fill in the required fields:
   - **Sensor Name** - Unique identifier (max 100 characters)
   - **Sensor Type** - Select from: Air Quality, Weather, Water Quality, Soil, Noise, UV Radiation
   - **Status** - Active, Inactive, Maintenance, or Failed
   - **Latitude/Longitude** - GPS coordinates (use decimal format)
3. Optional fields:
   - UUID - Auto-generated if left empty
   - Description - Purpose and location details
   - Manufacturer and Model
   - Firmware Version
   - Installation Date
4. Click **Save Sensor**

### Editing a Sensor

1. Locate the sensor in the list
2. Click the **Edit** (pencil) icon
3. Modify the desired fields
4. Click **Save Sensor**

### Deleting a Sensor

1. Click the **Delete** (trash) icon on the sensor
2. Review the confirmation dialog
3. Click **Delete Sensor** to confirm

**Warning:** Deleting a sensor permanently removes all associated data.

### Sensor Status Indicators

| Status | Color | Description |
|--------|-------|-------------|
| Active | Green | Sensor is operational and transmitting |
| Inactive | Gray | Sensor is disabled |
| Maintenance | Yellow | Sensor is under maintenance |
| Failed | Red | Sensor has a malfunction |

---

## Sensor Map

The Map page provides a geographic visualization of all sensors.

### Map Controls

**Navigation:**
- Click and drag to pan the map
- Use scroll wheel or +/- buttons to zoom
- Click **Fit All** to show all sensors

**Heat Map:**
1. Toggle **Heat Map** switch to enable
2. Select a **Metric** (Temperature, Humidity, PM2.5, CO2, Noise)
3. View the color gradient showing intensity levels
4. Toggle **Markers** to show/hide sensor pins

**Clustering:**
- Enable **Clustering** to group nearby sensors
- Click a cluster to zoom in and see individual sensors
- Clusters show the count of sensors in each group

### Map Legend

When heat map is enabled, a legend shows:
- **Low** - Blue/Green colors
- **High** - Red/Orange colors

Color gradients vary by metric:
- Temperature: Blue (cold) → Red (hot)
- Humidity: Yellow (dry) → Blue (humid)
- PM2.5: Green (good) → Purple (hazardous)

### Sensor Popups

Click a sensor marker to see:
- Sensor name and type
- Current status
- Latest readings
- Link to sensor details

---

## Alerts & Notifications

The Alerts page helps you monitor and respond to environmental conditions that exceed defined thresholds.

### Alert Statistics

Four cards at the top show counts by severity:
- **Critical** - Immediate attention required
- **High** - Requires prompt attention
- **Medium** - Should be addressed soon
- **Low** - Informational

### Filtering Alerts

Use the filter controls to narrow down alerts:
- **Status** - Active, Acknowledged, Resolved
- **Severity** - Critical, High, Medium, Low
- **Sensor** - Filter by specific sensor
- **Time Range** - Last 24 hours, 7 days, 30 days, all time

Click **Apply** to filter or **Clear** to reset.

### Managing Alerts

**Individual Alert Actions:**
- **Acknowledge** - Mark that you've seen the alert
- **Resolve** - Mark the issue as resolved
- **View** - See full alert details

**Bulk Actions:**
1. Select alerts using checkboxes
2. Use **Select All** to select all visible
3. Click **Acknowledge Selected** or **Resolve Selected**

### Alert Severity Levels

| Severity | Description | Example |
|----------|-------------|---------|
| Critical | Immediate danger | Toxic gas detected |
| High | Urgent attention | Temperature exceeds safe limits |
| Medium | Should monitor | Elevated PM2.5 levels |
| Low | Informational | Sensor battery low |

### Alert Rules

Switch to the **Alert Rules** tab to manage automated alerts.

**Creating an Alert Rule:**
1. Click **New Rule**
2. Enter rule details:
   - **Rule Name** - Descriptive name
   - **Sensor** - Select target sensor
   - **Metric** - Select metric to monitor
   - **Condition** - Greater than, Less than, Equals, etc.
   - **Threshold** - Value that triggers the alert
   - **Severity** - Alert severity level
   - **Cooldown** - Minimum minutes between repeated alerts
3. Click **Save Rule**

**Managing Rules:**
- Click **Edit** to modify a rule
- Toggle **Enabled/Disabled** to activate/deactivate
- Click **Delete** to remove a rule

### Browser Notifications

Enable browser notifications to receive alerts even when the dashboard is minimized:

1. Click the bell icon in the header
2. Allow notifications when prompted
3. Critical and High severity alerts will appear as desktop notifications

---

## Historical Data

The History page allows you to explore and analyze past sensor readings.

### Loading Historical Data

1. Select a **Sensor** from the dropdown
2. Select a **Metric** (available metrics depend on sensor type)
3. Choose a date range using:
   - **Start/End Date** pickers, or
   - **Quick Ranges**: Last Hour, 6 Hours, 24 Hours, 7 Days, 30 Days
4. Click **Load Data**

### Statistics Summary

After loading data, you'll see:
- **Data Points** - Total number of readings
- **Minimum** - Lowest recorded value
- **Maximum** - Highest recorded value
- **Average** - Mean value
- **Std Dev** - Standard deviation

### Time-Series Chart

The chart displays historical data over time:
- **Zoom In/Out** - Use buttons or scroll wheel
- **Pan** - Click and drag on the chart
- **Reset** - Click reset button to restore original view
- **Hover** - See exact values at any point

### Data Table

Below the chart, a table shows individual readings:
- Timestamp
- Value
- Unit
- Quality Score

Use pagination to navigate through large datasets.

### Exporting Data

Click **Export CSV** to download the currently loaded data.

---

## Data Analytics

The Analytics page provides statistical analysis and aggregations of sensor data.

### Loading Analytics

1. Select a **Sensor**
2. Select a **Metric**
3. Choose an **Aggregation Period**:
   - Hourly - Statistics per hour
   - Daily - Statistics per day
   - Weekly - Statistics per week
   - Monthly - Statistics per month
4. Click **Load Analytics**

### Summary Statistics

View computed statistics:
- **Average** - Mean value over the period
- **Minimum** - Lowest value
- **Maximum** - Highest value
- **Std Deviation** - Data variability

### Trend Analysis

- **Trend Direction** - Increasing, Decreasing, or Stable
- **Percentiles** - 25th, 50th (median), 75th percentile values
- **Sample Count** - Number of data points analyzed

### Moving Averages

View calculated moving averages:
- **SMA (5, 10, 20)** - Simple Moving Average
- **EMA (5, 10)** - Exponential Moving Average

### Aggregation Chart

The chart displays:
- **Blue Line** - Average values
- **Green Line** - Minimum values
- **Red Line** - Maximum values

### Manual Aggregation

Click **Run Aggregation** to manually trigger data aggregation for the selected sensor.

---

## Reports

The Reports page allows you to generate, download, and manage reports.

### Quick Reports

Use quick report buttons for common report types:

| Report | Format | Description |
|--------|--------|-------------|
| Sensor Summary | PDF | Overview of all sensors |
| Data Analysis | CSV | Raw data export |
| Alert Summary | PDF | Alert statistics and history |
| Compliance | PDF | Regulatory compliance report |

### Custom Reports

1. Click **New Report**
2. Fill in report details:
   - **Report Name** - Descriptive title
   - **Report Type** - Select report type
   - **Format** - PDF, CSV, or JSON
   - **Sensor** - Specific sensor or all sensors
   - **Period Start/End** - Date range for data
3. Select options:
   - Include Statistics
   - Include Charts
   - Include Alerts
   - Include Raw Data
4. Click **Generate Report**

### Report Status

Reports are generated asynchronously:
| Status | Description |
|--------|-------------|
| Pending | Queued for generation |
| Generating | Currently being created |
| Completed | Ready for download |
| Failed | Error during generation |

### Downloading Reports

1. Wait for status to show **Completed**
2. Click the **Download** button
3. The report will download to your browser

### Deleting Reports

Click the **Delete** button to remove a report. Reports automatically expire after 7 days.

---

## User Account

### Profile Menu

Click your username in the top-right corner to access:
- View profile information
- Logout

### Theme Toggle

Click the moon/sun icon to switch between:
- **Dark Mode** - Dark background, easier on eyes
- **Light Mode** - Traditional light background

### Session Management

- Sessions expire after 24 hours of inactivity
- Tokens automatically refresh while you're active
- Click **Logout** to end your session immediately

---

## Keyboard Shortcuts

| Shortcut | Action |
|----------|--------|
| `1` | Go to Dashboard |
| `2` | Go to Sensors |
| `3` | Go to Map |
| `4` | Go to Alerts |
| `5` | Go to History |
| `6` | Go to Analytics |
| `7` | Go to Reports |
| `Esc` | Close modal dialogs |
| `r` | Refresh current page data |

---

## Troubleshooting

### Common Issues

**Cannot Log In**
- Verify username and password are correct
- Check if Caps Lock is enabled
- Contact administrator if account is locked

**No Data Appearing**
- Verify sensors are in Active status
- Check browser console for errors (F12)
- Ensure backend server is running
- Try refreshing the page

**Charts Not Loading**
- Clear browser cache
- Disable browser extensions temporarily
- Try a different browser

**Real-time Updates Not Working**
- Check WebSocket connection status
- Verify firewall allows WebSocket connections
- Try reconnecting (refresh page)

**Map Not Displaying**
- Ensure internet connection (maps require external tiles)
- Check if browser blocks third-party content
- Verify sensor coordinates are valid

### Browser Console

To view technical errors:
1. Press `F12` to open Developer Tools
2. Click the **Console** tab
3. Look for red error messages
4. Share these with your administrator for support

### Clearing Cache

If experiencing display issues:

**Chrome:**
1. Press `Ctrl+Shift+Delete`
2. Select "Cached images and files"
3. Click "Clear data"

**Firefox:**
1. Press `Ctrl+Shift+Delete`
2. Select "Cache"
3. Click "Clear Now"

### Contact Support

If you continue to experience issues:
1. Note the error message
2. Record the steps to reproduce
3. Contact your system administrator
4. Provide browser type and version

---

## Appendix

### Sensor Types

| Type | Metrics Measured |
|------|-----------------|
| Air Quality | PM2.5, PM10, O3, NO2, CO, AQI |
| Weather | Temperature, Humidity, Pressure, Wind |
| Water Quality | pH, Dissolved Oxygen, Turbidity, Temperature |
| Soil | Moisture, pH, NPK levels, Temperature |
| Noise | Decibels (dB), Peak levels |
| UV Radiation | UV Index, UV-A, UV-B |

### Data Quality Scores

| Score | Description |
|-------|-------------|
| 0.9 - 1.0 | Excellent quality |
| 0.7 - 0.9 | Good quality |
| 0.5 - 0.7 | Moderate quality |
| 0.3 - 0.5 | Poor quality |
| 0.0 - 0.3 | Very poor quality |

### Alert Conditions

| Operator | Description |
|----------|-------------|
| > | Greater than threshold |
| >= | Greater than or equal |
| < | Less than threshold |
| <= | Less than or equal |
| = | Equals threshold |
| != | Not equal to threshold |

---

*Last Updated: December 2024*
*Version: 1.0.0*
