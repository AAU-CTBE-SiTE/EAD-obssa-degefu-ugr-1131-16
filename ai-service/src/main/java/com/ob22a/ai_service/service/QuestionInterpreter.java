package com.ob22a.ai_service.service;

import com.ob22a.ai_service.dto.QuestionIntent;
import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Deterministic intent extraction.
 * The LLM is NOT used to invent SQL or choose database queries.
 * Only keyword/pattern matching decides which repository method runs.
 */
@Component
public class QuestionInterpreter {

    private static final Pattern CUSTOMER_ID = Pattern.compile("customer\\s+(\\d+)", Pattern.CASE_INSENSITIVE);
    private static final Pattern PRODUCT_NAME = Pattern.compile(
            "(samsung\\s*29|iphone\\s*16|dell\\s*laptop)",
            Pattern.CASE_INSENSITIVE
    );

    public InterpretedQuestion interpret(String question) {
        String normalized = question.toLowerCase(Locale.ROOT).trim();
        Long customerId = extractCustomerId(question);
        String productName = extractProductName(question);

        if (normalized.contains("most orders") || normalized.contains("placed the most")) {
            return new InterpretedQuestion(QuestionIntent.TOP_CUSTOMER_BY_ORDERS, customerId, productName);
        }

        if (normalized.contains("who ordered what") || normalized.contains("who ordered which")) {
            return new InterpretedQuestion(QuestionIntent.WHO_ORDERED_WHAT, customerId, productName);
        }

        if (customerId != null && (normalized.contains("how many order") || normalized.contains("order count")
                || normalized.contains("orders does") || normalized.contains("orders did"))) {
            return new InterpretedQuestion(QuestionIntent.ORDER_COUNT_BY_CUSTOMER, customerId, productName);
        }

        if (customerId != null && (normalized.contains("what did") || normalized.contains("which products")
                || normalized.contains("purchase") || normalized.contains("bought"))) {
            return new InterpretedQuestion(QuestionIntent.PRODUCTS_BY_CUSTOMER, customerId, productName);
        }

        if (productName != null && (normalized.contains("how many units") || normalized.contains("how many unit")
                || normalized.contains("quantity") || normalized.contains("were ordered"))) {
            return new InterpretedQuestion(QuestionIntent.QUANTITY_BY_PRODUCT, customerId, productName);
        }

        if (productName != null && (normalized.contains("who ordered") || normalized.contains("which customers")
                || normalized.contains("which customer"))) {
            return new InterpretedQuestion(QuestionIntent.CUSTOMERS_BY_PRODUCT, customerId, productName);
        }

        return new InterpretedQuestion(QuestionIntent.UNSUPPORTED, customerId, productName);
    }

    private Long extractCustomerId(String question) {
        Matcher matcher = CUSTOMER_ID.matcher(question);
        if (matcher.find()) {
            return Long.parseLong(matcher.group(1));
        }
        return null;
    }

    private String extractProductName(String question) {
        Matcher matcher = PRODUCT_NAME.matcher(question);
        if (matcher.find()) {
            String raw = matcher.group(1).replaceAll("\\s+", " ").trim();
            if (raw.equalsIgnoreCase("samsung 29") || raw.equalsIgnoreCase("samsung29")) {
                return "Samsung 29";
            }
            if (raw.toLowerCase(Locale.ROOT).contains("iphone")) {
                return "iPhone 16";
            }
            if (raw.toLowerCase(Locale.ROOT).contains("dell")) {
                return "Dell Laptop";
            }
            return raw;
        }
        return null;
    }
}
