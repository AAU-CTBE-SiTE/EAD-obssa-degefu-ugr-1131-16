package com.ob22a.spring_ai.repository;

import com.ob22a.spring_ai.entity.Course;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CourseRepository extends JpaRepository<Course, Long> {
    Optional<Course> findByNameIgnoreCase(String name);

    List<Course> findAllByOrderByEnrolledStudentsDesc();
}
