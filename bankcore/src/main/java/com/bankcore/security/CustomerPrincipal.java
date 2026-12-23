package com.bankcore.security;

import com.bankcore.entity.Customer;
import com.bankcore.entity.Enums.CustomerStatus;
import com.bankcore.entity.Enums.Role;
import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

public class CustomerPrincipal implements UserDetails, CredentialsContainer {

    private final long customerId;
    private final String email;
    private  String passwordHash;
    private final Role role;
    private final CustomerStatus customerStatus;

    public CustomerPrincipal(Customer customer){
        this.customerId = customer.getId();
        this.email = customer.getEmail();
        this.passwordHash = customer.getPasswordHash();
        this.role = customer.getRole();
        this.customerStatus = customer.getCustomerStatus();
    }

    public long getCustomerId() {
        return customerId;
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public boolean  isEnabled() {
        return customerStatus == CustomerStatus.ACTIVE;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities(){
            return List.of(
                    new SimpleGrantedAuthority("ROLE_"+role.name())
            );
    }

    @Override
    public void eraseCredentials(){
        this.passwordHash = null;
    }


}
