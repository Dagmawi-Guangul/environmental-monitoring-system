package com.environmental.monitoring.service;

import com.environmental.monitoring.dto.*;
import com.environmental.monitoring.exception.ResourceNotFoundException;
import com.environmental.monitoring.model.*;
import com.environmental.monitoring.repository.AlertRepository;
import com.environmental.monitoring.repository.AlertRuleRepository;
import com.environmental.monitoring.repository.SensorRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("AlertService Tests")
class AlertServiceTest {

    @Mock
    private AlertRepository alertRepository;

    @Mock
    private AlertRuleRepository alertRuleRepository;

    @Mock
    private SensorRepository sensorRepository;

    @Mock
    private WebSocketService webSocketService;

    @InjectMocks
    private AlertService alertService;

    private Sensor testSensor;
    private Alert testAlert;
    private AlertRule testAlertRule;
    private AlertRequest testAlertRequest;
    private AlertRuleRequest testAlertRuleRequest;

    @BeforeEach
    void setUp() {
        testSensor = new Sensor();
        testSensor.setId(1L);
        testSensor.setName("Test Sensor");
        testSensor.setType(SensorType.TEMPERATURE);
        testSensor.setStatus(SensorStatus.ACTIVE);

        testAlert = new Alert();
        testAlert.setId(1L);
        testAlert.setSensor(testSensor);
        testAlert.setMessage("Temperature threshold exceeded");
        testAlert.setSeverity(AlertSeverity.HIGH);
        testAlert.setStatus(AlertStatus.ACTIVE);
        testAlert.setMetricType("temperature");
        testAlert.setActualValue(new BigDecimal("45.5"));
        testAlert.setThresholdValue(new BigDecimal("40.0"));
        testAlert.setTriggeredAt(LocalDateTime.now());

        testAlertRule = new AlertRule();
        testAlertRule.setId(1L);
        testAlertRule.setName("High Temperature Alert");
        testAlertRule.setDescription("Alert when temperature exceeds 40°C");
        testAlertRule.setMetricType("temperature");
        testAlertRule.setComparisonOperator(ComparisonOperator.GREATER_THAN);
        testAlertRule.setThresholdValue(new BigDecimal("40.0"));
        testAlertRule.setSeverity(AlertSeverity.HIGH);
        testAlertRule.setEnabled(true);
        testAlertRule.setCooldownMinutes(15);
        testAlertRule.setCreatedBy("admin");

        testAlertRequest = new AlertRequest();
        testAlertRequest.setSensorId(1L);
        testAlertRequest.setMessage("Test alert message");
        testAlertRequest.setSeverity(AlertSeverity.MEDIUM);
        testAlertRequest.setMetricType("humidity");
        testAlertRequest.setActualValue(new BigDecimal("85.0"));
        testAlertRequest.setThresholdValue(new BigDecimal("80.0"));

        testAlertRuleRequest = new AlertRuleRequest();
        testAlertRuleRequest.setName("New Alert Rule");
        testAlertRuleRequest.setDescription("Test alert rule");
        testAlertRuleRequest.setMetricType("humidity");
        testAlertRuleRequest.setComparisonOperator(ComparisonOperator.GREATER_THAN);
        testAlertRuleRequest.setThresholdValue(new BigDecimal("80.0"));
        testAlertRuleRequest.setSeverity(AlertSeverity.MEDIUM);
        testAlertRuleRequest.setEnabled(true);
        testAlertRuleRequest.setCooldownMinutes(10);
    }

    @Nested
    @DisplayName("Alert CRUD Tests")
    class AlertCrudTests {

