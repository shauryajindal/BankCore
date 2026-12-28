package com.bankcore.config;

import com.bankcore.entity.LedgerAccount;
import com.bankcore.repository.LedgerAccountRepository;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class LedgerConfig {

    @Bean
    public ApplicationRunner provisionSystemCash(
            LedgerAccountRepository ledgerAccountRepository
    ){
        return args->{
            if(!ledgerAccountRepository.existsByAccountCode("SYSTEM_CASH")){
                ledgerAccountRepository.saveAndFlush(LedgerAccount.createSystemCash());
            }
        };
    }

}
