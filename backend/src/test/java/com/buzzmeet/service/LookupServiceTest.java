package com.buzzmeet.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

import com.buzzmeet.dto.response.BuildingResponse;
import com.buzzmeet.dto.response.EmployeeLookupResponse;
import com.buzzmeet.dto.response.LocationResponse;
import com.buzzmeet.dto.response.RoomTypeResponse;
import com.buzzmeet.dto.response.TimeZoneResponse;
import com.buzzmeet.model.Building;
import com.buzzmeet.model.Employee;
import com.buzzmeet.model.Location;
import com.buzzmeet.model.RoomType;
import com.buzzmeet.model.TimeZoneInfo;
import com.buzzmeet.repository.BuildingRepository;
import com.buzzmeet.repository.EmployeeRepository;
import com.buzzmeet.repository.LocationRepository;
import com.buzzmeet.repository.RoomTypeRepository;
import com.buzzmeet.repository.TimeZoneInfoRepository;

@ExtendWith(MockitoExtension.class)
@DisplayName("LookupService")
class LookupServiceTest {

    @Mock private LocationRepository locationRepository;
    @Mock private BuildingRepository buildingRepository;
    @Mock private RoomTypeRepository roomTypeRepository;
    @Mock private TimeZoneInfoRepository timeZoneInfoRepository;
    @Mock private EmployeeRepository employeeRepository;
    @Mock private NamedParameterJdbcTemplate jdbc;

    @InjectMocks
    private LookupService lookupService;

    // ------------------------------------------------------------------ helpers
    private Location buildLocation(int id, String city, String country) {
        Location loc = new Location();
        loc.setId(id);
        loc.setCity(city);
        loc.setCountry(country);
        loc.setPhone("+1-555-0000");
        loc.setStreet("123 Main St");
        return loc;
    }

    private Building buildBuilding(int id, Location location, String name) {
        Building b = new Building();
        b.setBuildingId(id);
        b.setLocation(location);
        b.setBuildingName(name);
        b.setAddressLine1("1 Corp Ave");
        b.setStatus("ACTIVE");
        return b;
    }

    private RoomType buildRoomType(int id, String typeName) {
        RoomType rt = new RoomType();
        rt.setRoomTypeId(id);
        rt.setTypeName(typeName);
        rt.setDescription("A room type");
        rt.setIsBookable("Y");
        rt.setIsVideoEnabled("N");
        rt.setRequiresApproval("N");
        return rt;
    }

    private TimeZoneInfo buildTimeZone(int id, String zoneName) {
        TimeZoneInfo tz = new TimeZoneInfo();
        tz.setTimeZoneId(id);
        tz.setZoneName(zoneName);
        tz.setGmtOffsetMinutes(-300);
        tz.setIsDstSupported("Y");
        tz.setIsActive("Y");
        return tz;
    }

    private Employee buildEmployee(int id, Location location) {
        Employee e = new Employee();
        e.setId(id);
        e.setFirstName("Alice");
        e.setLastName("Smith");
        e.setTitle("Engineer");
        e.setEmail("alice@example.com");
        e.setCountry("USA");
        e.setCity("New York");
        e.setLocation(location);
        return e;
    }

    // ===================================================================
    @Nested
    @DisplayName("getLocations()")
    class GetLocationsTests {

        @Test
        @DisplayName("returns mapped LocationResponse list for all locations")
        void getLocations_returnsAll() {
            Location loc1 = buildLocation(1, "New York", "USA");
            Location loc2 = buildLocation(2, "London", "UK");
            when(locationRepository.findAll()).thenReturn(List.of(loc1, loc2));

            List<LocationResponse> result = lookupService.getLocations();

            assertThat(result).hasSize(2);
            assertThat(result.get(0).id()).isEqualTo(1);
            assertThat(result.get(0).city()).isEqualTo("New York");
            assertThat(result.get(1).id()).isEqualTo(2);
            assertThat(result.get(1).city()).isEqualTo("London");
            verify(locationRepository).findAll();
        }

        @Test
        @DisplayName("returns empty list when no locations exist")
        void getLocations_empty() {
            when(locationRepository.findAll()).thenReturn(List.of());

            List<LocationResponse> result = lookupService.getLocations();

            assertThat(result).isEmpty();
        }
    }

    // ===================================================================
    @Nested
    @DisplayName("getBuildings()")
    class GetBuildingsTests {

        @Test
        @DisplayName("returns all buildings when locationId is null")
        void getBuildings_noFilter() {
            Location loc = buildLocation(1, "New York", "USA");
            Building b1 = buildBuilding(10, loc, "HQ Tower");
            Building b2 = buildBuilding(11, loc, "West Wing");
            when(buildingRepository.findAllByOrderByBuildingNameAsc()).thenReturn(List.of(b1, b2));

            List<BuildingResponse> result = lookupService.getBuildings(null);

            assertThat(result).hasSize(2);
            assertThat(result.get(0).buildingId()).isEqualTo(10);
            verify(buildingRepository).findAllByOrderByBuildingNameAsc();
        }

