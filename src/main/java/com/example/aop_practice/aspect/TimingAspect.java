package com.example.aop_practice.aspect;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.*;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Aspect
@Component
@Order(1)
public class TimingAspect {

    @Around("execution(* com.example.aop_practice.service.StudentService.registerStudent(..))")
    public Object measureExecutionTime(
            ProceedingJoinPoint joinPoint) throws Throwable {

        long start = System.currentTimeMillis();

        System.out.println("[AROUND] Before method execution");

        // Execute the original method
        Object result = joinPoint.proceed();

        long end = System.currentTimeMillis();

        System.out.println("[AROUND] After method execution");

        System.out.println("[AROUND] Execution time: "
                + (end - start) + " ms");

        return result;
    }
}