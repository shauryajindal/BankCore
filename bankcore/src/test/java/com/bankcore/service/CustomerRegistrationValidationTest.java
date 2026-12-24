package com.bankcore.service;

import com.bankcore.dto.request.AddressRequest;
import com.bankcore.dto.request.CustomerRegistrationRequest;
import com.bankcore.entity.Enums.Occupation;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.lang.annotation.Annotation;
import java.time.LocalDate;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class CustomerRegistrationValidationTest {

    private static ValidatorFactory validatorFactory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }
    @AfterAll
    static void tearDown() {
        validatorFactory.close();
    }

    @Test
    void shouldRejectAllInvalidRegistrationFields()
    {
        AddressRequest address = new AddressRequest(
                "1",
                "abc",
                null,           // Invalid city
                "Karnataka",
                "",             // Invalid locality
                "560100",
                "India"
        );
        CustomerRegistrationRequest customerRegistrationRequest = new CustomerRegistrationRequest(
                "",                         // Invalid firstName
                "Jindal",
                "invalid-email",            // Invalid email
                "12345",                    // Invalid phone
                null,                       // Invalid occupation
                "123",                      // Invalid password
                address,
                LocalDate.now().plusDays(1)
        );

        Set<ConstraintViolation<CustomerRegistrationRequest>> violations =validator.validate(customerRegistrationRequest);
        Set<String> invalidFields = violations.stream()
                .map(v -> v.getPropertyPath().toString())
                .collect(Collectors.toSet());

        assertFalse(violations.isEmpty());
        assertTrue(invalidFields.contains("firstName"));
        assertTrue(invalidFields.contains("email"));
        assertTrue(invalidFields.contains("phoneNumber"));
        assertTrue(invalidFields.contains("occupation"));
        assertTrue(invalidFields.contains("password"));
        assertTrue(invalidFields.contains("birthDate"));

        assertTrue(invalidFields.contains("address.city"));
        assertTrue(invalidFields.contains("address.locality"));

    }


    @ParameterizedTest
    @MethodSource("validRegistrationBoundaryCases")
    void shouldAcceptValidBoundaryValues(String firstName,String email,String phoneNumber,
                                         String password,LocalDate birthDate){
        AddressRequest address = new AddressRequest(
                "1",
                "abc",
                "BulandShahr",
                "Karnataka",
                "ABCCCC",
                "560100",
                "India"
        );
        CustomerRegistrationRequest request =
                new CustomerRegistrationRequest(
                        firstName,
                        "Jindal",
                        email,
                        phoneNumber,
                        Occupation.STUDENT,
                        password,
                        address,
                        birthDate
                );

        Set<ConstraintViolation<CustomerRegistrationRequest>> violations =
                validator.validate(request);

        assertTrue(violations.isEmpty());

    }

    static Stream<Arguments> validRegistrationBoundaryCases(){
        return Stream.of(
                Arguments.of(
                        "A".repeat(50),
                        "test1@gmail.com",
                        "+919837018554",
                        "12345678",
                        LocalDate.now().minusDays(1)
                ),
                Arguments.of("A",
                        "test2@gmail.com",
                        "+919876543221",
                        "A".repeat(72),
                        LocalDate.now().minusDays(1)
                                )

        );
    }
    static Stream<Arguments> InvalidRequestBoundaries(){
        return Stream.of(
                Arguments.of(
                        "A".repeat(51),
                        "abc".repeat(86),
                        "+912345678909876543",
                        "1234567",
                        LocalDate.now()
                ),
                Arguments.of(
                        "A".repeat(55),
                        "nan".repeat(90),
                        "+9187654321234555",
                        "12345678909876543211234".repeat(10),
                        LocalDate.now().plusDays(1)
                )

        );
    }

    @ParameterizedTest
    @MethodSource("InvalidRequestBoundaries")
    void shouldRejectInValidBoundaryValues(String firstName,String email,String phoneNumber,
                                         String password,LocalDate birthDate){
        AddressRequest address = new AddressRequest(
                "1",
                "abc",
                "BulandShahr",
                "Karnataka",
                "ABCCCC",
                "560100",
                "India"
        );
        CustomerRegistrationRequest request =
                new CustomerRegistrationRequest(
                        firstName,
                        "Jindal",
                        email,
                        phoneNumber,
                        Occupation.STUDENT,
                        password,
                        address,
                        birthDate
                );

        Set<ConstraintViolation<CustomerRegistrationRequest>> violations =
                validator.validate(request);

        assertFalse(violations.isEmpty());
        assertTrue(hasViolation(violations, "firstName", Size.class));
        assertTrue(hasViolation(violations, "email", Size.class));
        assertTrue(hasViolation(violations, "phoneNumber", Size.class));
        assertTrue(hasViolation(violations, "password", Size.class));
        assertTrue(hasViolation(violations, "birthDate", Past.class));
        assertTrue(hasViolation(violations, "email", Email.class));
        assertTrue(hasViolation(violations, "phoneNumber", Pattern.class));
    }

    private boolean hasViolation(Set<ConstraintViolation<CustomerRegistrationRequest>>violations,
                                 String fieldName,
                                 Class<? extends Annotation> anno){
        return violations.stream().anyMatch(
                v->v.getPropertyPath().toString().equals(fieldName)
                && v.getConstraintDescriptor().getAnnotation().annotationType().equals(anno)
        );
    }

}
