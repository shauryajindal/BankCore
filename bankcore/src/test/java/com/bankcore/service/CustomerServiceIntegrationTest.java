package com.bankcore.service;

import com.bankcore.dto.mapper.CustomerMapper;
import com.bankcore.dto.request.AddressRequest;
import com.bankcore.dto.request.CustomerRegistrationRequest;
import com.bankcore.dto.response.CustomerResponse;
import com.bankcore.entity.Address;
import com.bankcore.entity.Customer;
import com.bankcore.entity.Enums.CustomerStatus;
import com.bankcore.entity.Enums.KycStatus;
import com.bankcore.entity.Enums.Occupation;
import com.bankcore.exception.ResourceAlreadyExistsException;
import com.bankcore.repository.CustomerRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;

import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mysql.MySQLContainer;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Locale;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Testcontainers
public class CustomerServiceIntegrationTest {

    @Autowired
    private javax.sql.DataSource dataSource;

    @Test
    void shouldUseTestcontainersDatabase() throws SQLException {

        try (Connection connection = dataSource.getConnection()) {

            String jdbcUrl = connection.getMetaData().getURL();
            String database = connection.getCatalog();

            System.out.println("ACTUAL JDBC URL: " + jdbcUrl);
            System.out.println("ACTUAL DATABASE: " + database);

            assertTrue(jdbcUrl.contains("bankcore_test"));
            assertEquals("bankcore_test", database);
        }
    }

