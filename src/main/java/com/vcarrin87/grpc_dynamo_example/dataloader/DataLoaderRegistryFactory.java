package com.vcarrin87.grpc_dynamo_example.dataloader;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

import org.dataloader.DataLoader;
import org.dataloader.DataLoaderFactory;
import org.dataloader.DataLoaderOptions;
import org.dataloader.DataLoaderRegistry;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import com.vcarrin87.customer.models.CustomerItemModel;
import com.vcarrin87.order.models.OrderLineItemModel;
import com.vcarrin87.product.models.ProductItemModel;
import com.vcarrin87.grpc_dynamo_example.service.CustomerService;
import com.vcarrin87.grpc_dynamo_example.service.OrderItemsService;
import com.vcarrin87.grpc_dynamo_example.service.OrderService;
import com.vcarrin87.grpc_dynamo_example.service.ProductService;

import lombok.RequiredArgsConstructor;

/**
 * Factory that builds a {@link DataLoaderRegistry} populated with all application DataLoaders.
 *
 * <p>A new registry instance is created for every GraphQL request (via {@code DataLoaderConfig})
 * so that DataLoader's built-in result cache is request-scoped and does not bleed
 * between concurrent users.
 */
@Component
@RequiredArgsConstructor
public class DataLoaderRegistryFactory {

    /** Registry key used to look up the customer DataLoader from a {@link graphql.schema.DataFetchingEnvironment}. */
    public static final String CUSTOMER_LOADER = "customerLoader";

    /** Registry key for the DataLoader that resolves all products ordered by a customer. */
    public static final String CUSTOMER_PRODUCTS_LOADER = "customerProductsLoader";

    private final CustomerService customerService;
    private final OrderService orderService;
    private final OrderItemsService orderItemsService;
    private final ProductService productService;

    /**
     * Creates a new {@link DataLoaderRegistry} containing all registered DataLoaders.
     * Call this once per GraphQL request.
     *
     * @return a populated registry ready to attach to the GraphQL execution input
     */
    public DataLoaderRegistry create() {
        var registry = new DataLoaderRegistry();
        registry.register(CUSTOMER_LOADER, createCustomerDataLoader());
        registry.register(CUSTOMER_PRODUCTS_LOADER, createCustomerProductsDataLoader());
        return registry;
    }

    /**
     * Builds a mapped DataLoader that batches customer lookups by UUID.
     *
     * <p>The loader collects all customer IDs requested during a single GraphQL
     * execution, issues one {@link CustomerService#getCustomersByIds} call, and
     * returns results keyed by UUID. Customers not found in DynamoDB are absent
     * from the returned map, which causes the DataLoader to resolve {@code null}
     * for those keys.
     *
     * <p>Options:
     * <ul>
     *   <li>Max batch size: 50 IDs per round-trip.</li>
     *   <li>Context provider: propagates the current Spring Security context into
     *       async batch loader threads.</li>
     * </ul>
     *
     * @return a configured {@link DataLoader} keyed on customer UUID
     */
    private DataLoader<UUID, CustomerItemModel> createCustomerDataLoader() {
        return DataLoaderFactory.newMappedDataLoader(
            customerIds -> customerService
                .getCustomersByIds(List.copyOf(customerIds))
                .thenApply(customers -> {
                    Map<UUID, CustomerItemModel> customerMap = new HashMap<>();
                    for (CustomerItemModel customer : customers) {
                        if (customer != null && customer.getCustomerId() != null) {
                            customerMap.put(customer.getCustomerId(), customer);
                        }
                    }
                    return customerMap;
                }),
            DataLoaderOptions.newOptions()
                .setMaxBatchSize(50)
                .setBatchLoaderContextProvider(SecurityContextHolder::getContext)
                .build()
        );
    }

    /**
     * Builds a mapped DataLoader that resolves all distinct products ordered by a customer.
     *
     * <p>The batch function receives a set of customer IDs and for each:
     * <ol>
     *   <li>Fetches all orders for the customer.</li>
     *   <li>Fetches all order line items for those orders in a single pass.</li>
     *   <li>Collects distinct product IDs from the line items.</li>
     *   <li>Batch-fetches the product records.</li>
     * </ol>
     *
     * <p>This is most valuable when {@code CustomerItemModel.products} is resolved for many
     * customers in the same request (e.g. a customers list query), because all the
     * per-customer product lookups run in a single batch invocation rather than one-by-one.
     *
     * @return a configured {@link DataLoader} keyed on customer UUID, resolving to the
     *         list of distinct products that customer has ordered
     */
    private DataLoader<UUID, List<ProductItemModel>> createCustomerProductsDataLoader() {
        return DataLoaderFactory.newMappedDataLoader(
            customerIds -> CompletableFuture.supplyAsync(() -> {
                Map<UUID, List<ProductItemModel>> result = new HashMap<>();
                for (UUID customerId : customerIds) {
                    var orders = orderService.listOrdersForCustomer(customerId);
                    List<UUID> orderIds = orders.stream()
                            .map(o -> UUID.fromString(o.getOrderId()))
                            .collect(Collectors.toList());
                    List<OrderLineItemModel> lineItems = orderItemsService.getOrderItemsByOrderIds(orderIds);
                    List<UUID> productIds = lineItems.stream()
                            .map(OrderLineItemModel::getProductId)
                            .distinct()
                            .collect(Collectors.toList());
                    List<ProductItemModel> products = productService.getProductsByIds(productIds);
                    result.put(customerId, products);
                }
                return result;
            }),
            DataLoaderOptions.newOptions()
                .setMaxBatchSize(20)
                .setBatchLoaderContextProvider(SecurityContextHolder::getContext)
                .build()
        );
    }
}