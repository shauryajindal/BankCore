package com.bankcore.service;

import com.bankcore.config.AbstractIntegrationTest;
import com.bankcore.dto.request.AddressRequest;
import com.bankcore.dto.request.CustomerRegistrationRequest;
import com.bankcore.dto.request.LoginRequest;
import com.bankcore.dto.response.CustomerResponse;
import com.bankcore.dto.response.LoginResponse;
import com.bankcore.entity.Customer;
import com.bankcore.entity.Enums.CustomerStatus;
import com.bankcore.entity.Enums.KycStatus;
import com.bankcore.entity.Enums.Occupation;
import com.bankcore.repository.CustomerRepository;
import com.bankcore.security.CustomerPrincipal;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;

import java.time.Duration;
import java.util.Locale;

import java.time.LocalDate;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

public class AuthenticationServiceIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private AuthenticationService authenticationService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private AuthenticationManager authenticationManager;

    @Autowired
    private CustomerService customerService;

    @Autowired
    private CustomerRepository customerRepository;

    @BeforeEach
    void cleanDatabase() {
        customerRepository.deleteAllInBatch();
    }

    @Autowired
    private JwtDecoder jwtDecoder;

    private static final String PASSWORD = "SecurePass@123";

    private static final AtomicInteger phoneSequence =
            new AtomicInteger(900000000);

    private CustomerResponse registerTestCustomer() {

        String email = "test-" + UUID.randomUUID() + "@example.com";

        String phoneNumber =
                "+919" + phoneSequence.incrementAndGet();

        AddressRequest address = new AddressRequest(
                "1",
                "Main Street",
                "Bangalore",
                "Karnataka",
                "Electronic City",
                "560100",
                "India"
        );

        CustomerRegistrationRequest request =
                new CustomerRegistrationRequest(
                        "Test",
                        "Customer",
                        email,
                        phoneNumber,
                        Occupation.STUDENT,
                        PASSWORD,
                        address,
                        LocalDate.of(2000, 1, 1)
                );

        return customerService.registerCustomer(request);
    }



    @Test
    void shouldRejectIncorrectPassword() {

        CustomerResponse customer = registerTestCustomer();

        LoginRequest request = new LoginRequest(
                customer.email(),
                "IncorrectPassword@123"
        );

        assertThrows(
                BadCredentialsException.class,
                () -> authenticationService.authenticate(request)
        );
    }

    @Test
    void shouldRejectUnregisteredCustomer() {

        LoginRequest request = new LoginRequest(
                "unknown-" + UUID.randomUUID() + "@example.com",
                PASSWORD
        );

        assertThrows(
                BadCredentialsException.class,
                () -> authenticationService.authenticate(request)
        );
    }

    @Test
    void shouldAuthenticateWithUppercaseEmail() {

        CustomerResponse customer = registerTestCustomer();

        LoginRequest request = new LoginRequest(
                customer.email().toUpperCase(Locale.ROOT),
                PASSWORD
        );

        LoginResponse response = authenticationService.authenticate(request);

        Jwt jwt = jwtDecoder.decode(response.accessToken());

        assertEquals(
                String.valueOf(customer.id()),
                jwt.getSubject()
        );
    }

    @Test
    void shouldEraseCredentialsAfterAuthentication() {
        CustomerResponse customer = registerTestCustomer();

        Authentication request =
                UsernamePasswordAuthenticationToken.unauthenticated(
                        customer.email(),
                        PASSWORD
                );

        Authentication result =
                authenticationManager.authenticate(request);

        CustomerPrincipal principal =
                (CustomerPrincipal) result.getPrincipal();

        assertTrue(result.isAuthenticated());
        assertEquals(customer.id().longValue(), principal.getCustomerId());

        assertNull(result.getCredentials());
        assertNull(principal.getPassword());
    }

    @Test
    void shouldNotEraseStoredPasswordHash() {

        CustomerResponse customer = registerTestCustomer();

        String originalHash = customerRepository
                .findById(customer.id())
                .orElseThrow()
                .getPasswordHash();

        authenticationService.authenticate(
                new LoginRequest(customer.email(), PASSWORD)
        );

        String storedHash = customerRepository
                .findById(customer.id())
                .orElseThrow()
                .getPasswordHash();

        assertNotNull(storedHash);

        assertEquals(originalHash, storedHash);

        assertTrue(passwordEncoder.matches(PASSWORD, storedHash));
    }

    @Test
    void shouldAllowRepeatedAuthentication() {
        CustomerResponse customer = registerTestCustomer();

        LoginRequest request =
                new LoginRequest(customer.email(), PASSWORD);

        LoginResponse first =
                authenticationService.authenticate(request);

        LoginResponse second =
                authenticationService.authenticate(request);

        Jwt firstJwt = jwtDecoder.decode(first.accessToken());
        Jwt secondJwt = jwtDecoder.decode(second.accessToken());

        String expectedSubject = String.valueOf(customer.id());

        assertEquals(expectedSubject, firstJwt.getSubject());
        assertEquals(expectedSubject, secondJwt.getSubject());
    }

    @Test
    void shouldRejectSuspendedCustomer() {

        CustomerResponse response = registerTestCustomer();

        Customer customer = customerRepository
                .findById(response.id())
                .orElseThrow();

        customer.setCustomerStatus(CustomerStatus.SUSPENDED);

        customerRepository.saveAndFlush(customer);

        LoginRequest request = new LoginRequest(
                response.email(),
                PASSWORD
        );

        assertThrows(
                DisabledException.class,
                () -> authenticationService.authenticate(request)
        );
    }

    @Test
    void shouldAuthenticateCustomerWithoutVerifiedKyc() {
        CustomerResponse customer = registerTestCustomer();

        Customer storedCustomer = customerRepository
                .findById(customer.id())
                .orElseThrow();

        assertEquals(
                KycStatus.NOT_SUBMITTED,
                storedCustomer.getKycStatus()
        );

        LoginResponse response = authenticationService.authenticate(
                new LoginRequest(customer.email(), PASSWORD)
        );

        Jwt jwt = jwtDecoder.decode(response.accessToken());

        assertEquals(
                String.valueOf(customer.id()),
                jwt.getSubject()
        );
    }

    @Test
    void shouldAllowConcurrentAuthenticationOfSameCustomer()
            throws Exception {

        CustomerResponse customer = registerTestCustomer();

        LoginRequest request =
                new LoginRequest(customer.email(), PASSWORD);

        ExecutorService executor = Executors.newFixedThreadPool(2);

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        try {
            Callable<LoginResponse> task = () -> {
                ready.countDown();
                start.await();

                return authenticationService.authenticate(request);
            };

            Future<LoginResponse> first = executor.submit(task);
            Future<LoginResponse> second = executor.submit(task);

            assertTrue(ready.await(5, TimeUnit.SECONDS));
            start.countDown();

            LoginResponse firstResponse =
                    first.get(15, TimeUnit.SECONDS);

            LoginResponse secondResponse =
                    second.get(15, TimeUnit.SECONDS);

            Jwt firstJwt =
                    jwtDecoder.decode(firstResponse.accessToken());

            Jwt secondJwt =
                    jwtDecoder.decode(secondResponse.accessToken());

            String expectedSubject = String.valueOf(customer.id());

            assertEquals(expectedSubject, firstJwt.getSubject());
            assertEquals(expectedSubject, secondJwt.getSubject());

        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void shouldIsolateConcurrentAuthenticationOfDifferentCustomers()
            throws Exception {

        CustomerResponse customer1 = registerTestCustomer();
        CustomerResponse customer2 = registerTestCustomer();

        ExecutorService executor = Executors.newFixedThreadPool(2);

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        try {
            Future<LoginResponse> first = executor.submit(() -> {
                ready.countDown();
                start.await();

                return authenticationService.authenticate(
                        new LoginRequest(customer1.email(), PASSWORD)
                );
            });

            Future<LoginResponse> second = executor.submit(() -> {
                ready.countDown();
                start.await();

                return authenticationService.authenticate(
                        new LoginRequest(customer2.email(), PASSWORD)
                );
            });

            assertTrue(ready.await(5, TimeUnit.SECONDS));
            start.countDown();

            LoginResponse firstResponse =
                    first.get(15, TimeUnit.SECONDS);

            LoginResponse secondResponse =
                    second.get(15, TimeUnit.SECONDS);

            Jwt firstJwt =
                    jwtDecoder.decode(firstResponse.accessToken());

            Jwt secondJwt =
                    jwtDecoder.decode(secondResponse.accessToken());

            assertEquals(
                    String.valueOf(customer1.id()),
                    firstJwt.getSubject()
            );

            assertEquals(
                    String.valueOf(customer2.id()),
                    secondJwt.getSubject()
            );

            assertNotEquals(
                    firstJwt.getSubject(),
                    secondJwt.getSubject()
            );

        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void shouldAuthenticateCustomerWithValidCredentials()
            throws Exception {
        CustomerResponse customer1 = registerTestCustomer();
        LoginRequest request = new LoginRequest(customer1.email(), PASSWORD);
        LoginResponse response=authenticationService.authenticate(request);
        assertNotNull(response);
        assertEquals("Bearer",response.tokenType());
        assertEquals(Long.valueOf(900L), response.expiresIn());

        assertNotNull(response.accessToken());
        assertFalse(response.accessToken().isBlank());
        Jwt jwt=jwtDecoder.decode(response.accessToken());
        assertNotNull(jwt);
        assertEquals(String.valueOf(customer1.id()), jwt.getSubject());
        assertEquals("bankcore", jwt.getClaimAsString("iss"));
        assertNotNull(jwt.getIssuedAt());
        assertNotNull(jwt.getExpiresAt());
        assertEquals(
                Duration.ofSeconds(900),
                Duration.between(jwt.getIssuedAt(), jwt.getExpiresAt())
        );


            }
}