    @Container
    static final MySQLContainer mySQLcontainer=new MySQLContainer("mysql:8.4")
            .withDatabaseName("bankcore_test")
            .withUsername("test")
            .withPassword("test");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", mySQLcontainer::getJdbcUrl);
        registry.add("spring.datasource.password", mySQLcontainer::getPassword);
        registry.add("spring.datasource.username", mySQLcontainer::getUsername);


    }

    @Autowired
    private CustomerService customerService;
        @Autowired
        private PasswordEncoder passwordEncoder;
    @Autowired
    private CustomerRepository customerRepository;
    @Autowired
    private CustomerMapper customerMapper;

    @Test
    void shouldRegisterCustomerSuccessfully(){

        AddressRequest address = new AddressRequest(
                "1",
                "16th cross",
                "Bangalore",
                "Karnataka",
                "neeladri",
                "560100",
                "India"
        );

        String email="test" + System.currentTimeMillis()+"@gmail.com";
        String rawPassword="12345678";


        CustomerRegistrationRequest req= new CustomerRegistrationRequest(
                "Shaurya",
                "Jindal",
                email,
                "+916395008505",
                Occupation.STUDENT,
                rawPassword,
                address,
                LocalDate.of(2007, 2, 28)
        );

        CustomerResponse response=customerService.registerCustomer(req);

        assertNotNull(response);
        assertNotNull(response.id());
        assertEquals("Shaurya", response.firstName());
        assertEquals("Jindal", response.lastName());
        assertEquals(email, response.email());
        assertEquals("+916395008505", response.phoneNumber());

        assertEquals(KycStatus.NOT_SUBMITTED, response.kycStatus());
        assertEquals(CustomerStatus.ACTIVE, response.customerStatus());

        Customer savedCustomer = customerRepository
                .findById(response.id())
                .orElseThrow();

        assertEquals(email, savedCustomer.getEmail());

        // Password must be hashed, never stored as plaintext
        assertNotEquals(rawPassword, savedCustomer.getPasswordHash());

        // Verify the stored hash matches the original password
        assertTrue(passwordEncoder.matches(
                rawPassword,
                savedCustomer.getPasswordHash()
        ));
    }

    @Test
    void shouldRejectDuplicateEmail(){
        AddressRequest address = new AddressRequest(
                "1",
                "abc",
                "blr",
                "kar",
                "neeladr",
                "560100",
                "India"
        );
        String email="testabc@gmail.com";
        String rawPassword="12345678";
        CustomerRegistrationRequest req1 = new CustomerRegistrationRequest(
                "Shaurya",
                "Jindal",
                email,
                "+916395008507",
                Occupation.STUDENT,
                rawPassword,
                address,
                LocalDate.of(2007, 2, 28)
        );
        CustomerResponse response=customerService.registerCustomer(req1);


        CustomerRegistrationRequest req2= new CustomerRegistrationRequest(
                "Shaurya",
                "Jindal",
                email,
                "+916395008506",
                Occupation.STUDENT,
                rawPassword,
                address,
                LocalDate.of(2007, 2, 28)

        );


        assertThrows(ResourceAlreadyExistsException.class,
                ()->customerService.registerCustomer(req2));

        assertEquals(
                1,
                customerRepository.findAll()
                        .stream()
                        .filter(customer -> customer.getEmail().equals(email))
                        .count()
        );


    }

    @Test
    void shouldRejectDuplicatePhoneNumber() {

        AddressRequest address = new AddressRequest(
                "1", "abc", "blr", "kar",
                "neeladr", "560100", "India"
        );

        String phone = "+919876543210";

        CustomerRegistrationRequest req1 = new CustomerRegistrationRequest(
                "Shaurya", "Jindal",
                "first" + System.nanoTime() + "@gmail.com",
                phone,
                Occupation.STUDENT,
                "12345678",
                address,
                LocalDate.of(2007, 2, 28)
        );

        CustomerRegistrationRequest req2 = new CustomerRegistrationRequest(
                "Another", "Customer",
                "second" + System.nanoTime() + "@gmail.com",
                phone,
                Occupation.STUDENT,
                "12345678",
                address,
                LocalDate.of(2007, 2, 28)
        );

        customerService.registerCustomer(req1);

        assertThrows(
                ResourceAlreadyExistsException.class,
                () -> customerService.registerCustomer(req2)
        );

        assertFalse(customerRepository.existsByEmail(req2.email()));
    }

    @Test
    void shouldNormalizeEmailBeforeSaving() {

        AddressRequest address = new AddressRequest(
                "1", "abc", "blr", "kar",
                "neeladr", "560100", "India"
        );

        String email = "  TEST" + System.nanoTime() + "@GMAIL.COM  ";

        CustomerRegistrationRequest request = new CustomerRegistrationRequest(
                "Shaurya",
                "Jindal",
                email,
                "+919876543211",
                Occupation.STUDENT,
                "12345678",
                address,
                LocalDate.of(2007, 2, 28)
        );

        CustomerResponse response = customerService.registerCustomer(request);

        String expectedEmail = email.trim().toLowerCase(Locale.ROOT);

        assertEquals(expectedEmail, response.email());

        Customer savedCustomer = customerRepository.findById(response.id())
                .orElseThrow();

        assertEquals(expectedEmail, savedCustomer.getEmail());
    }

    @Test
    void shouldTrimPhoneNumberBeforeSaving() {

        AddressRequest address = new AddressRequest(
                "1", "abc", "blr", "kar",
                "neeladr", "560100", "India"
        );

        String phone = "  +919876543212  ";

        CustomerRegistrationRequest request = new CustomerRegistrationRequest(
                "Shaurya",
                "Jindal",
                "phone" + System.nanoTime() + "@gmail.com",
                phone,
                Occupation.STUDENT,
                "12345678",
                address,
                LocalDate.of(2007, 2, 28)
        );

        CustomerResponse response = customerService.registerCustomer(request);

        assertEquals("+919876543212", response.phoneNumber());

        Customer savedCustomer = customerRepository.findById(response.id())
                .orElseThrow();

        assertEquals("+919876543212", savedCustomer.getPhoneNumber());
    }

    @Test
    void shouldGenerateDifferentHashesForSamePassword() {

        AddressRequest address = new AddressRequest(
                "1", "abc", "blr", "kar",
                "neeladr", "560100", "India"
        );

        String password = "12345678";

        CustomerRegistrationRequest req1 = new CustomerRegistrationRequest(
                "First", "Customer",
                "first" + System.nanoTime() + "@gmail.com",
                "+919876543213",
                Occupation.STUDENT,
                password,
                address,
                LocalDate.of(2007, 2, 28)
        );

        CustomerRegistrationRequest req2 = new CustomerRegistrationRequest(
                "Second", "Customer",
                "second" + System.nanoTime() + "@gmail.com",
                "+919876543214",
                Occupation.STUDENT,
                password,
                address,
                LocalDate.of(2007, 2, 28)
        );

        CustomerResponse response1 = customerService.registerCustomer(req1);
        CustomerResponse response2 = customerService.registerCustomer(req2);

        Customer customer1 = customerRepository.findById(response1.id())
                .orElseThrow();

        Customer customer2 = customerRepository.findById(response2.id())
                .orElseThrow();

        assertNotEquals(
                customer1.getPasswordHash(),
                customer2.getPasswordHash()
        );

        assertTrue(passwordEncoder.matches(password, customer1.getPasswordHash()));
        assertTrue(passwordEncoder.matches(password, customer2.getPasswordHash()));
    }

    private Customer createCustomer(String email,String phoneNumber) {
        Address address = customerMapper.toAddress(
                new AddressRequest(
                        "1",
                        "Main Street",
                        "Bangalore",
                        "Karnataka",
                        "Electronic City",
                        "560100",
                        "India"
                )
        );
        return Customer.createForRegistration(
                "Shaurya",
                "Jindal",
                email,
                phoneNumber,
                "12345678",
                LocalDate.of(2007,1,1),
                Occupation.STUDENT,
                address
        );
    }

    @Test
    void shouldEnforceEmailUniquenessAtDatabaseLevel(){

        Customer first = createCustomer("test1@gmail.com","+919876543210");
        customerRepository.saveAndFlush(first);

        Customer second=createCustomer("test1@gmail.com","+919876543211");

        assertThrows(DataIntegrityViolationException.class,
                ()->customerRepository.saveAndFlush(second));

    }
    @Test
    void shouldEnforcePhoneUniquenessAtDatabaseLevel() {

        Customer first = createCustomer(
                "first@gmail.com",
                "+919876543210"
        );

        customerRepository.saveAndFlush(first);

        Customer second = createCustomer(
                "second@gmail.com",
                "+919876543210"
        );

        assertThrows(
                DataIntegrityViolationException.class,
                () -> customerRepository.saveAndFlush(second)
        );
    }

    private CustomerRegistrationRequest createRegistrationRequest(String email,String phoneNumber){
        AddressRequest address =
                new AddressRequest(
                        "1",
                        "Main Street",
                        "Bangalore",
                        "Karnataka",
                        "Electronic City",
                        "560100",
                        "India"
                );

        return new CustomerRegistrationRequest(
                "TEST",
                "_CONCURRENT",
                email,
                phoneNumber,
                Occupation.STUDENT,
                "12345678",
                address,
                LocalDate.of(2000,01,01)
        );


    }

    private boolean register(CustomerRegistrationRequest request) {
        try {
            customerService.registerCustomer(request);
            return true;
        } catch (ResourceAlreadyExistsException |
                 DataIntegrityViolationException exception) {
            return false;
        }
    }
    @Test
    void shouldPreventConcurrentRegistrationsWithSameEmail() throws Exception {
        String email = "concurrent" + System.nanoTime() + "@gmail.com";
        CustomerRegistrationRequest request1 =
                createRegistrationRequest(email, "+919876543210");

        CustomerRegistrationRequest request2 =
                createRegistrationRequest(email, "+919876543211");
        ExecutorService executor= Executors.newFixedThreadPool(2);

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(2);

        try{
            Callable<Boolean> registrationTask=()->{
                ready.countDown();
                start.await();
                try{
                    customerService.registerCustomer(
                            Thread.currentThread().getName().contains("1")?request1:request2
                    );
                    return true;
                }catch(ResourceAlreadyExistsException |
                       DataIntegrityViolationException exception){
                    return false;
                }
            };

            Future<Boolean>result1=executor.submit(registrationTask);
            Future<Boolean>result2=executor.submit(registrationTask);

            assertTrue(ready.await(5, TimeUnit.SECONDS));

            start.countDown();

            boolean firstSucceeded = result1.get(15, TimeUnit.SECONDS);
            boolean secondSucceeded = result2.get(15, TimeUnit.SECONDS);

            assertNotEquals(firstSucceeded, secondSucceeded);

            assertEquals(
                    1,
                    customerRepository.findAll().stream()
                            .filter(customer -> customer.getEmail().equals(email))
                            .count()
            );

        }finally{
            executor.shutdownNow();
        }
    }
}
