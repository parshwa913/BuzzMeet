package com.buzzmeet.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.buzzmeet.model.Employee;

public interface EmployeeRepository extends JpaRepository<Employee, Integer> {

	@EntityGraph(attributePaths = { "location", "employeeRoles", "employeeRoles.role" })
	Optional<Employee> findByEmailIgnoreCase(String email);

	@EntityGraph(attributePaths = { "location" })
	List<Employee> findByLocationIdOrderByFirstNameAscLastNameAsc(Integer locationId);

	@EntityGraph(attributePaths = { "location" })
	List<Employee> findByTitleIgnoreCaseOrderByFirstNameAscLastNameAsc(String title);

	@EntityGraph(attributePaths = { "location" })
	List<Employee> findByLocationIdAndTitleIgnoreCaseOrderByFirstNameAscLastNameAsc(Integer locationId, String title);

	@EntityGraph(attributePaths = { "location" })
	List<Employee> findAllByOrderByFirstNameAscLastNameAsc();

	@EntityGraph(attributePaths = { "location" })
	@Query("SELECT e FROM Employee e WHERE LOWER(CONCAT(e.firstName, ' ', e.lastName)) LIKE LOWER(CONCAT('%', :name, '%')) ORDER BY e.firstName ASC, e.lastName ASC")
	List<Employee> findByNameContainingIgnoreCase(@Param("name") String name);

	@EntityGraph(attributePaths = { "location" })
	@Query("SELECT e FROM Employee e WHERE e.location.id = :locationId AND LOWER(CONCAT(e.firstName, ' ', e.lastName)) LIKE LOWER(CONCAT('%', :name, '%')) ORDER BY e.firstName ASC, e.lastName ASC")
	List<Employee> findByLocationIdAndNameContainingIgnoreCase(@Param("locationId") Integer locationId, @Param("name") String name);
}