        @Test
        @DisplayName("Should create alert successfully")
        void shouldCreateAlertSuccessfully() {
            when(sensorRepository.findById(1L)).thenReturn(Optional.of(testSensor));
            when(alertRepository.save(any(Alert.class))).thenAnswer(invocation -> {
                Alert alert = invocation.getArgument(0);
                alert.setId(1L);
                return alert;
            });
            doNothing().when(webSocketService).broadcastAlert(any());

            AlertResponse response = alertService.createAlert(testAlertRequest);

            assertThat(response).isNotNull();
            assertThat(response.getMessage()).isEqualTo("Test alert message");
            assertThat(response.getSeverity()).isEqualTo(AlertSeverity.MEDIUM);
            verify(alertRepository).save(any(Alert.class));
        }

        @Test
        @DisplayName("Should throw exception when sensor not found for alert")
        void shouldThrowExceptionWhenSensorNotFoundForAlert() {
            when(sensorRepository.findById(1L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> alertService.createAlert(testAlertRequest))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("Sensor not found");
        }

        @Test
        @DisplayName("Should get alert by ID")
        void shouldGetAlertById() {
            when(alertRepository.findById(1L)).thenReturn(Optional.of(testAlert));

            AlertResponse response = alertService.getAlertById(1L);

            assertThat(response).isNotNull();
            assertThat(response.getId()).isEqualTo(1L);
            assertThat(response.getMessage()).isEqualTo("Temperature threshold exceeded");
        }

        @Test
        @DisplayName("Should throw exception when alert not found")
        void shouldThrowExceptionWhenAlertNotFound() {
            when(alertRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> alertService.getAlertById(99L))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("Alert not found");
        }

        @Test
        @DisplayName("Should get paginated alerts")
        void shouldGetPaginatedAlerts() {
            Pageable pageable = PageRequest.of(0, 10);
            Page<Alert> alertPage = new PageImpl<>(Arrays.asList(testAlert), pageable, 1);
            when(alertRepository.findAlerts(any(), any(), any(), any(), any(), eq(pageable)))
                    .thenReturn(alertPage);

            PageResponse<AlertResponse> response = alertService.getAlerts(
                    null, null, null, null, null, pageable);

            assertThat(response).isNotNull();
            assertThat(response.getContent()).hasSize(1);
        }

        @Test
        @DisplayName("Should get active alerts")
        void shouldGetActiveAlerts() {
            when(alertRepository.findActiveAlerts()).thenReturn(Arrays.asList(testAlert));

            List<AlertResponse> response = alertService.getActiveAlerts();

            assertThat(response).hasSize(1);
            assertThat(response.get(0).getStatus()).isEqualTo(AlertStatus.ACTIVE);
        }

        @Test
        @DisplayName("Should acknowledge alert")
        void shouldAcknowledgeAlert() {
            when(alertRepository.findById(1L)).thenReturn(Optional.of(testAlert));
            when(alertRepository.save(any(Alert.class))).thenAnswer(i -> i.getArgument(0));

            AlertResponse response = alertService.acknowledgeAlert(1L, "testuser");

            assertThat(response).isNotNull();
            ArgumentCaptor<Alert> alertCaptor = ArgumentCaptor.forClass(Alert.class);
            verify(alertRepository).save(alertCaptor.capture());
            assertThat(alertCaptor.getValue().getStatus()).isEqualTo(AlertStatus.ACKNOWLEDGED);
        }

        @Test
        @DisplayName("Should resolve alert")
        void shouldResolveAlert() {
            testAlert.setStatus(AlertStatus.ACKNOWLEDGED);
            when(alertRepository.findById(1L)).thenReturn(Optional.of(testAlert));
            when(alertRepository.save(any(Alert.class))).thenAnswer(i -> i.getArgument(0));

            AlertResponse response = alertService.resolveAlert(1L, "testuser", "Issue resolved");

            assertThat(response).isNotNull();
            ArgumentCaptor<Alert> alertCaptor = ArgumentCaptor.forClass(Alert.class);
            verify(alertRepository).save(alertCaptor.capture());
            assertThat(alertCaptor.getValue().getStatus()).isEqualTo(AlertStatus.RESOLVED);
        }

        @Test
        @DisplayName("Should delete alert")
        void shouldDeleteAlert() {
            when(alertRepository.existsById(1L)).thenReturn(true);
            doNothing().when(alertRepository).deleteById(1L);

            assertThatCode(() -> alertService.deleteAlert(1L))
                    .doesNotThrowAnyException();

            verify(alertRepository).deleteById(1L);
        }
    }

