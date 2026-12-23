package com.bankcore.entity;

import com.bankcore.entity.Enums.CustomerStatus;
import com.bankcore.entity.Enums.KycStatus;
import com.bankcore.entity.Enums.Occupation;
import com.bankcore.entity.Enums.Role;
import jakarta.persistence.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor(access=AccessLevel.PROTECTED)
@Entity
public class Customer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;


    @NotBlank(message="firstName is required")
    @Column(nullable = false,length=50)
    private String firstName;


    @NotBlank(message="lastName is required")
    @Column(nullable = false,length=50)
    private String lastName;


    @NotBlank(message="email is required")
    @Column(unique = true,nullable=false,length=255)
    @Email(message="Please provide a valid email address")
    private String email;


    @NotBlank(message="Phone number is required")
    @Pattern(
            regexp = "^\\+[1-9]\\d{1,14}$",
            message = "Please provide a valid phone number"
    )
    @Column(unique = true, nullable = false, length = 15)
    private String phoneNumber;


    @Column(nullable = false, length = 255)
    @NotBlank
    private String passwordHash;


    @NotNull(message="DOB is required")
    @Past(message="Date of birth must be in past")
    @Column(nullable = false)
    private LocalDate birthDate;


    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Occupation occupation;


    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role=Role.CUSTOMER;


    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private KycStatus kycStatus=KycStatus.NOT_SUBMITTED;


    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CustomerStatus customerStatus=CustomerStatus.ACTIVE;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;


    @Embedded
    @Valid
    private Address address;

    @Column(nullable = false)
    private Instant updatedAt;


    @PrePersist
    protected void onCreate() {
        createdAt = Instant.now();
        updatedAt = Instant.now();
    }


    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }

    public static  Customer createForRegistration(String firstName, String lastName, String email, String phoneNumber,
                    String passwordHash, LocalDate birthDate, Occupation occupation,Address address) {
        Customer customer = new Customer();
        customer.firstName = firstName;
        customer.lastName = lastName;
        customer.email = email;
        customer.phoneNumber = phoneNumber;
        customer.passwordHash = passwordHash;
        customer.birthDate = birthDate;
        customer.occupation = occupation;
        customer.address = address;

        return customer;
    }
}
