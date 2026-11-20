package com.ob22a.ai_guided_lab.repository;

import com.ob22a.ai_guided_lab.model.Student;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StudentRepository extends JpaRepository<Student,Long> {
}
