package com.buzzmeet.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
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
@DisplayName("RoomService")
class RoomServiceTest {

    @Mock
    private NamedParameterJdbcTemplate jdbc;

    @Mock
    private AuditLogWriter auditLogWriter;

    @InjectMocks
    private RoomService roomService;

    // ------------------------------------------------------------------ helpers
    private Map<String, Object> sampleRoom(int roomId) {
        Map<String, Object> row = new HashMap<>();
        row.put("RoomId", roomId);
        row.put("RoomCode", "R-" + roomId);
        row.put("RoomName", "Room " + roomId);
        row.put("Capacity", 10);
        row.put("Floor", 1);
        row.put("IsVideoRoom", "N");
        row.put("Status", "ACTIVE");
        row.put("BuildingId", 5);
        row.put("buildingId", 5);
        row.put("roomTypeId", 2);
        row.put("dialInInfo", null);
        row.put("notes", null);
        return row;
    }

    // ===================================================================
    @Nested
    @DisplayName("getRoom()")
    class GetRoomTests {

        @Test
        @DisplayName("returns room map when room exists")
        void getRoom_found() {
            Map<String, Object> roomRow = sampleRoom(42);
            when(jdbc.queryForList(anyString(), any(MapSqlParameterSource.class)))
                    .thenReturn(List.of(roomRow));

            Map<String, Object> result = roomService.getRoom(42);

            assertThat(result).containsEntry("RoomId", 42);
            verify(jdbc).queryForList(anyString(), any(MapSqlParameterSource.class));
        }

        @Test
        @DisplayName("throws ResourceNotFoundException when room does not exist")
        void getRoom_notFound() {
            when(jdbc.queryForList(anyString(), any(MapSqlParameterSource.class)))
                    .thenReturn(List.of());

            assertThatThrownBy(() -> roomService.getRoom(99))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("Room not found: 99");
        }
    }

    // ===================================================================
    @Nested
    @DisplayName("getRooms()")
    class GetRoomsTests {

        @Test
        @DisplayName("returns all rooms when no filters applied")
        void getRooms_noFilters() {
            when(jdbc.queryForList(anyString(), any(MapSqlParameterSource.class)))
                    .thenReturn(List.of(sampleRoom(1), sampleRoom(2)));

            List<Map<String, Object>> result =
                    roomService.getRooms(null, null, null, null, null, null);

            assertThat(result).hasSize(2);
        }

        @Test
        @DisplayName("returns filtered rooms when all filters provided")
        void getRooms_withAllFilters() {
            when(jdbc.queryForList(anyString(), any(MapSqlParameterSource.class)))
                    .thenReturn(List.of(sampleRoom(1)));

            List<Map<String, Object>> result =
                    roomService.getRooms(1, 5, 2, 8, "ACTIVE", true);

            assertThat(result).hasSize(1);
            verify(jdbc).queryForList(anyString(), any(MapSqlParameterSource.class));
        }

        @Test
        @DisplayName("returns empty list when no rooms match")
        void getRooms_empty() {
            when(jdbc.queryForList(anyString(), any(MapSqlParameterSource.class)))
                    .thenReturn(List.of());

            List<Map<String, Object>> result =
                    roomService.getRooms(999, null, null, null, null, null);

            assertThat(result).isEmpty();
        }
    }

    // ===================================================================
    @Nested
    @DisplayName("createRoom()")
    class CreateRoomTests {

        @Test
        @DisplayName("inserts room record and writes audit log")
        void createRoom_success() {
            Map<String, Object> request = new HashMap<>();
            request.put("buildingId", 5);
            request.put("roomTypeId", 2);
            request.put("roomCode", "R-NEW");
            request.put("roomName", "New Room");
            request.put("capacity", 12);
            request.put("floor", 2);
            request.put("isVideoRoom", false);
            request.put("status", "ACTIVE");

            // first call: nextId(), second call: getRoom() inside createRoom()
            when(jdbc.queryForObject(anyString(), any(MapSqlParameterSource.class), eq(Integer.class)))
                    .thenReturn(100);
            when(jdbc.update(anyString(), any(MapSqlParameterSource.class))).thenReturn(1);
            when(jdbc.queryForList(anyString(), any(MapSqlParameterSource.class)))
                    .thenReturn(List.of(sampleRoom(100)));

            roomService.createRoom(request);

            verify(jdbc).update(anyString(), any(MapSqlParameterSource.class));
            verify(auditLogWriter).log(eq("ROOM_CREATE"), eq("ROOM"), eq(100), eq(null), any());
        }
    }

