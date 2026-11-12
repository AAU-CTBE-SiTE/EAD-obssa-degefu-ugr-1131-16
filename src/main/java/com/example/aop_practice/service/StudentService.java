package com.example.aop_practice.service;

import com.example.aop_practice.annotation.TrackExecution;
import org.springframework.stereotype.Service;

@Service
public class StudentService {

    public void registerStudent(String name) {
        System.out.println("Registering student: " + name);
    }

    public void getStudent(String name) {
        System.out.println("Fetching student: " + name);
    }

    public void deleteStudent(String name) {
        System.out.println("Deleting student: " + name);
    }

    public void riskyOperation() {
        System.out.println("Executing risky operation...");
        throw new RuntimeException("Something went wrong!");
    }

    @TrackExecution
    public void updateStudent(String name) {
        System.out.println("Updating student: " + name);
    }

    public void outerMethod() {
        System.out.println("Inside outer method");
        innerMethod();
    }

    public void innerMethod() {
        System.out.println("Inside inner method");
    }

    public void printStudentName(String name) {
        System.out.println("Student name: " + name);
    }

    public void printStudentDetails(String name, int age) {
        System.out.println("Student: " + name + ", Age: " + age);
    }
}