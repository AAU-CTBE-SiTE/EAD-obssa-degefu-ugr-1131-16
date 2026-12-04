package com.ob22a.ai_service.service;

import com.ob22a.ai_service.dto.AskResponse;
import com.ob22a.ai_service.dto.QuestionIntent;
import com.ob22a.ai_service.exception.UnsupportedQuestionException;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class AiService {

    private final QuestionInterpreter questionInterpreter;
    private final OrderQueryService orderQueryService;
    private final AiAnswerService aiAnswerService;

    public AiService(
            QuestionInterpreter questionInterpreter,
            OrderQueryService orderQueryService,
            AiAnswerService aiAnswerService) {
        this.questionInterpreter = questionInterpreter;
        this.orderQueryService = orderQueryService;
        this.aiAnswerService = aiAnswerService;
    }

    public AskResponse ask(String question) {
        InterpretedQuestion interpreted = questionInterpreter.interpret(question);
        Map<String, Object> facts = resolveFacts(interpreted);

        String answer;
        if (interpreted.intent() == QuestionIntent.UNSUPPORTED) {
            answer = "That question is not supported yet. Try asking about order counts, purchases by customer, who ordered a product, or product quantities.";
        } else {
            answer = aiAnswerService.narrate(question, facts);
        }

        return new AskResponse(question, answer, interpreted.intent().name(), facts);
    }

    private Map<String, Object> resolveFacts(InterpretedQuestion interpreted) {
        return switch (interpreted.intent()) {
            case ORDER_COUNT_BY_CUSTOMER -> {
                requireCustomer(interpreted);
                yield orderQueryService.orderCountByCustomer(interpreted.customerId());
            }
            case PRODUCTS_BY_CUSTOMER -> {
                requireCustomer(interpreted);
                yield orderQueryService.productsByCustomer(interpreted.customerId());
            }
            case CUSTOMERS_BY_PRODUCT -> {
                requireProduct(interpreted);
                yield orderQueryService.customersByProduct(interpreted.productName());
            }
            case QUANTITY_BY_PRODUCT -> {
                requireProduct(interpreted);
                yield orderQueryService.quantityByProduct(interpreted.productName());
            }
            case TOP_CUSTOMER_BY_ORDERS -> orderQueryService.topCustomerByOrders();
            case WHO_ORDERED_WHAT -> orderQueryService.whoOrderedWhat();
            case UNSUPPORTED -> {
                Map<String, Object> data = new LinkedHashMap<>();
                data.put("supportedExamples", java.util.List.of(
                        "How many orders does customer 101 have?",
                        "What did customer 102 purchase?",
                        "Who ordered Samsung 29?",
                        "How many units of Samsung 29 were ordered?",
                        "Which products did customer 101 purchase?",
                        "Who ordered what?",
                        "Which customer placed the most orders?"
                ));
                yield data;
            }
        };
    }

    private void requireCustomer(InterpretedQuestion interpreted) {
        if (interpreted.customerId() == null) {
            throw new UnsupportedQuestionException(
                    "A customer id is required for this question (for example: customer 101)."
            );
        }
    }

    private void requireProduct(InterpretedQuestion interpreted) {
        if (interpreted.productName() == null || interpreted.productName().isBlank()) {
            throw new UnsupportedQuestionException(
                    "A known product name is required (Samsung 29, iPhone 16, or Dell Laptop)."
            );
        }
    }
}
