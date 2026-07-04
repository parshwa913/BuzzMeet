package com.buzzmeet.dto.response;

public record EmployeeAvailabilityResponse(
	Integer id,
	String firstName,
	String lastName,
	String title,
	String email,
	String country,
	String city,
	Integer locationId,
	String availabilityStatus
) {
}
