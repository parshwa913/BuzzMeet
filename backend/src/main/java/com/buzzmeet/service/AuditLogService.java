package com.buzzmeet.service;

import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import com.buzzmeet.security.ApplicationUser;

import jakarta.servlet.http.HttpServletRequest;

@Service
public class AuditLogService {

    private static final Logger log = LoggerFactory.getLogger(AuditLogService.class);

    private final NamedParameterJdbcTemplate jdbc;

    public AuditLogService(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Map<String, Object>> getAuditLogs(String entityType, Integer entityId,
            String employeeName, String role, String startDate, String endDate) {
        String sql = "SELECT a.LogId AS logId, a.EmployeeId AS employeeId, "
                + "CONCAT(e.first_name, ' ', e.last_name) AS employeeName, "
                + "a.Action AS action, a.EntityType AS entityType, a.EntityId AS entityId, "
                + "a.OldValues AS oldValues, a.NewValues AS newValues, "
                + "a.IPAddress AS ipAddress, a.CreatedAt AS createdAt, "
                + "r.RoleName AS roleName "
                + "FROM Audit_Logs a "
                + "LEFT JOIN Employee e ON a.EmployeeId = e.id "
                + "LEFT JOIN Employee_Roles er ON e.id = er.EmployeeId AND er.IsActive = 'Y' "
                + "LEFT JOIN Roles r ON er.RoleId = r.RoleId "
                + "WHERE 1=1";
        MapSqlParameterSource params = new MapSqlParameterSource();
        if (entityType != null && !entityType.isBlank()) {
            sql += " AND a.EntityType = :entityType";
            params.addValue("entityType", entityType);
        }
        if (entityId != null) {
            sql += " AND a.EntityId = :entityId";
            params.addValue("entityId", entityId);
        }
        if (employeeName != null && !employeeName.isBlank()) {
            sql += " AND CONCAT(e.first_name, ' ', e.last_name) LIKE :employeeName";
            params.addValue("employeeName", "%" + employeeName + "%");
        }
        if (role != null && !role.isBlank()) {
            sql += " AND r.RoleName = :role";
            params.addValue("role", role);
        }
        if (startDate != null && !startDate.isBlank()) {
            sql += " AND a.CreatedAt >= :startDate";
            params.addValue("startDate", startDate);
        }
        if (endDate != null && !endDate.isBlank()) {
            sql += " AND a.CreatedAt <= :endDate";
            params.addValue("endDate", endDate);
        }
        sql += " ORDER BY a.CreatedAt DESC";
        return jdbc.queryForList(sql, params);
    }

    public void logAction(String action, String entityType, Integer entityId,
            String oldValues, String newValues) {
        Integer employeeId = getCurrentEmployeeId();
        String ipAddress = getCurrentIpAddress();

        String sql = "INSERT INTO Audit_Logs (EmployeeId, Action, EntityType, EntityId, OldValues, NewValues, IPAddress, CreatedAt) "
                + "VALUES (:employeeId, :action, :entityType, :entityId, :oldValues, :newValues, :ipAddress, NOW())";
        MapSqlParameterSource params = new MapSqlParameterSource();
        params.addValue("employeeId", employeeId);
        params.addValue("action", action);
        params.addValue("entityType", entityType);
        params.addValue("entityId", entityId);
        params.addValue("oldValues", oldValues);
        params.addValue("newValues", newValues);
        params.addValue("ipAddress", ipAddress);
        try {
            jdbc.update(sql, params);
        } catch (Exception e) {
            log.error("Failed to write audit log: action={}, entityType={}, entityId={}", action, entityType, entityId, e);
        }
    }

    private Integer getCurrentEmployeeId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof ApplicationUser user) {
            return user.getEmployeeId();
        }
        return null;
    }

    private String getCurrentIpAddress() {
        try {
            ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attrs != null) {
                HttpServletRequest request = attrs.getRequest();
                String forwarded = request.getHeader("X-Forwarded-For");
                if (forwarded != null && !forwarded.isBlank()) {
                    return forwarded.split(",")[0].trim();
                }
                return request.getRemoteAddr();
            }
        } catch (Exception e) {
            log.debug("Could not resolve IP address", e);
        }
        return null;
    }
}
