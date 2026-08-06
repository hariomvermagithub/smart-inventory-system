package com.stockflowai;

import com.stockflowai.modules.auth.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;

@SpringBootApplication
@EnableCaching
@EnableScheduling
public class StockFlowAiApplication {
    public static void main(String[] args) {
        SpringApplication.run(StockFlowAiApplication.class, args);
    }

    @Bean
    public CommandLineRunner initPasswords(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        return args -> {
            System.out.println("==================================================");
            String hash = passwordEncoder.encode("admin123");
            System.out.println("SYSTEM: GENERATED NEW BCRYPT HASH: " + hash);
            System.out.println("==================================================");

            List<String> defaultUsers = List.of("admin", "manager", "staff", "cashier");
            for (String username : defaultUsers) {
                userRepository.findByUsername(username).ifPresent(user -> {
                    user.setPassword(hash);
                    user.setActive(true);
                    userRepository.save(user);
                    System.out.println("SYSTEM: Updated password and activated user: " + username);
                });
            }
            System.out.println("==================================================");
        };
    }
}
