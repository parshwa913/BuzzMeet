package com.buzzmeet.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateEmployeeRequest(
	@NotBlank @Size(max = 50) String firstName,
	@NotBlank @Size(max = 50) String lastName,
	@NotBlank @Email @Size(max = 50) String email,
	@Size(max = 11) String title,
	@NotBlank @Size(min = 8, max = 100) String password,
	@NotNull Integer locationId,
	@NotNull Integer roleId
) {
}
