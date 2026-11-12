package com.example.aop_practice.aspect;

import com.example.aop_practice.service.StudentService;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.*;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Aspect
@Component
@Order(2)
public class LoggingAspect {

    @Pointcut("execution(* com.example.aop_practice.service.*.*(..))")
    public void studentServiceMethods() {
    }

    // BEFORE ADVICE
    @Before("studentServiceMethods()")
    public void logBefore(JoinPoint joinPoint) {

        System.out.println("[BEFORE] Method: "
                + joinPoint.getSignature().getName());

        System.out.println("[BEFORE] Arguments: "
                + java.util.Arrays.toString(joinPoint.getArgs()));
    }

    @Before("withinServicePackage()")
    public void logServicePackageMethods(JoinPoint jp) {
        System.out.println("[WITHIN] Executing: " +
                jp.getSignature().getName());
    }

    @Before("studentServiceMethods() && methodsWithStringArgument()")
    public void logStringArgumentMethods(JoinPoint jp) {
        System.out.println("[ARGS] String argument passed to: " +
                jp.getSignature().getName());
    }

    @Before("studentServiceTarget()")
    public void logStudentServiceTarget(JoinPoint jp) {
        System.out.println("[TARGET] Target is StudentService");
    }

    @Before("studentServiceProxy()")
    public void logStudentServiceProxy(JoinPoint jp) {
        System.out.println("[THIS] Proxy is StudentService");
    }

    // AFTER RETURNING ADVICE
    @AfterReturning(
            pointcut = "execution(* com.example.aop_practice.service.StudentService.getStudent(..))",
            returning = "result"
    )
    public void logAfterReturning(JoinPoint joinPoint, Object result) {

        System.out.println("[AFTER RETURNING] Method: " + joinPoint.getSignature().getName());
        System.out.println("[AFTER RETURNING] Result: " + result);
    }

    // AFTER THROWING ADVICE
    @AfterThrowing(
            pointcut = "execution(* com.example.aop_practice.service.StudentService.riskyOperation(..))",
            throwing = "exception"
    )
    public void logAfterThrowing(
            JoinPoint joinPoint,
            Throwable exception) {

        System.out.println("[AFTER THROWING] Method: " + joinPoint.getSignature().getName());
        System.out.println("[AFTER THROWING] Exception: " + exception.getMessage());
    }

    // AFTER ADVICE
    @After("execution(* com.example.aop_practice.service.StudentService.deleteStudent(..))")
    public void logAfter(JoinPoint joinPoint) {

        System.out.println("[AFTER] Method completed: "
                + joinPoint.getSignature().getName());
    }

    @Pointcut("within(com.example.aop_practice.service..*)")
    public void withinServicePackage() {
    }

    @Pointcut("args(String)")
    public void methodsWithStringArgument() {
    }

    @Pointcut("target(com.example.aop_practice.service.StudentService)")
    public void studentServiceTarget() {
    }

    @Pointcut("this(com.example.aop_practice.service.StudentService)")
    public void studentServiceProxy() {
    }
}