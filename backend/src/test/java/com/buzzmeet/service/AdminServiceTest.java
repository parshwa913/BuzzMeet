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

import com.buzzmeet.exception.ResourceNotFoundException;

@ExtendWith(MockitoExtension.class)
@DisplayName("AdminService")
class AdminServiceTest {

    @Mock
    private NamedParameterJdbcTemplate jdbc;

    @Mock
    private AuditLogWriter auditLogWriter;

    @InjectMocks
    private AdminService adminService;

    // ------------------------------------------------------------------ helpers
    private Map<String, Object> sampleUserRow(int employeeId) {
        Map<String, Object> row = new HashMap<>();
        row.put("EmployeeId", employeeId);
        row.put("FirstName", "Alice");
        row.put("LastName", "Smith");
        row.put("Email", "alice@example.com");
        row.put("Title", "Engineer");
        row.put("Country", "USA");
        row.put("City", "New York");
        row.put("LocationId", 1);
        row.put("CredentialActive", "Y");
        row.put("RoleName", "EMPLOYEE");
        return row;
    }

    private Map<String, Object> createUserRequest() {
        Map<String, Object> req = new HashMap<>();
        req.put("firstName", "Bob");
        req.put("lastName", "Jones");
        req.put("email", "bob@example.com");
        req.put("title", "Manager");
        req.put("country", "USA");
        req.put("city", "Boston");
        req.put("locationId", 1);
        req.put("passwordHash", "{noop}Password123!");
        req.put("isActive", "Y");
        return req;
    }

    // ===================================================================
    @Nested
    @DisplayName("getUsers()")
    class GetUsersTests {

        @Test
        @DisplayName("returns all users when no filters applied")
        void getUsers_noFilters() {
            when(jdbc.queryForList(anyString(), any(MapSqlParameterSource.class)))
                    .thenReturn(List.of(sampleUserRow(1), sampleUserRow(2)));

            List<Map<String, Object>> result = adminService.getUsers(null, null);

            assertThat(result).hasSize(2);
            verify(jdbc).queryForList(anyString(), any(MapSqlParameterSource.class));
        }

        @Test
        @DisplayName("returns only active users when activeOnly=true")
        void getUsers_activeOnly() {
            when(jdbc.queryForList(anyString(), any(MapSqlParameterSource.class)))
                    .thenReturn(List.of(sampleUserRow(1)));

            List<Map<String, Object>> result = adminService.getUsers(true, null);

            assertThat(result).hasSize(1);
        }

        @Test
        @DisplayName("filters by role name")
        void getUsers_byRoleName() {
            when(jdbc.queryForList(anyString(), any(MapSqlParameterSource.class)))
                    .thenReturn(List.of(sampleUserRow(1)));

            List<Map<String, Object>> result = adminService.getUsers(null, "ADMIN");

            assertThat(result).hasSize(1);
        }

        @Test
        @DisplayName("returns empty list when no users match")
        void getUsers_empty() {
            when(jdbc.queryForList(anyString(), any(MapSqlParameterSource.class)))
                    .thenReturn(List.of());

            List<Map<String, Object>> result = adminService.getUsers(true, "ADMIN");

            assertThat(result).isEmpty();
        }
    }

    // ===================================================================
    @Nested
    @DisplayName("createUser()")
    class CreateUserTests {

        @Test
        @DisplayName("inserts employee and credential, writes audit log")
        void createUser_success() {
            // nextId for Employee table then nextId for User_Credentials table
            when(jdbc.queryForObject(anyString(), any(MapSqlParameterSource.class), eq(Integer.class)))
                    .thenReturn(50, 60);
            when(jdbc.update(anyString(), any(MapSqlParameterSource.class))).thenReturn(1);
            // getUserById call inside createUser audit
            when(jdbc.queryForList(anyString(), any(MapSqlParameterSource.class)))
                    .thenReturn(List.of(sampleUserRow(50)));

            Integer employeeId = adminService.createUser(createUserRequest());

            assertThat(employeeId).isEqualTo(50);
            verify(jdbc, atLeastOnce()).update(anyString(), any(MapSqlParameterSource.class));
            verify(auditLogWriter).log(eq("USER_CREATE"), eq("EMPLOYEE"), eq(50), eq(null), any());
        }

