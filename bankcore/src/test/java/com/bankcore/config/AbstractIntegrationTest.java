package com.bankcore.config;

import com.github.dockerjava.zerodep.shaded.org.apache.hc.client5.http.utils.Base64;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.mysql.MySQLContainer;

import java.security.SecureRandom;

@SpringBootTest
@ActiveProfiles("test")
public class AbstractIntegrationTest {

    static final String TEST_JWT_SECRET=createTestJwtSecret();

    private static String createTestJwtSecret(){
        byte[]bytes=new byte[32];
        new SecureRandom().nextBytes(bytes);
        return Base64.encodeBase64String(bytes);
    }

    static final MySQLContainer mysqlContainer=new MySQLContainer("mysql:8.4")
            .withDatabaseName("bankcore_test")
            .withUsername("root")
            .withPassword("test");

    static{
        mysqlContainer.start();
    }
    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url",mysqlContainer::getJdbcUrl);
        registry.add("spring.datasource.password",mysqlContainer::getPassword);
        registry.add("spring.datasource.username",mysqlContainer::getUsername);
        registry.add("security.jwt.secret", () -> TEST_JWT_SECRET);
    }
}
