package com.example.aop_practice.aspect;

import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.*;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Aspect
@Component
@Order(3)
public class AuditAspect {

    @Before("@annotation(com.example.aop_practice.annotation.TrackExecution)")
    public void auditMethod(JoinPoint joinPoint) {

        System.out.println("[AUDIT] Special method accessed: "
                + joinPoint.getSignature().getName());
    }

    @AfterReturning("@annotation(com.example.aop_practice.annotation.TrackExecution)")
    public void auditCompletion(JoinPoint joinPoint) {

        System.out.println("[AUDIT] Special method completed: "
                + joinPoint.getSignature().getName());
    }
}
