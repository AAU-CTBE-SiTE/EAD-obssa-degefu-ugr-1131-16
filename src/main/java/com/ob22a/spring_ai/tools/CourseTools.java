package com.ob22a.spring_ai.tools;

import com.ob22a.spring_ai.repository.CourseRepository;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

@Component
public class CourseTools {

    private final CourseRepository repository;

    public CourseTools(CourseRepository repository) {
        this.repository = repository;
    }

    @Tool(description = """
        Retrieve information about a course by its name.
        Includes capacity, enrollment and available seats.
        """)
    public String getCourseDetails(
            @ToolParam(description = "Name of the course")
            String name) {

        return repository.findByNameIgnoreCase(name)
                .map(course -> """
                    Course: %s
                    Capacity: %d
                    Enrolled: %d
                    Available seats: %d
                    """.formatted(
                        course.getName(),
                        course.getCapacity(),
                        course.getEnrolledStudents(),
                        course.getAvailableSeats()
                ))
                .orElse("Course not found.");
    }

    @Tool(description = """
        Retrieve information about all courses.
        Use this to compare courses or answer questions
        about overall enrollment and availability.
        """)
    public String getAllCourses() {

        return repository.findAll()
                .stream()
                .map(course -> """
                    %s: capacity=%d, enrolled=%d, available=%d
                    """.formatted(
                        course.getName(),
                        course.getCapacity(),
                        course.getEnrolledStudents(),
                        course.getAvailableSeats()
                ))
                .reduce("", (a, b) -> a + b);
    }

    @Tool(description = """
        Get the total number of students enrolled
        across all courses.
        """)
    public int getTotalEnrollment() {

        return repository.findAll()
                .stream()
                .mapToInt(course -> course.getEnrolledStudents())
                .sum();
    }
}