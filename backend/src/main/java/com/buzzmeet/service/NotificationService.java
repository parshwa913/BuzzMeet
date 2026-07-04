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
public class NotificationService {

    private static final DateTimeFormatter DB_UTC_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private final NamedParameterJdbcTemplate jdbc;

    public NotificationService(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Map<String, Object>> getNotifications(Integer employeeId) {
        String sql = "SELECT n.*, a.MeetingTitle, a.StartUTC, a.EndUTC, a.SecondaryTimeZoneId, a.OrganizerTimeZone, tz.ZoneName AS SecondaryTimeZoneName "
                + "FROM Notifications n "
                + "LEFT JOIN Assignments a ON a.AssignmentId = n.AssignmentId "
            + "LEFT JOIN Time_Zones tz ON tz.TimeZoneId = a.SecondaryTimeZoneId "
                + "WHERE 1=1";
        MapSqlParameterSource params = new MapSqlParameterSource();
        if (employeeId != null) {
            sql += " AND n.EmployeeId = :employeeId";
            params.addValue("employeeId", employeeId);
        }
        sql += " ORDER BY n.SentAt DESC";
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
        for (String col : new String[]{"StartUTC", "EndUTC", "SentAt", "CreatedAt"}) {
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
