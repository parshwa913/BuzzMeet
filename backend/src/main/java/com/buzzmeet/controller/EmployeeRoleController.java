package com.buzzmeet.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.buzzmeet.dto.request.CreateEmployeeRequest;
import com.buzzmeet.dto.request.UpdateEmployeeRoleRequest;
import com.buzzmeet.dto.response.EmployeeLookupResponse;
import com.buzzmeet.dto.response.EmployeeWithRoleResponse;
import com.buzzmeet.dto.response.RoleResponse;
import com.buzzmeet.service.EmployeeRoleService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api")
public class EmployeeRoleController {

	private final EmployeeRoleService employeeRoleService;

	public EmployeeRoleController(EmployeeRoleService employeeRoleService) {
		this.employeeRoleService = employeeRoleService;
	}

	@GetMapping("/roles")
	@PreAuthorize("hasRole('ADMIN')")
	public ResponseEntity<List<RoleResponse>> getRoles() {
		return ResponseEntity.ok(employeeRoleService.getAllRoles());
	}

	@GetMapping("/employees/with-roles")
	@PreAuthorize("hasRole('ADMIN')")
	public ResponseEntity<List<EmployeeWithRoleResponse>> getEmployeesWithRoles() {
		return ResponseEntity.ok(employeeRoleService.getEmployeesWithRoles());
	}

	@PutMapping("/employees/{employeeId}/role")
	@PreAuthorize("hasRole('ADMIN')")
	public ResponseEntity<Void> updateEmployeeRole(
			@PathVariable Integer employeeId,
			@Valid @RequestBody UpdateEmployeeRoleRequest request) {
		employeeRoleService.updateEmployeeRole(employeeId, request.roleId());
		return ResponseEntity.noContent().build();
	}

	@PostMapping("/employees")
	@PreAuthorize("hasRole('ADMIN')")
	public ResponseEntity<EmployeeLookupResponse> createEmployee(
			@Valid @RequestBody CreateEmployeeRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED)
			.body(employeeRoleService.createEmployee(request));
	}
}
