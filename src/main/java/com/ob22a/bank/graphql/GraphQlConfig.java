package com.ob22a.bank.graphql;

import graphql.analysis.MaxQueryDepthInstrumentation;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.graphql.GraphQlSourceBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GraphQlConfig {

    @Bean
    MaxQueryDepthInstrumentation maxQueryDepthInstrumentation(
            @Value("${app.graphql.max-depth:7}") int maxDepth) {
        return new MaxQueryDepthInstrumentation(maxDepth);
    }

    @Bean
    GraphQlSourceBuilderCustomizer depthLimitCustomizer(MaxQueryDepthInstrumentation instrumentation) {
        return builder -> builder.configureGraphQl(graphQlBuilder ->
                graphQlBuilder.instrumentation(instrumentation));
    }
}

