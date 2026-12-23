package com.bankcore.service;

import com.bankcore.dto.request.AddressRequest;
import com.bankcore.dto.request.CustomerRegistrationRequest;
import com.bankcore.dto.request.LoginRequest;
import com.bankcore.dto.response.CustomerResponse;
import com.bankcore.entity.Customer;
import com.bankcore.entity.Enums.CustomerStatus;
import com.bankcore.entity.Enums.KycStatus;
import com.bankcore.entity.Enums.Occupation;
import com.bankcore.repository.CustomerRepository;
import com.bankcore.security.CustomerPrincipal;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.DisabledException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mysql.MySQLContainer;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.util.Locale;

import java.time.LocalDate;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Testcontainers
public class AuthenticationServiceIntegrationTest {

    @Container
    static final MySQLContainer mySQLContainer =
            new MySQLContainer("mysql:8.4")
                    .withDatabaseName("bankcore_test")
                    .withUsername("test")
                    .withPassword("test");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {

        registry.add("spring.datasource.url",
                mySQLContainer::getJdbcUrl);

        registry.add("spring.datasource.username",
                mySQLContainer::getUsername);

        registry.add("spring.datasource.password",
                mySQLContainer::getPassword);
    }

    @Autowired
    private AuthenticationService authenticationService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private CustomerService customerService;

    @Autowired
    private CustomerRepository customerRepository;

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
    void shouldAuthenticateCustomerWithValidCredentials() {

        CustomerResponse customer = registerTestCustomer();

        LoginRequest request = new LoginRequest(
                customer.email(),
                PASSWORD
        );

        CustomerPrincipal principal =
                authenticationService.authenticate(request);

        assertNotNull(principal);

        assertEquals(customer.id(), principal.getCustomerId());

        assertEquals(customer.email(), principal.getUsername());

        assertTrue(principal.isEnabled());

        assertTrue(principal.getAuthorities()
                .stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_CUSTOMER")));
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

        CustomerPrincipal principal =
                authenticationService.authenticate(request);

        assertEquals(customer.id(), principal.getCustomerId());

        assertEquals(customer.email(), principal.getUsername());
    }

    @Test
    void shouldEraseCredentialsAfterAuthentication() {

        CustomerResponse customer = registerTestCustomer();

        LoginRequest request = new LoginRequest(
                customer.email(),
                PASSWORD
        );

        CustomerPrincipal principal =
                authenticationService.authenticate(request);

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

        LoginRequest request = new LoginRequest(
                customer.email(),
                PASSWORD
        );

        CustomerPrincipal first =
                authenticationService.authenticate(request);

        CustomerPrincipal second =
                authenticationService.authenticate(request);

        assertEquals(customer.id(), first.getCustomerId());

        assertEquals(customer.id(), second.getCustomerId());

        assertNotSame(first, second);

        assertNull(first.getPassword());

        assertNull(second.getPassword());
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

        CustomerResponse response = registerTestCustomer();

        Customer customer = customerRepository
                .findById(response.id())
                .orElseThrow();

        assertEquals(
                KycStatus.NOT_SUBMITTED,
                customer.getKycStatus()
        );

        CustomerPrincipal principal =
                authenticationService.authenticate(
                        new LoginRequest(response.email(), PASSWORD)
                );

        assertNotNull(principal);

        assertEquals(response.id(), principal.getCustomerId());

        assertTrue(principal.isEnabled());
    }

    @Test
    void shouldAllowConcurrentAuthenticationOfSameCustomer()
            throws Exception {

        CustomerResponse customer = registerTestCustomer();

        LoginRequest request = new LoginRequest(
                customer.email(),
                PASSWORD
        );

        ExecutorService executor = Executors.newFixedThreadPool(2);

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        try {

            Callable<CustomerPrincipal> task = () -> {

                ready.countDown();
                start.await();

                return authenticationService.authenticate(request);
            };

            Future<CustomerPrincipal> first = executor.submit(task);
            Future<CustomerPrincipal> second = executor.submit(task);

            assertTrue(ready.await(5, TimeUnit.SECONDS));

            start.countDown();

            CustomerPrincipal principal1 =
                    first.get(15, TimeUnit.SECONDS);

            CustomerPrincipal principal2 =
                    second.get(15, TimeUnit.SECONDS);

            assertEquals(customer.id(), principal1.getCustomerId());
            assertEquals(customer.id(), principal2.getCustomerId());

            assertNotSame(principal1, principal2);

            assertNull(principal1.getPassword());
            assertNull(principal2.getPassword());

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

            Future<CustomerPrincipal> first = executor.submit(() -> {

                ready.countDown();
                start.await();

                return authenticationService.authenticate(
                        new LoginRequest(customer1.email(), PASSWORD)
                );
            });

            Future<CustomerPrincipal> second = executor.submit(() -> {

                ready.countDown();
                start.await();

                return authenticationService.authenticate(
                        new LoginRequest(customer2.email(), PASSWORD)
                );
            });

            assertTrue(ready.await(5, TimeUnit.SECONDS));

            start.countDown();

            CustomerPrincipal principal1 =
                    first.get(15, TimeUnit.SECONDS);

            CustomerPrincipal principal2 =
                    second.get(15, TimeUnit.SECONDS);

            assertEquals(customer1.id(), principal1.getCustomerId());
            assertEquals(customer2.id(), principal2.getCustomerId());

            assertEquals(customer1.email(), principal1.getUsername());
            assertEquals(customer2.email(), principal2.getUsername());

            assertNotEquals(
                    principal1.getCustomerId(),
                    principal2.getCustomerId()
            );

            assertNull(principal1.getPassword());
            assertNull(principal2.getPassword());

        } finally {
            executor.shutdownNow();
        }
    }
}