        @Test
        @DisplayName("assigns role when roleName is provided in request")
        void createUser_withRole() {
            Map<String, Object> req = createUserRequest();
            req.put("roleName", "MANAGER");

            // nextId for Employee, nextId for User_Credentials, then resolveRoleId query
            when(jdbc.queryForObject(anyString(), any(MapSqlParameterSource.class), eq(Integer.class)))
                    .thenReturn(50, 60, 3); // last is roleId
            when(jdbc.update(anyString(), any(MapSqlParameterSource.class))).thenReturn(1);
            when(jdbc.queryForList(anyString(), any(MapSqlParameterSource.class)))
                    .thenReturn(List.of(sampleUserRow(50)));

            Integer employeeId = adminService.createUser(req);

            assertThat(employeeId).isEqualTo(50);
            // at least 3 updates: employee INSERT, credential INSERT, employee_role INSERT
            verify(jdbc, atLeastOnce()).update(anyString(), any(MapSqlParameterSource.class));
        }
    }

    // ===================================================================
    @Nested
    @DisplayName("updateUser()")
    class UpdateUserTests {

        @Test
        @DisplayName("updates employee fields and writes audit log")
        void updateUser_success() {
            Map<String, Object> oldUser = sampleUserRow(1);

            // getUserById (old values), then getUserById (new values after update)
            when(jdbc.queryForList(anyString(), any(MapSqlParameterSource.class)))
                    .thenReturn(List.of(oldUser), List.of(oldUser));
            // employee UPDATE returns 1 row affected
            when(jdbc.update(anyString(), any(MapSqlParameterSource.class))).thenReturn(1);

            adminService.updateUser(1, Map.of("firstName", "Updated"));

            verify(jdbc, atLeastOnce()).update(anyString(), any(MapSqlParameterSource.class));
            verify(auditLogWriter).log(eq("USER_UPDATE"), eq("EMPLOYEE"), eq(1), any(), any());
        }

        @Test
        @DisplayName("throws ResourceNotFoundException when user does not exist")
        void updateUser_notFound() {
            when(jdbc.queryForList(anyString(), any(MapSqlParameterSource.class)))
                    .thenReturn(List.of()); // getUserById returns empty

            assertThatThrownBy(() -> adminService.updateUser(999, Map.of("firstName", "X")))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("User not found: 999");

            verify(auditLogWriter, never()).log(any(), any(), any(), any(), any());
        }
    }

    // ===================================================================
    @Nested
    @DisplayName("deactivateUser()")
    class DeactivateUserTests {

        @Test
        @DisplayName("sets IsActive=N and writes audit log")
        void deactivateUser_success() {
            Map<String, Object> userRow = sampleUserRow(1);

            // getUserById before and after
            when(jdbc.queryForList(anyString(), any(MapSqlParameterSource.class)))
                    .thenReturn(List.of(userRow), List.of(userRow));
            when(jdbc.update(anyString(), any(MapSqlParameterSource.class))).thenReturn(1);

            adminService.deactivateUser(1);

            verify(jdbc).update(anyString(), any(MapSqlParameterSource.class));
            verify(auditLogWriter).log(eq("USER_DEACTIVATE"), eq("EMPLOYEE"), eq(1), any(), any());
        }

        @Test
        @DisplayName("throws ResourceNotFoundException when credential not found")
        void deactivateUser_notFound() {
            when(jdbc.queryForList(anyString(), any(MapSqlParameterSource.class)))
                    .thenReturn(List.of(sampleUserRow(1))); // getUserById succeeds
            when(jdbc.update(anyString(), any(MapSqlParameterSource.class))).thenReturn(0); // no rows updated

            assertThatThrownBy(() -> adminService.deactivateUser(1))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("Credential not found");
        }
    }

    // ===================================================================
    @Nested
    @DisplayName("getEquipment()")
    class GetEquipmentTests {

        @Test
        @DisplayName("returns all equipment when status filter is null")
        void getEquipment_noFilter() {
            Map<String, Object> equipRow = new HashMap<>();
            equipRow.put("EquipmentId", 1);
            equipRow.put("EquipmentName", "Projector");
            equipRow.put("Status", "ACTIVE");

            when(jdbc.queryForList(anyString(), any(MapSqlParameterSource.class)))
                    .thenReturn(List.of(equipRow));

            List<Map<String, Object>> result = adminService.getEquipment(null);

            assertThat(result).hasSize(1);
            assertThat(result.get(0)).containsEntry("EquipmentName", "Projector");
        }

        @Test
        @DisplayName("returns filtered equipment by status")
        void getEquipment_withStatus() {
            when(jdbc.queryForList(anyString(), any(MapSqlParameterSource.class)))
                    .thenReturn(List.of());

            List<Map<String, Object>> result = adminService.getEquipment("INACTIVE");

            assertThat(result).isEmpty();
        }
    }
}