        @Test
        @DisplayName("filters buildings by locationId when provided")
        void getBuildings_withLocationId() {
            Location loc = buildLocation(1, "New York", "USA");
            Building b = buildBuilding(10, loc, "HQ Tower");
            when(buildingRepository.findByLocationIdOrderByBuildingNameAsc(1)).thenReturn(List.of(b));

            List<BuildingResponse> result = lookupService.getBuildings(1);

            assertThat(result).hasSize(1);
            assertThat(result.get(0).locationId()).isEqualTo(1);
            assertThat(result.get(0).locationCity()).isEqualTo("New York");
            verify(buildingRepository).findByLocationIdOrderByBuildingNameAsc(1);
        }
    }

    // ===================================================================
    @Nested
    @DisplayName("getRoomTypes()")
    class GetRoomTypesTests {

        @Test
        @DisplayName("returns mapped RoomTypeResponse list")
        void getRoomTypes_success() {
            RoomType rt = buildRoomType(5, "Conference");
            when(roomTypeRepository.findAllByOrderByTypeNameAsc()).thenReturn(List.of(rt));

            List<RoomTypeResponse> result = lookupService.getRoomTypes();

            assertThat(result).hasSize(1);
            assertThat(result.get(0).roomTypeId()).isEqualTo(5);
            assertThat(result.get(0).typeName()).isEqualTo("Conference");
            verify(roomTypeRepository).findAllByOrderByTypeNameAsc();
        }

        @Test
        @DisplayName("returns empty list when no room types exist")
        void getRoomTypes_empty() {
            when(roomTypeRepository.findAllByOrderByTypeNameAsc()).thenReturn(List.of());

            List<RoomTypeResponse> result = lookupService.getRoomTypes();

            assertThat(result).isEmpty();
        }
    }

    // ===================================================================
    @Nested
    @DisplayName("getTimeZones()")
    class GetTimeZonesTests {

        @Test
        @DisplayName("returns mapped TimeZoneResponse list")
        void getTimeZones_success() {
            TimeZoneInfo tz = buildTimeZone(1, "America/New_York");
            when(timeZoneInfoRepository.findAllByOrderByZoneNameAsc()).thenReturn(List.of(tz));

            List<TimeZoneResponse> result = lookupService.getTimeZones();

            assertThat(result).hasSize(1);
            assertThat(result.get(0).timeZoneId()).isEqualTo(1);
            assertThat(result.get(0).zoneName()).isEqualTo("America/New_York");
            assertThat(result.get(0).gmtOffsetMinutes()).isEqualTo(-300);
            verify(timeZoneInfoRepository).findAllByOrderByZoneNameAsc();
        }
    }

    // ===================================================================
    @Nested
    @DisplayName("getEmployees()")
    class GetEmployeesTests {

        @Test
        @DisplayName("returns all employees when no filters provided")
        void getEmployees_noFilters() {
            Location loc = buildLocation(1, "New York", "USA");
            Employee e = buildEmployee(100, loc);
            when(employeeRepository.findAllByOrderByFirstNameAscLastNameAsc()).thenReturn(List.of(e));

            List<EmployeeLookupResponse> result = lookupService.getEmployees(null, null);

            assertThat(result).hasSize(1);
            assertThat(result.get(0).id()).isEqualTo(100);
            assertThat(result.get(0).email()).isEqualTo("alice@example.com");
            verify(employeeRepository).findAllByOrderByFirstNameAscLastNameAsc();
        }

        @Test
        @DisplayName("filters by locationId only")
        void getEmployees_byLocationId() {
            Location loc = buildLocation(1, "New York", "USA");
            Employee e = buildEmployee(100, loc);
            when(employeeRepository.findByLocationIdOrderByFirstNameAscLastNameAsc(1)).thenReturn(List.of(e));

            List<EmployeeLookupResponse> result = lookupService.getEmployees(1, null);

            assertThat(result).hasSize(1);
            assertThat(result.get(0).locationId()).isEqualTo(1);
            verify(employeeRepository).findByLocationIdOrderByFirstNameAscLastNameAsc(1);
        }

        @Test
        @DisplayName("filters by name only")
        void getEmployees_byName() {
            Location loc = buildLocation(1, "New York", "USA");
            Employee e = buildEmployee(100, loc);
            when(employeeRepository.findByNameContainingIgnoreCase("alice")).thenReturn(List.of(e));

            List<EmployeeLookupResponse> result = lookupService.getEmployees(null, "alice");

            assertThat(result).hasSize(1);
            verify(employeeRepository).findByNameContainingIgnoreCase("alice");
        }

        @Test
        @DisplayName("filters by both locationId and name")
        void getEmployees_byLocationAndName() {
            Location loc = buildLocation(1, "New York", "USA");
            Employee e = buildEmployee(100, loc);
            when(employeeRepository.findByLocationIdAndNameContainingIgnoreCase(1, "alice"))
                    .thenReturn(List.of(e));

            List<EmployeeLookupResponse> result = lookupService.getEmployees(1, "alice");

            assertThat(result).hasSize(1);
            verify(employeeRepository).findByLocationIdAndNameContainingIgnoreCase(1, "alice");
        }
    }
}
