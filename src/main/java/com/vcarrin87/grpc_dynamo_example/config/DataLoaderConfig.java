package com.vcarrin87.grpc_dynamo_example.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.graphql.server.WebGraphQlInterceptor;
import org.springframework.graphql.server.WebGraphQlRequest;
import org.springframework.graphql.server.WebGraphQlResponse;

import com.vcarrin87.grpc_dynamo_example.dataloader.DataLoaderRegistryFactory;

import reactor.core.publisher.Mono;

/**
 * GraphQL request interceptor that attaches a fresh {@link org.dataloader.DataLoaderRegistry}
 * to every incoming execution.
 *
 * <p>Spring for GraphQL calls {@link #intercept} before field resolution begins.
 * Injecting the registry here makes all registered loaders available to resolvers
 * via {@link graphql.schema.DataFetchingEnvironment#getDataLoader(String)}.
 * A new registry is created per request so that DataLoader's built-in cache
 * is scoped to a single request and never leaks across requests.
 */
@Configuration
public class DataLoaderConfig implements WebGraphQlInterceptor {

    private final DataLoaderRegistryFactory dataLoaderRegistryFactory;

    public DataLoaderConfig(DataLoaderRegistryFactory dataLoaderRegistryFactory) {
        this.dataLoaderRegistryFactory = dataLoaderRegistryFactory;
    }

    /**
     * Attaches a new {@link org.dataloader.DataLoaderRegistry} to the GraphQL execution input
     * before passing the request down the interceptor chain.
     *
     * @param request the incoming GraphQL-over-HTTP request
     * @param chain   the remaining interceptor chain
     * @return the response produced by the chain
     */
    @Override
    public Mono<WebGraphQlResponse> intercept(WebGraphQlRequest request, Chain chain) {
        request.configureExecutionInput((executionInput, builder) -> builder
                .dataLoaderRegistry(dataLoaderRegistryFactory.create())
                .build());

        return chain.next(request);
    }
}
