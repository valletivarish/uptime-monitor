package com.varish.uptime;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;
import org.springframework.cache.annotation.EnableCaching;

// Users are checked in AuthService, so Boot's in-memory user with a generated password isn't needed.
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
@EnableCaching
public class UptimeApplication {

    public static void main(String[] args) {
        SpringApplication.run(UptimeApplication.class, args);
    }
}