    @Nested
    @DisplayName("Alert Rule Tests")
    class AlertRuleTests {

        @Test
        @DisplayName("Should create alert rule successfully")
        void shouldCreateAlertRuleSuccessfully() {
            when(alertRuleRepository.save(any(AlertRule.class))).thenAnswer(invocation -> {
                AlertRule rule = invocation.getArgument(0);
                rule.setId(1L);
                return rule;
            });

            AlertRuleResponse response = alertService.createAlertRule(testAlertRuleRequest, "admin");

            assertThat(response).isNotNull();
            assertThat(response.getName()).isEqualTo("New Alert Rule");
            assertThat(response.getMetricType()).isEqualTo("humidity");
            verify(alertRuleRepository).save(any(AlertRule.class));
        }

        @Test
        @DisplayName("Should create alert rule with sensor")
        void shouldCreateAlertRuleWithSensor() {
            testAlertRuleRequest.setSensorId(1L);
            when(sensorRepository.findById(1L)).thenReturn(Optional.of(testSensor));
            when(alertRuleRepository.save(any(AlertRule.class))).thenAnswer(invocation -> {
                AlertRule rule = invocation.getArgument(0);
                rule.setId(1L);
                return rule;
            });

            AlertRuleResponse response = alertService.createAlertRule(testAlertRuleRequest, "admin");

            assertThat(response).isNotNull();
            verify(sensorRepository).findById(1L);
        }

        @Test
        @DisplayName("Should get alert rule by ID")
        void shouldGetAlertRuleById() {
            when(alertRuleRepository.findById(1L)).thenReturn(Optional.of(testAlertRule));

            AlertRuleResponse response = alertService.getAlertRuleById(1L);

            assertThat(response).isNotNull();
            assertThat(response.getId()).isEqualTo(1L);
            assertThat(response.getName()).isEqualTo("High Temperature Alert");
        }

        @Test
        @DisplayName("Should update alert rule")
        void shouldUpdateAlertRule() {
            when(alertRuleRepository.findById(1L)).thenReturn(Optional.of(testAlertRule));
            when(alertRuleRepository.save(any(AlertRule.class))).thenAnswer(i -> i.getArgument(0));

            testAlertRuleRequest.setName("Updated Alert Rule");
            AlertRuleResponse response = alertService.updateAlertRule(1L, testAlertRuleRequest);

            assertThat(response).isNotNull();
            ArgumentCaptor<AlertRule> ruleCaptor = ArgumentCaptor.forClass(AlertRule.class);
            verify(alertRuleRepository).save(ruleCaptor.capture());
            assertThat(ruleCaptor.getValue().getName()).isEqualTo("Updated Alert Rule");
        }

        @Test
        @DisplayName("Should toggle alert rule")
        void shouldToggleAlertRule() {
            when(alertRuleRepository.findById(1L)).thenReturn(Optional.of(testAlertRule));
            when(alertRuleRepository.save(any(AlertRule.class))).thenAnswer(i -> i.getArgument(0));

            alertService.toggleAlertRule(1L, false);

            ArgumentCaptor<AlertRule> ruleCaptor = ArgumentCaptor.forClass(AlertRule.class);
            verify(alertRuleRepository).save(ruleCaptor.capture());
            assertThat(ruleCaptor.getValue().getEnabled()).isFalse();
        }

