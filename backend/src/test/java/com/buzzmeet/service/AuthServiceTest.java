package com.buzzmeet.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.buzzmeet.dto.request.AuthLoginRequest;
import com.buzzmeet.dto.request.AuthSignupRequest;
import com.buzzmeet.dto.response.AuthTokenResponse;
import com.buzzmeet.dto.response.CurrentUserResponse;
import com.buzzmeet.model.Employee;
import com.buzzmeet.model.Location;
import com.buzzmeet.model.Role;
import com.buzzmeet.repository.EmployeeRepository;
import com.buzzmeet.repository.EmployeeRoleRepository;
import com.buzzmeet.repository.LocationRepository;
import com.buzzmeet.repository.RoleRepository;
import com.buzzmeet.repository.UserCredentialRepository;
import com.buzzmeet.security.ApplicationUser;
import com.buzzmeet.security.JwtService;

@ExtendWith(MockitoExtension.class)
@DisplayName("AuthService")
class AuthServiceTest {

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JwtService jwtService;

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private LocationRepository locationRepository;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private EmployeeRoleRepository employeeRoleRepository;

    @Mock
    private UserCredentialRepository userCredentialRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private NamedParameterJdbcTemplate jdbc;

    @InjectMocks
    private AuthService authService;

    // ------------------------------------------------------------------ helpers
    private ApplicationUser stubApplicationUser() {
        ApplicationUser user = org.mockito.Mockito.mock(ApplicationUser.class);
        when(user.getEmployeeId()).thenReturn(1);
        when(user.getEmail()).thenReturn("alice@example.com");
        when(user.getFirstName()).thenReturn("Alice");
        when(user.getLastName()).thenReturn("Smith");
        when(user.getTitle()).thenReturn("Engineer");
        when(user.roleNames()).thenReturn(Set.of("EMPLOYEE"));
        return user;
    }

    // ===================================================================
    @Nested
    @DisplayName("login()")
    class LoginTests {

        @Test
        @DisplayName("returns token response when credentials are valid")
        void login_success() {
            AuthLoginRequest request = new AuthLoginRequest("alice@example.com", "secret");
            Authentication auth = org.mockito.Mockito.mock(Authentication.class);
            ApplicationUser user = stubApplicationUser();

            when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                    .thenReturn(auth);
            when(auth.getPrincipal()).thenReturn(user);
            when(jwtService.generateToken(user)).thenReturn("jwt-token-abc");

            AuthTokenResponse response = authService.login(request);

            assertThat(response.accessToken()).isEqualTo("jwt-token-abc");
            assertThat(response.tokenType()).isEqualTo("Bearer");
            assertThat(response.employeeId()).isEqualTo(1);
            assertThat(response.email()).isEqualTo("alice@example.com");
            assertThat(response.roles()).containsExactly("EMPLOYEE");

            verify(authenticationManager).authenticate(any(UsernamePasswordAuthenticationToken.class));
            verify(jwtService).generateToken(user);
        }

        @Test
        @DisplayName("propagates exception when credentials are invalid")
        void login_badCredentials() {
            AuthLoginRequest request = new AuthLoginRequest("alice@example.com", "wrong");

            when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                    .thenThrow(new BadCredentialsException("Bad credentials"));

            assertThatThrownBy(() -> authService.login(request))
                    .isInstanceOf(BadCredentialsException.class)
                    .hasMessageContaining("Bad credentials");

            verify(jwtService, never()).generateToken(any());
        }
    }

    // ===================================================================
    @Nested
    @DisplayName("currentUser()")
    class CurrentUserTests {

        @Test
        @DisplayName("maps ApplicationUser fields into CurrentUserResponse")
        void currentUser_success() {
            ApplicationUser user = stubApplicationUser();

            CurrentUserResponse response = authService.currentUser(user);

            assertThat(response.employeeId()).isEqualTo(1);
            assertThat(response.email()).isEqualTo("alice@example.com");
            assertThat(response.firstName()).isEqualTo("Alice");
            assertThat(response.lastName()).isEqualTo("Smith");
            assertThat(response.title()).isEqualTo("Engineer");
            assertThat(response.roles()).containsExactly("EMPLOYEE");
        }
    }

