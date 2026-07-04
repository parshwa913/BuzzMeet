package com.buzzmeet.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

@ExtendWith(MockitoExtension.class)
@DisplayName("NotificationService")
class NotificationServiceTest {

    @Mock
    private NamedParameterJdbcTemplate jdbc;

    @InjectMocks
    private NotificationService notificationService;

    // ------------------------------------------------------------------ helpers
    private Map<String, Object> sampleNotificationRow() {
        Map<String, Object> row = new HashMap<>();
        row.put("NotificationId", 1);
        row.put("EmployeeId", 10);
        row.put("AssignmentId", 5);
        row.put("Message", "Your meeting has been scheduled.");
        row.put("SentAt", "2026-07-01 08:00:00");
        row.put("StartUTC", "2026-07-01 09:00:00");
        row.put("EndUTC", "2026-07-01 10:00:00");
        row.put("MeetingTitle", "Team Sync");
        return row;
    }

    // ===================================================================
    @Nested
    @DisplayName("getNotifications()")
    class GetNotificationsTests {

        @Test
        @DisplayName("returns notifications filtered by employeeId")
        void getNotifications_withEmployeeId() {
            when(jdbc.queryForList(anyString(), any(MapSqlParameterSource.class)))
                    .thenReturn(List.of(sampleNotificationRow()));

            List<Map<String, Object>> result = notificationService.getNotifications(10);

            assertThat(result).hasSize(1);
            assertThat(result.get(0)).containsEntry("EmployeeId", 10);
            verify(jdbc).queryForList(anyString(), any(MapSqlParameterSource.class));
        }

        @Test
        @DisplayName("returns all notifications when employeeId is null")
        void getNotifications_withoutEmployeeId() {
            when(jdbc.queryForList(anyString(), any(MapSqlParameterSource.class)))
                    .thenReturn(List.of(sampleNotificationRow(), sampleNotificationRow()));

            List<Map<String, Object>> result = notificationService.getNotifications(null);

            assertThat(result).hasSize(2);
            verify(jdbc).queryForList(anyString(), any(MapSqlParameterSource.class));
        }

        @Test
        @DisplayName("returns empty list when no notifications exist")
        void getNotifications_empty() {
            when(jdbc.queryForList(anyString(), any(MapSqlParameterSource.class)))
                    .thenReturn(List.of());

            List<Map<String, Object>> result = notificationService.getNotifications(10);

            assertThat(result).isEmpty();
        }

        @Test
        @DisplayName("normalizes SentAt timestamp to ISO-8601 UTC string")
        void getNotifications_normalizesTimestamp() {
            Map<String, Object> row = sampleNotificationRow();
            row.put("SentAt", java.sql.Timestamp.valueOf("2026-07-01 08:00:00"));

            when(jdbc.queryForList(anyString(), any(MapSqlParameterSource.class)))
                    .thenReturn(List.of(row));

            List<Map<String, Object>> result = notificationService.getNotifications(10);

            assertThat(result).hasSize(1);
            Object sentAt = result.get(0).get("SentAt");
            // Should be converted to an ISO-8601 string (contains 'Z' or 'T')
            assertThat(sentAt).isInstanceOf(String.class);
            assertThat(sentAt.toString()).contains("T");
        }

        @Test
        @DisplayName("handles null timestamp fields gracefully")
        void getNotifications_nullTimestamp() {
            Map<String, Object> row = sampleNotificationRow();
            row.put("SentAt", null);
            row.put("StartUTC", null);

            when(jdbc.queryForList(anyString(), any(MapSqlParameterSource.class)))
                    .thenReturn(List.of(row));

            List<Map<String, Object>> result = notificationService.getNotifications(10);

            assertThat(result).hasSize(1);
            assertThat(result.get(0).get("SentAt")).isNull();
            assertThat(result.get(0).get("StartUTC")).isNull();
        }
    }
}
