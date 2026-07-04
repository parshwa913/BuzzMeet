package com.buzzmeet.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.security.crypto.password.PasswordEncoder;

import com.buzzmeet.dto.request.CreateEmployeeRequest;
import com.buzzmeet.dto.response.EmployeeLookupResponse;
import com.buzzmeet.dto.response.EmployeeWithRoleResponse;
import com.buzzmeet.dto.response.RoleResponse;
import com.buzzmeet.model.Employee;
import com.buzzmeet.model.EmployeeRole;
import com.buzzmeet.model.EmployeeRoleId;
import com.buzzmeet.model.Location;
import com.buzzmeet.model.Role;
import com.buzzmeet.model.UserCredential;
import com.buzzmeet.repository.EmployeeRepository;
import com.buzzmeet.repository.EmployeeRoleRepository;
import com.buzzmeet.repository.LocationRepository;
import com.buzzmeet.repository.RoleRepository;
import com.buzzmeet.repository.UserCredentialRepository;

@Service
public class EmployeeRoleService {

	private final EmployeeRepository employeeRepository;
	private final RoleRepository roleRepository;
	private final EmployeeRoleRepository employeeRoleRepository;
	private final LocationRepository locationRepository;
	private final UserCredentialRepository userCredentialRepository;
	private final PasswordEncoder passwordEncoder;

	public EmployeeRoleService(EmployeeRepository employeeRepository,
			RoleRepository roleRepository,
			EmployeeRoleRepository employeeRoleRepository,
			LocationRepository locationRepository,
			UserCredentialRepository userCredentialRepository,
			PasswordEncoder passwordEncoder) {
		this.employeeRepository = employeeRepository;
		this.roleRepository = roleRepository;
		this.employeeRoleRepository = employeeRoleRepository;
		this.locationRepository = locationRepository;
		this.userCredentialRepository = userCredentialRepository;
		this.passwordEncoder = passwordEncoder;
	}

	@Transactional(readOnly = true)
	public List<RoleResponse> getAllRoles() {
		return roleRepository.findAll().stream()
			.map(r -> new RoleResponse(r.getRoleId(), r.getRoleName(), r.getDescription()))
			.toList();
	}

	@Transactional(readOnly = true)
	public List<EmployeeWithRoleResponse> getEmployeesWithRoles() {
		List<Employee> employees = employeeRepository.findAllWithRolesByOrderByFirstNameAscLastNameAsc();
		return employees.stream().map(emp -> {
			Set<String> roles = emp.getEmployeeRoles().stream()
				.filter(er -> "Y".equalsIgnoreCase(er.getIsActive()))
				.map(er -> er.getRole().getRoleName())
				.collect(Collectors.toSet());
			return new EmployeeWithRoleResponse(
				emp.getId(), emp.getFirstName(), emp.getLastName(),
				emp.getTitle(), emp.getEmail(),
				emp.getCity(), emp.getCountry(), roles);
		}).toList();
	}

	@Transactional
	public void updateEmployeeRole(Integer employeeId, Integer roleId) {
		Employee employee = employeeRepository.findById(employeeId)
			.orElseThrow(() -> new IllegalArgumentException("Employee not found: " + employeeId));
		Role role = roleRepository.findById(roleId)
			.orElseThrow(() -> new IllegalArgumentException("Role not found: " + roleId));

		// Deactivate all current roles
		List<EmployeeRole> existing = employeeRoleRepository.findByIdEmployeeId(employeeId);
		for (EmployeeRole er : existing) {
			er.setIsActive("N");
		}
		employeeRoleRepository.saveAll(existing);

		// Check if this role assignment already exists
		EmployeeRoleId newId = new EmployeeRoleId();
		newId.setEmployeeId(employeeId);
		newId.setRoleId(roleId);

		EmployeeRole assignment = employeeRoleRepository.findById(newId).orElse(null);
		if (assignment != null) {
			assignment.setIsActive("Y");
			assignment.setAssignedAt(LocalDateTime.now());
		} else {
			assignment = new EmployeeRole();
			assignment.setId(newId);
			assignment.setEmployee(employee);
			assignment.setRole(role);
			assignment.setAssignedAt(LocalDateTime.now());
			assignment.setIsActive("Y");
		}
		employeeRoleRepository.save(assignment);
	}

	@Transactional
	public EmployeeLookupResponse createEmployee(CreateEmployeeRequest request) {
		// Check email uniqueness
		if (employeeRepository.findByEmailIgnoreCase(request.email()).isPresent()) {
			throw new IllegalArgumentException("An employee with this email already exists");
		}

		Location location = locationRepository.findById(request.locationId())
			.orElseThrow(() -> new IllegalArgumentException("Location not found: " + request.locationId()));
		Role role = roleRepository.findById(request.roleId())
			.orElseThrow(() -> new IllegalArgumentException("Role not found: " + request.roleId()));

		// Determine next IDs
		Integer nextEmployeeId = employeeRepository.findAll().stream()
			.map(Employee::getId).max(Integer::compareTo).orElse(0) + 1;
		Integer nextCredentialId = userCredentialRepository.findAll().stream()
			.map(UserCredential::getCredentialId).max(Integer::compareTo).orElse(0) + 1;

		// Create Employee
		Employee employee = new Employee();
		employee.setId(nextEmployeeId);
		employee.setFirstName(request.firstName());
		employee.setLastName(request.lastName());
		employee.setEmail(request.email());
		employee.setTitle(request.title());
		employee.setCountry(location.getCountry());
		employee.setCity(location.getCity());
		employee.setLocation(location);
		employeeRepository.save(employee);

		// Create UserCredential
		UserCredential credential = new UserCredential();
		credential.setCredentialId(nextCredentialId);
		credential.setEmployee(employee);
		credential.setPasswordHash(passwordEncoder.encode(request.password()));
		credential.setIsActive("Y");
		credential.setFailedLoginAttempts(0);
		credential.setCreatedAt(LocalDateTime.now());
		credential.setUpdatedAt(LocalDateTime.now());
		userCredentialRepository.save(credential);

		// Create EmployeeRole
		EmployeeRoleId roleId = new EmployeeRoleId();
		roleId.setEmployeeId(nextEmployeeId);
		roleId.setRoleId(request.roleId());

		EmployeeRole employeeRole = new EmployeeRole();
		employeeRole.setId(roleId);
		employeeRole.setEmployee(employee);
		employeeRole.setRole(role);
		employeeRole.setAssignedAt(LocalDateTime.now());
		employeeRole.setIsActive("Y");
		employeeRoleRepository.save(employeeRole);

		return new EmployeeLookupResponse(
			employee.getId(), employee.getFirstName(), employee.getLastName(),
			employee.getTitle(), employee.getEmail(),
			employee.getCountry(), employee.getCity(),
			location.getId());
	}
}
