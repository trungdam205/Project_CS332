package com.trosmart.backend.config;

import com.trosmart.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;

@Component
@RequiredArgsConstructor
public class DatabaseInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final DataSource dataSource;

    @Override
    public void run(String... args) throws Exception {
        if (userRepository.count() == 0) {
            System.out.println("=============================================================");
            System.out.println("TroSmart: Database is empty. Populating seed data...");
            try {
                ResourceDatabasePopulator populator = new ResourceDatabasePopulator();
                populator.addScript(new ClassPathResource("seed.sql"));
                populator.execute(dataSource);
                System.out.println("TroSmart: Seed data populated successfully!");
            } catch (Exception e) {
                System.err.println("TroSmart: Error populating seed data: " + e.getMessage());
                e.printStackTrace();
            }
            System.out.println("=============================================================");
        } else {
            System.out.println("TroSmart: Database already has data. Skipping initialization.");
        }
    }
}
