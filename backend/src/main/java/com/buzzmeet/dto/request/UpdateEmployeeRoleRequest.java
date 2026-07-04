package com.buzzmeet.dto.request;

import jakarta.validation.constraints.NotNull;

public record UpdateEmployeeRoleRequest(
	@NotNull Integer roleId
) {
}
