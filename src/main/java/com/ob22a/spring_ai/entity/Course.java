package com.ob22a.spring_ai.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name="courses")
@Setter
@Getter
@NoArgsConstructor
public class Course {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;
    private int capacity;
    private int enrolledStudents;

    public Course(String courseName, int capacity, int enrolledStudents) {
        this.name = courseName;
        this.capacity = capacity;
        this.enrolledStudents = enrolledStudents;
    }

    public int getAvailableSeats() {
        return capacity - enrolledStudents;
    }

}
