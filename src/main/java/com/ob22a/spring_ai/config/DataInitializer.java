package com.ob22a.spring_ai.config;

import com.ob22a.spring_ai.entity.Course;
import com.ob22a.spring_ai.repository.CourseRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class DataInitializer {

    @Bean
    CommandLineRunner seedCourses(CourseRepository repository) {
        return args -> {
            repository.saveAll(List.of(
                    new Course("Java", 50, 35),
                    new Course("Distributed Systems", 40, 32),
                    new Course("Databases", 60, 48),
                    new Course("Algorithms", 45, 43)
            ));
        };
    }
}