    // ===================================================================
    @Nested
    @DisplayName("signup()")
    class SignupTests {

        private AuthSignupRequest validRequest() {
            return new AuthSignupRequest(
                    "Bob", "Jones", "bob@example.com", "Password1!",
                    2, "EMPLOYEE", "Dev", "USA", "New York");
        }

        @BeforeEach
        void setUpIdGenerators() {
            // stub COALESCE(MAX(...)) + 1 queries for Employee and User_Credentials tables
            when(jdbc.queryForObject(anyString(), any(MapSqlParameterSource.class), eq(Integer.class)))
                    .thenReturn(10, 20);
        }

        @Test
        @DisplayName("creates employee, credential, role and returns token")
        void signup_success() {
            AuthSignupRequest request = validRequest();

            when(employeeRepository.findByEmailIgnoreCase("bob@example.com"))
                    .thenReturn(Optional.empty());

            Location location = new Location();
            location.setId(2);
            location.setCountry("USA");
            location.setCity("New York");
            when(locationRepository.findById(2)).thenReturn(Optional.of(location));

            Role role = new Role();
            role.setRoleId(3);
            role.setRoleName("EMPLOYEE");
            when(roleRepository.findByRoleNameIgnoreCase("EMPLOYEE")).thenReturn(Optional.of(role));

            when(passwordEncoder.encode("Password1!")).thenReturn("hashed-pw");

            // stub the login call inside signup
            Authentication auth = org.mockito.Mockito.mock(Authentication.class);
            ApplicationUser appUser = stubApplicationUser();
            when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                    .thenReturn(auth);
            when(auth.getPrincipal()).thenReturn(appUser);
            when(jwtService.generateToken(appUser)).thenReturn("jwt-token-xyz");

            AuthTokenResponse response = authService.signup(request);

            assertThat(response.accessToken()).isEqualTo("jwt-token-xyz");
            verify(employeeRepository).save(any(Employee.class));
            verify(userCredentialRepository).save(any());
            verify(employeeRoleRepository).save(any());
        }

        @Test
        @DisplayName("throws IllegalArgumentException when email already registered")
        void signup_duplicateEmail() {
            AuthSignupRequest request = validRequest();

            Employee existing = new Employee();
            when(employeeRepository.findByEmailIgnoreCase("bob@example.com"))
                    .thenReturn(Optional.of(existing));

            assertThatThrownBy(() -> authService.signup(request))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("already exists");

            verify(employeeRepository, never()).save(any());
        }

        @Test
        @DisplayName("throws IllegalArgumentException for an invalid role")
        void signup_invalidRole() {
            AuthSignupRequest request = new AuthSignupRequest(
                    "Bob", "Jones", "bob@example.com", "Password1!",
                    2, "SUPERUSER", "Dev", "USA", "NY");

            when(employeeRepository.findByEmailIgnoreCase("bob@example.com"))
                    .thenReturn(Optional.empty());

            assertThatThrownBy(() -> authService.signup(request))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Invalid role");

            verify(locationRepository, never()).findById(any());
        }

        @Test
        @DisplayName("throws IllegalArgumentException when locationId not found")
        void signup_locationNotFound() {
            AuthSignupRequest request = validRequest();

            when(employeeRepository.findByEmailIgnoreCase("bob@example.com"))
                    .thenReturn(Optional.empty());
            when(locationRepository.findById(2)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> authService.signup(request))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Invalid locationId");
        }

        @Test
        @DisplayName("throws IllegalArgumentException when role not in database")
        void signup_roleNotInDatabase() {
            AuthSignupRequest request = validRequest();

            when(employeeRepository.findByEmailIgnoreCase("bob@example.com"))
                    .thenReturn(Optional.empty());

            Location location = new Location();
            location.setId(2);
            location.setCountry("USA");
            location.setCity("New York");
            when(locationRepository.findById(2)).thenReturn(Optional.of(location));
            when(roleRepository.findByRoleNameIgnoreCase("EMPLOYEE")).thenReturn(Optional.empty());

            assertThatThrownBy(() -> authService.signup(request))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Role not configured");
        }
    }
}