        @Test
        @DisplayName("Should delete alert rule")
        void shouldDeleteAlertRule() {
            when(alertRuleRepository.existsById(1L)).thenReturn(true);
            doNothing().when(alertRuleRepository).deleteById(1L);

            assertThatCode(() -> alertService.deleteAlertRule(1L))
                    .doesNotThrowAnyException();

            verify(alertRuleRepository).deleteById(1L);
        }
    }

    @Nested
    @DisplayName("Alert Rule Engine Tests")
    class AlertRuleEngineTests {

        @Test
        @DisplayName("Should evaluate sensor data against rules")
        void shouldEvaluateSensorDataAgainstRules() {
            testAlertRule.setSensor(testSensor);
            when(alertRuleRepository.findApplicableRules(eq(1L), eq(SensorType.TEMPERATURE), eq("temperature")))
                    .thenReturn(Arrays.asList(testAlertRule));
            when(alertRepository.save(any(Alert.class))).thenAnswer(invocation -> {
                Alert alert = invocation.getArgument(0);
                alert.setId(1L);
                return alert;
            });
            when(alertRuleRepository.save(any(AlertRule.class))).thenAnswer(i -> i.getArgument(0));
            doNothing().when(webSocketService).broadcastAlert(any());

            // Value exceeds threshold of 40.0
            alertService.evaluateSensorData(testSensor, "temperature", new BigDecimal("45.0"));

            verify(alertRepository).save(any(Alert.class));
        }

        @Test
        @DisplayName("Should not create alert when below threshold")
        void shouldNotCreateAlertWhenBelowThreshold() {
            when(alertRuleRepository.findApplicableRules(eq(1L), eq(SensorType.TEMPERATURE), eq("temperature")))
                    .thenReturn(Arrays.asList(testAlertRule));

            // Value is below threshold of 40.0
            alertService.evaluateSensorData(testSensor, "temperature", new BigDecimal("35.0"));

            verify(alertRepository, never()).save(any(Alert.class));
        }

        @Test
        @DisplayName("Should not evaluate disabled rules")
        void shouldNotEvaluateDisabledRules() {
            testAlertRule.setEnabled(false);
            when(alertRuleRepository.findApplicableRules(anyLong(), any(), anyString()))
                    .thenReturn(Arrays.asList(testAlertRule));

            alertService.evaluateSensorData(testSensor, "temperature", new BigDecimal("45.0"));

            verify(alertRepository, never()).save(any(Alert.class));
        }

        @Test
        @DisplayName("Should handle null sensor gracefully")
        void shouldHandleNullSensorGracefully() {
            assertThatCode(() -> alertService.evaluateSensorData(null, "temperature", new BigDecimal("45.0")))
                    .doesNotThrowAnyException();

            verify(alertRuleRepository, never()).findApplicableRules(any(), any(), any());
        }
    }

    @Nested
    @DisplayName("Statistics Tests")
    class StatisticsTests {

        @Test
        @DisplayName("Should get alert statistics")
        void shouldGetAlertStatistics() {
            when(alertRepository.countActiveAlerts()).thenReturn(5L);
            when(alertRepository.count()).thenReturn(100L);
            when(alertRuleRepository.count()).thenReturn(10L);
            when(alertRuleRepository.countByEnabled(true)).thenReturn(8L);
            when(alertRepository.countActiveAlertsBySeverity()).thenReturn(Arrays.asList(
                    new Object[]{AlertSeverity.HIGH, 2L},
                    new Object[]{AlertSeverity.MEDIUM, 3L}
            ));

            AlertService.AlertStats stats = alertService.getAlertStats();

            assertThat(stats.getTotalActive()).isEqualTo(5L);
            assertThat(stats.getTotalAlerts()).isEqualTo(100L);
            assertThat(stats.getTotalRules()).isEqualTo(10L);
            assertThat(stats.getEnabledRules()).isEqualTo(8L);
            assertThat(stats.getActiveBySeverity()).containsEntry("HIGH", 2L);
            assertThat(stats.getActiveBySeverity()).containsEntry("MEDIUM", 3L);
        }
    }
}
