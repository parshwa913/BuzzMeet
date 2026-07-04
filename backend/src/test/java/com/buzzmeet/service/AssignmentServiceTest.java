package com.buzzmeet.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.never;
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
import org.springframework.security.authorization.AuthorizationDeniedException;

import com.buzzmeet.exception.ResourceNotFoundException;
import com.buzzmeet.security.CurrentUserService;
import com.buzzmeet.security.Permissions;

@ExtendWith(MockitoExtension.class)
@DisplayName("AssignmentService")
class AssignmentServiceTest {

    @Mock
    private NamedParameterJdbcTemplate jdbc;

    @Mock
    private CurrentUserService currentUserService;

    @Mock
    private AuditLogWriter auditLogWriter;

    @InjectMocks
    private AssignmentService assignmentService;

    // ------------------------------------------------------------------ helpers
    private Map<String, Object> sampleAssignmentRow(int id) {
        Map<String, Object> row = new HashMap<>();
        row.put("AssignmentId", id);
        row.put("OrganizerId", 1);
        row.put("MeetingTitle", "Standup");
        row.put("StartUTC", "2026-07-01 09:00:00");
        row.put("EndUTC", "2026-07-01 09:30:00");
        row.put("Status", "SCHEDULED");
        row.put("Priority", "NORMAL");
        row.put("OrganizerTimeZone", "America/New_York");
        row.put("IsRecurring", "N");
        return row;
    }

    private Map<String, Object> createRequest() {
        Map<String, Object> req = new HashMap<>();
        req.put("meetingTitle", "Team Sync");
        req.put("startUtc", "2026-07-01T09:00:00Z");
        req.put("endUtc", "2026-07-01T10:00:00Z");
        req.put("status", "SCHEDULED");
        req.put("priority", "NORMAL");
        req.put("organizerTimeZone", "America/New_York");
        return req;
    }

    // ===================================================================
    @Nested
    @DisplayName("createAssignment()")
    class CreateAssignmentTests {

        @Test
        @DisplayName("inserts assignment when organizer is the current user")
        void createAssignment_asSelf() {
            when(currentUserService.currentEmployeeId()).thenReturn(1);
            when(jdbc.queryForObject(anyString(), any(MapSqlParameterSource.class), eq(Integer.class)))
                    .thenReturn(100);
            when(jdbc.update(anyString(), any(MapSqlParameterSource.class))).thenReturn(1);

            Map<String, Object> req = createRequest();
            req.put("organizerId", 1); // same as current user

            assignmentService.createAssignment(req);

            verify(jdbc).update(anyString(), any(MapSqlParameterSource.class));
        }

        @Test
        @DisplayName("inserts assignment for another organizer when caller has MEETING_OVERRIDE permission")
        void createAssignment_forOtherWithPermission() {
            when(currentUserService.currentEmployeeId()).thenReturn(1);
            when(currentUserService.hasAuthority(Permissions.MEETING_OVERRIDE)).thenReturn(true);
            when(jdbc.queryForObject(anyString(), any(MapSqlParameterSource.class), eq(Integer.class)))
                    .thenReturn(100);
            when(jdbc.update(anyString(), any(MapSqlParameterSource.class))).thenReturn(1);

            Map<String, Object> req = createRequest();
            req.put("organizerId", 99); // different organizer

            assignmentService.createAssignment(req);

            verify(jdbc).update(anyString(), any(MapSqlParameterSource.class));
        }

        @Test
        @DisplayName("throws AuthorizationDeniedException when creating for another organizer without permission")
        void createAssignment_forOtherWithoutPermission() {
            when(currentUserService.currentEmployeeId()).thenReturn(1);
            when(currentUserService.hasAuthority(Permissions.MEETING_OVERRIDE)).thenReturn(false);

            Map<String, Object> req = createRequest();
            req.put("organizerId", 99);

            assertThatThrownBy(() -> assignmentService.createAssignment(req))
                    .isInstanceOf(AuthorizationDeniedException.class)
                    .hasMessageContaining("Only managers/admins");

            verify(jdbc, never()).update(anyString(), any(MapSqlParameterSource.class));
        }
    }

    // ===================================================================
    @Nested
    @DisplayName("getAssignment()")
    class GetAssignmentTests {

        @Test
        @DisplayName("returns normalized assignment map when found")
        void getAssignment_found() {
            when(jdbc.queryForList(anyString(), any(MapSqlParameterSource.class)))
                    .thenReturn(List.of(sampleAssignmentRow(10)));

            Map<String, Object> result = assignmentService.getAssignment(10);

            assertThat(result).containsKey("AssignmentId");
        }

