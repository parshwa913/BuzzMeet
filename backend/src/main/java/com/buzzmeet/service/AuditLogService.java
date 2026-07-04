package com.buzzmeet.service;

import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class AuditLogService {

    private static final DateTimeFormatter DB_UTC_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private final NamedParameterJdbcTemplate jdbc;

    public AuditLogService(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Map<String, Object>> getAuditLogs(String entityType, Integer entityId) {
        String sql = "SELECT a.LogId AS AuditLogId, a.EmployeeId, a.Action, a.EntityType, a.EntityId, a.OldValues, a.NewValues, a.IPAddress, a.CreatedAt, "
                + "CONCAT(e.FirstName, ' ', e.LastName) AS EmployeeName, "
                + "assignmentRef.AssignmentId, assignmentRef.MeetingTitle, assignmentRef.StartUTC, assignmentRef.EndUTC, assignmentRef.SecondaryTimeZoneId, assignmentRef.OrganizerTimeZone, tz.ZoneName AS SecondaryTimeZoneName "
                + "FROM Audit_Logs a "
                + "LEFT JOIN Employee e ON e.id = a.EmployeeId "
                + "LEFT JOIN Assignments directAssignment ON UPPER(a.EntityType) = 'ASSIGNMENT' AND directAssignment.AssignmentId = a.EntityId "
                + "LEFT JOIN Meeting_Assignments roomAssignment ON UPPER(a.EntityType) = 'ROOM_ASSIGNMENT' AND roomAssignment.MeetingAssignmentId = a.EntityId "
                + "LEFT JOIN Video_Reservations videoReservation ON UPPER(a.EntityType) = 'VIDEO_RESERVATION' AND videoReservation.VideoReservationId = a.EntityId "
                + "LEFT JOIN Meeting_Assignments videoMeetingAssignment ON videoMeetingAssignment.MeetingAssignmentId = videoReservation.MeetingAssignmentId "
                + "LEFT JOIN Assignments assignmentRef ON assignmentRef.AssignmentId = COALESCE(directAssignment.AssignmentId, roomAssignment.AssignmentId, videoMeetingAssignment.AssignmentId) "
                + "LEFT JOIN Time_Zones tz ON tz.TimeZoneId = assignmentRef.SecondaryTimeZoneId "
                + "WHERE 1=1";
        MapSqlParameterSource params = new MapSqlParameterSource();
        if (entityType != null) {
            sql += " AND a.EntityType = :entityType";
            params.addValue("entityType", entityType);
        }
        if (entityId != null) {
            sql += " AND a.EntityId = :entityId";
            params.addValue("entityId", entityId);
        }
        sql += " ORDER BY a.CreatedAt DESC";
        return normalizeRows(jdbc.queryForList(sql, params));
    }

    private String toUtcIsoString(Object dbValue) {
        if (dbValue == null) return null;
        if (dbValue instanceof java.sql.Timestamp ts) {
            return ts.toLocalDateTime().atOffset(ZoneOffset.UTC).toInstant().toString();
        }
        if (dbValue instanceof LocalDateTime ldt) {
            return ldt.atOffset(ZoneOffset.UTC).toInstant().toString();
        }
        String s = dbValue.toString().trim();
        String stripped = s.contains(".") && s.indexOf(".") > 16 ? s.substring(0, s.lastIndexOf('.')) : s;
        try {
            LocalDateTime ldt = LocalDateTime.parse(stripped, DB_UTC_FORMAT);
            return ldt.atOffset(ZoneOffset.UTC).toInstant().toString();
        } catch (DateTimeParseException e) {
            return s;
        }
    }

    private Map<String, Object> normalizeRow(Map<String, Object> row) {
        if (row == null) return null;
        Map<String, Object> result = new HashMap<>(row);
        for (String col : new String[]{"StartUTC", "EndUTC", "CreatedAt"}) {
            if (result.containsKey(col)) {
                result.put(col, toUtcIsoString(result.get(col)));
            }
        }
        return result;
    }

    private List<Map<String, Object>> normalizeRows(List<Map<String, Object>> rows) {
        if (rows == null) return null;
        return rows.stream().map(this::normalizeRow).toList();
    }
}
