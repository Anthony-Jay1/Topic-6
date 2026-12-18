package com.example.studentevaluation;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point of the Student Comprehensive Evaluation & Conduct Credit
 * Management System.
 *
 * <p>{@code @SpringBootApplication} is a convenience annotation that combines:
 * <ul>
 *   <li>{@code @Configuration} — the class may declare {@code @Bean} methods;</li>
 *   <li>{@code @EnableAutoConfiguration} — lets Spring Boot configure the
 *       application from the classpath (web server, JDBC, security, ...);</li>
 *   <li>{@code @ComponentScan} — discovers {@code @Component}/{@code @Service}/
 *       {@code @Repository}/{@code @Controller} beans under this package.</li>
 * </ul>
 */
@SpringBootApplication
public class StudentEvaluationApplication {

    public static void main(String[] args) {
        SpringApplication.run(StudentEvaluationApplication.class, args);
    }
}
