package com.ob22a.bank.graphql;

import com.ob22a.bank.security.RequestContext;
import org.springframework.graphql.server.WebGraphQlInterceptor;
import org.springframework.graphql.server.WebGraphQlRequest;
import org.springframework.graphql.server.WebGraphQlResponse;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.UUID;

@Component
public class GraphQlAuthInterceptor implements WebGraphQlInterceptor {

    @Override
    public Mono<WebGraphQlResponse> intercept(WebGraphQlRequest request, Chain chain) {
        String userId = request.getHeaders().getFirst("X-User-Id");
        String requestId = request.getHeaders().getFirst("X-Request-ID");
        if (requestId == null || requestId.isBlank()) {
            requestId = UUID.randomUUID().toString();
        }

        if (userId == null || userId.isBlank()) {
            return Mono.error(new IllegalArgumentException("X-User-Id header is required for GraphQL"));
        }

        RequestContext.setUserId(userId);
        RequestContext.setRequestId(requestId);
        return chain.next(request).doFinally(signal -> RequestContext.clear());
    }
}
