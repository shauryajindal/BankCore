package com.bankcore.security;

import com.bankcore.entity.Customer;
import com.bankcore.repository.CustomerRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
public class CustomerDetailsService implements UserDetailsService {

    private CustomerRepository customerRepository;
    public CustomerDetailsService(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        String email=username.trim().toLowerCase(Locale.ROOT);
        Customer customer=customerRepository.findByEmail(email).orElseThrow(
                ()->new UsernameNotFoundException("username not found")
        );
        return new CustomerPrincipal(customer);
    }

    public UserDetails loadUserById(String customerId){

        long id;
        try{
            id=Long.valueOf(customerId);
        }catch(NumberFormatException e){
            throw new UsernameNotFoundException("customer id not found");
        }

        Customer customer=customerRepository.findById(id).orElseThrow(
                ()->new UsernameNotFoundException("customer  not found")
        );

        return new CustomerPrincipal(customer);

    }
}
