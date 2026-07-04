package com.buzzmeet.dto.response;

import java.util.Set;

public record EmployeeWithRoleResponse(
	Integer id,
	String firstName,
	String lastName,
	String title,
	String email,
	String city,
	String country,
	Set<String> roles
) {
}