    // ===================================================================
    @Nested
    @DisplayName("updateRoom()")
    class UpdateRoomTests {

        @Test
        @DisplayName("merges request with existing data and updates record")
        void updateRoom_success() {
            Map<String, Object> existing = sampleRoom(42);
            Map<String, Object> request = Map.of("RoomName", "Updated Name");

            // first queryForList: getRoom() before update; second: getRoom() after update
            when(jdbc.queryForList(anyString(), any(MapSqlParameterSource.class)))
                    .thenReturn(List.of(existing), List.of(existing));
            when(jdbc.update(anyString(), any(MapSqlParameterSource.class))).thenReturn(1);

            roomService.updateRoom(42, request);

            verify(jdbc).update(anyString(), any(MapSqlParameterSource.class));
            verify(auditLogWriter).log(eq("ROOM_UPDATE"), eq("ROOM"), eq(42), any(), any());
        }

        @Test
        @DisplayName("throws ResourceNotFoundException when updating non-existing room")
        void updateRoom_notFound() {
            when(jdbc.queryForList(anyString(), any(MapSqlParameterSource.class)))
                    .thenReturn(List.of());

            assertThatThrownBy(() -> roomService.updateRoom(99, Map.of()))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("Room not found: 99");

            verify(jdbc, never()).update(anyString(), any(MapSqlParameterSource.class));
        }
    }

    // ===================================================================
    @Nested
    @DisplayName("deleteRoom()")
    class DeleteRoomTests {

        @Test
        @DisplayName("deletes room and writes audit log")
        void deleteRoom_success() {
            Map<String, Object> existing = sampleRoom(42);
            when(jdbc.queryForList(anyString(), any(MapSqlParameterSource.class)))
                    .thenReturn(List.of(existing));
            when(jdbc.update(anyString(), any(MapSqlParameterSource.class))).thenReturn(1);

            roomService.deleteRoom(42);

            verify(jdbc).update(anyString(), any(MapSqlParameterSource.class));
            verify(auditLogWriter).log(eq("ROOM_DELETE"), eq("ROOM"), eq(42), any(), eq(null));
        }

        @Test
        @DisplayName("throws ResourceNotFoundException when room to delete is not found on getRoom()")
        void deleteRoom_getRoom_notFound() {
            when(jdbc.queryForList(anyString(), any(MapSqlParameterSource.class)))
                    .thenReturn(List.of());

            assertThatThrownBy(() -> roomService.deleteRoom(99))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("Room not found");

            verify(auditLogWriter, never()).log(any(), any(), any(), any(), any());
        }
    }

    // ===================================================================
    @Nested
    @DisplayName("getRoomAvailability()")
    class GetRoomAvailabilityTests {

        @Test
        @DisplayName("returns bookings that overlap the requested window")
        void getRoomAvailability_hasOverlap() {
            Map<String, Object> booking = new HashMap<>();
            booking.put("MeetingAssignmentId", 1);
            booking.put("AssignmentId", 10);
            booking.put("Status", "RESERVED");

            when(jdbc.queryForList(anyString(), any(MapSqlParameterSource.class)))
                    .thenReturn(List.of(booking));

            List<Map<String, Object>> result =
                    roomService.getRoomAvailability(42, "2026-07-01 09:00:00", "2026-07-01 10:00:00");

            assertThat(result).hasSize(1);
            assertThat(result.get(0)).containsEntry("Status", "RESERVED");
        }

        @Test
        @DisplayName("returns empty list when no bookings overlap")
        void getRoomAvailability_noOverlap() {
            when(jdbc.queryForList(anyString(), any(MapSqlParameterSource.class)))
                    .thenReturn(List.of());

            List<Map<String, Object>> result =
                    roomService.getRoomAvailability(42, "2026-07-01 09:00:00", "2026-07-01 10:00:00");

            assertThat(result).isEmpty();
        }
    }
}
