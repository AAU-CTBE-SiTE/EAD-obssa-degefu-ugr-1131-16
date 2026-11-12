package com.example.aop_practice;

import com.example.aop_practice.service.StudentService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class AopPracticeApplication {

	public static void main(String[] args) {
		SpringApplication.run(AopPracticeApplication.class, args);
	}

	@Bean
	CommandLineRunner run(StudentService studentService) {
		return args -> {

			System.out.println("REGISTER STUDENT");
			studentService.registerStudent("Obssa");

			System.out.println("GET STUDENT");
			studentService.getStudent("Obssa");

			System.out.println("DELETE STUDENT");
			studentService.deleteStudent("Obssa");

			System.out.println("EXCEPTION TEST");
			try {
				studentService.riskyOperation();
			} catch (RuntimeException e) {
				System.out.println("Caught exception: " + e.getMessage());
			}

			System.out.println("CUSTOM ANNOTATION TEST");
			studentService.updateStudent("Obssa");

			System.out.println("SELF INVOCATION TEST");
			studentService.outerMethod();

			studentService.printStudentName("Obssa");
			studentService.printStudentDetails("Obssa", 22);
		};

	}
}