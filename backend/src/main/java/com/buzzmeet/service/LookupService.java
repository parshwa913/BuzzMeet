package com.buzzmeet.service;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.buzzmeet.dto.response.BuildingResponse;
import com.buzzmeet.dto.response.EmployeeAvailabilityResponse;
import com.buzzmeet.dto.response.EmployeeLookupResponse;
import com.buzzmeet.dto.response.LocationResponse;
import com.buzzmeet.dto.response.RoomTypeResponse;
import com.buzzmeet.dto.response.TimeZoneResponse;
import com.buzzmeet.repository.BuildingRepository;
import com.buzzmeet.repository.EmployeeRepository;
import com.buzzmeet.repository.LocationRepository;
import com.buzzmeet.repository.RoomTypeRepository;
import com.buzzmeet.repository.TimeZoneInfoRepository;

@Service
public class LookupService {

	private final LocationRepository locationRepository;
	private final BuildingRepository buildingRepository;
	private final RoomTypeRepository roomTypeRepository;
	private final TimeZoneInfoRepository timeZoneInfoRepository;
	private final EmployeeRepository employeeRepository;
	private final NamedParameterJdbcTemplate jdbc;

	public LookupService(LocationRepository locationRepository,
			BuildingRepository buildingRepository,
			RoomTypeRepository roomTypeRepository,
			TimeZoneInfoRepository timeZoneInfoRepository,
			EmployeeRepository employeeRepository,
			NamedParameterJdbcTemplate jdbc) {
		this.locationRepository = locationRepository;
		this.buildingRepository = buildingRepository;
		this.roomTypeRepository = roomTypeRepository;
		this.timeZoneInfoRepository = timeZoneInfoRepository;
		this.employeeRepository = employeeRepository;
		this.jdbc = jdbc;
	}

	@Transactional(readOnly = true)
	public List<LocationResponse> getLocations() {
		return locationRepository.findAll().stream()
			.map(location -> new LocationResponse(
				location.getId(),
				location.getPhone(),
				location.getStreet(),
				location.getCountry(),
				location.getCity()))
			.toList();
	}

	@Transactional(readOnly = true)
	public List<BuildingResponse> getBuildings(Integer locationId) {
		return (locationId == null ? buildingRepository.findAllByOrderByBuildingNameAsc()
			: buildingRepository.findByLocationIdOrderByBuildingNameAsc(locationId))
			.stream()
			.map(building -> new BuildingResponse(
				building.getBuildingId(),
				building.getLocation().getId(),
				building.getLocation().getCity(),
				building.getBuildingName(),
				building.getAddressLine1(),
				building.getAddressLine2(),
				building.getStatus()))
			.toList();
	}

	@Transactional(readOnly = true)
	public List<RoomTypeResponse> getRoomTypes() {
		return roomTypeRepository.findAllByOrderByTypeNameAsc().stream()
			.map(roomType -> new RoomTypeResponse(
				roomType.getRoomTypeId(),
				roomType.getTypeName(),
				roomType.getDescription(),
				roomType.getIsBookable(),
				roomType.getIsVideoEnabled(),
				roomType.getRequiresApproval()))
			.toList();
	}

	@Transactional(readOnly = true)
	public List<TimeZoneResponse> getTimeZones() {
		return timeZoneInfoRepository.findAllByOrderByZoneNameAsc().stream()
			.map(timeZone -> new TimeZoneResponse(
				timeZone.getTimeZoneId(),
				timeZone.getZoneName(),
				timeZone.getGmtOffsetMinutes(),
				timeZone.getIsDstSupported(),
				timeZone.getIsActive()))
			.toList();
	}

	@Transactional(readOnly = true)
	public List<EmployeeLookupResponse> getEmployees(Integer locationId, String name) {
		return fetchEmployees(locationId, name).stream()
			.map(employee -> new EmployeeLookupResponse(
				employee.getId(),
				employee.getFirstName(),
				employee.getLastName(),
				employee.getTitle(),
				employee.getEmail(),
				employee.getCountry(),
				employee.getCity(),
				employee.getLocation().getId()))
			.toList();
	}

	private List<com.buzzmeet.model.Employee> fetchEmployees(Integer locationId, String name) {
		if (locationId != null && name != null && !name.isBlank()) {
			return employeeRepository.findByLocationIdAndNameContainingIgnoreCase(locationId, name);
		}
		if (locationId != null) {
			return employeeRepository.findByLocationIdOrderByFirstNameAscLastNameAsc(locationId);
		}
		if (name != null && !name.isBlank()) {
			return employeeRepository.findByNameContainingIgnoreCase(name);
		}
		return employeeRepository.findAllByOrderByFirstNameAscLastNameAsc();
	}

	@Transactional(readOnly = true)
	public List<EmployeeAvailabilityResponse> getEmployeesAvailability(String startUtc, String endUtc) {
		// Find all employee IDs that have an overlapping active meeting in the given time range.
		// Include both participants AND organizers so all people in the same call are marked busy.
		String busySql = "SELECT DISTINCT mp.EmployeeId FROM Meeting_Participants mp "
				+ "JOIN Assignments a ON a.AssignmentId = mp.AssignmentId "
				+ "WHERE a.Status NOT IN ('CANCELLED', 'OVERRIDDEN') "
				+ "AND a.StartUTC < :endUtc AND a.EndUTC > :startUtc "
				+ "UNION "
				+ "SELECT DISTINCT a.OrganizerId FROM Assignments a "
				+ "WHERE a.Status NOT IN ('CANCELLED', 'OVERRIDDEN') "
				+ "AND a.StartUTC < :endUtc AND a.EndUTC > :startUtc";
		MapSqlParameterSource params = new MapSqlParameterSource();
		params.addValue("startUtc", startUtc);
		params.addValue("endUtc", endUtc);
		List<Map<String, Object>> busyRows = jdbc.queryForList(busySql, params);
		Set<Object> busyEmployeeIds = new java.util.HashSet<>();
		for (Map<String, Object> row : busyRows) {
			busyEmployeeIds.add(row.get("EmployeeId"));
		}

		return employeeRepository.findAllByOrderByFirstNameAscLastNameAsc().stream()
			.map(employee -> {
				String status = busyEmployeeIds.contains(employee.getId()) ? "IN_A_CALL" : "AVAILABLE";
				return new EmployeeAvailabilityResponse(
					employee.getId(),
					employee.getFirstName(),
					employee.getLastName(),
					employee.getTitle(),
					employee.getEmail(),
					employee.getCountry(),
					employee.getCity(),
					employee.getLocation().getId(),
					status);
			})
			.toList();
	}
}