        @Test
        @DisplayName("throws ResourceNotFoundException when assignment does not exist")
        void getAssignment_notFound() {
            when(jdbc.queryForList(anyString(), any(MapSqlParameterSource.class)))
                    .thenReturn(List.of());

            assertThatThrownBy(() -> assignmentService.getAssignment(999))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("Assignment not found: 999");
        }
    }

    // ===================================================================
    @Nested
    @DisplayName("getAssignments()")
    class GetAssignmentsTests {

        @Test
        @DisplayName("returns list of assignments matching all provided filters")
        void getAssignments_withFilters() {
            when(jdbc.queryForList(anyString(), any(MapSqlParameterSource.class)))
                    .thenReturn(List.of(sampleAssignmentRow(1), sampleAssignmentRow(2)));

            List<Map<String, Object>> result = assignmentService.getAssignments(
                    1, null, "SCHEDULED", null, null,
                    "2026-07-01 00:00:00", "2026-07-31 23:59:59", "NORMAL");

            assertThat(result).hasSize(2);
        }

        @Test
        @DisplayName("returns empty list when no assignments match")
        void getAssignments_empty() {
            when(jdbc.queryForList(anyString(), any(MapSqlParameterSource.class)))
                    .thenReturn(List.of());

            List<Map<String, Object>> result = assignmentService.getAssignments(
                    null, null, null, null, null, null, null, null);

            assertThat(result).isEmpty();
        }
    }

    // ===================================================================
    @Nested
    @DisplayName("deleteAssignment()")
    class DeleteAssignmentTests {

        @Test
        @DisplayName("deletes assignment and all related records")
        void deleteAssignment_success() {
            // assertCanEditAssignment -> getAssignment
            when(jdbc.queryForList(anyString(), any(MapSqlParameterSource.class)))
                    .thenReturn(List.of(sampleAssignmentRow(10)));
            // replacement count check
            when(jdbc.queryForObject(anyString(), any(MapSqlParameterSource.class), eq(Integer.class)))
                    .thenReturn(0);
            when(currentUserService.currentEmployeeId()).thenReturn(1);
            when(jdbc.update(anyString(), any(MapSqlParameterSource.class))).thenReturn(1);

            assignmentService.deleteAssignment(10);

            // video reservations + meeting assignments + participants + notifications + assignment
            verify(jdbc, atLeastOnce()).update(anyString(), any(MapSqlParameterSource.class));
        }

        @Test
        @DisplayName("throws IllegalStateException when replacement assignments exist")
        void deleteAssignment_hasReplacements() {
            when(jdbc.queryForList(anyString(), any(MapSqlParameterSource.class)))
                    .thenReturn(List.of(sampleAssignmentRow(10)));
            when(jdbc.queryForObject(anyString(), any(MapSqlParameterSource.class), eq(Integer.class)))
                    .thenReturn(2); // 2 replacements
            when(currentUserService.currentEmployeeId()).thenReturn(1);

            assertThatThrownBy(() -> assignmentService.deleteAssignment(10))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("replacement assignments exist");
        }
    }

    // ===================================================================
    @Nested
    @DisplayName("getRoomAssignments()")
    class GetRoomAssignmentsTests {

        @Test
        @DisplayName("returns meeting assignment rows matching the filters")
        void getRoomAssignments_withFilters() {
            Map<String, Object> row = new HashMap<>();
            row.put("MeetingAssignmentId", 1);
            row.put("RoomId", 5);
            row.put("Status", "RESERVED");
            row.put("StartUTC", "2026-07-01 09:00:00");
            row.put("EndUTC", "2026-07-01 10:00:00");

            when(jdbc.queryForList(anyString(), any(MapSqlParameterSource.class)))
                    .thenReturn(List.of(row));

            List<Map<String, Object>> result = assignmentService.getRoomAssignments(
                    5, null, "RESERVED",
                    "2026-07-01 00:00:00", "2026-07-31 23:59:59");

            assertThat(result).hasSize(1);
        }

        @Test
        @DisplayName("returns empty list when no room assignments match")
        void getRoomAssignments_empty() {
            when(jdbc.queryForList(anyString(), any(MapSqlParameterSource.class)))
                    .thenReturn(List.of());

            List<Map<String, Object>> result = assignmentService.getRoomAssignments(
                    999, null, null, null, null);

            assertThat(result).isEmpty();
        }
    }
}
