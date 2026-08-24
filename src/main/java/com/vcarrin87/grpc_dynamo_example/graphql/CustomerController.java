package com.vcarrin87.grpc_dynamo_example.graphql;

import java.util.UUID;
import java.util.stream.Collectors;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import org.dataloader.DataLoader;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;

import graphql.schema.DataFetchingEnvironment;

import com.vcarrin87.customer.models.CustomerItemModel;
import com.vcarrin87.grpc_dynamo_example.dataloader.DataLoaderRegistryFactory;
import com.vcarrin87.grpc_dynamo_example.models.CustomerFilterInput;
import com.vcarrin87.grpc_dynamo_example.models.CustomerPage;
import com.vcarrin87.grpc_dynamo_example.service.CustomerService;
import com.vcarrin87.grpc_dynamo_example.service.OrderService;
import com.vcarrin87.grpc_dynamo_example.service.PaymentService;
import com.vcarrin87.grpc.contracts.order.Order;
import com.vcarrin87.payment.models.PaymentItemModel;
import com.vcarrin87.product.models.ProductItemModel;

@Controller
public class CustomerController {

    private final CustomerService customerService;
    private final OrderService orderService;
    private final PaymentService paymentService;

    /**
     * Creates the GraphQL customer controller.
     *
     * @param customerService customer service
     * @param orderService order service
     * @param paymentService payment service
     */
    public CustomerController(CustomerService customerService, OrderService orderService, PaymentService paymentService) {
        this.customerService = customerService;
        this.orderService = orderService;
        this.paymentService = paymentService;
    }

    /**
     * Returns a customer profile by customer ID.
     *
     * @param customerId customer UUID
     * @return customer profile or null when not found
     */
    @PreAuthorize("hasAnyAuthority('SCOPE_ADMIN', 'SCOPE_USER')")
    @QueryMapping
    public CompletableFuture<CustomerItemModel> customer(@Argument UUID customerId, DataFetchingEnvironment env) {
        if (customerId == null) {
            return CompletableFuture.completedFuture(null);
        }

        DataLoader<UUID, CustomerItemModel> customerLoader = env.getDataLoader(DataLoaderRegistryFactory.CUSTOMER_LOADER);
        return customerLoader.load(customerId);
    }

    /**
     * Resolves orders for a single customer profile.
     *
     * @param customer customer profile source
     * @return matching order list
     */
    @PreAuthorize("hasAnyAuthority('SCOPE_ADMIN', 'SCOPE_USER')")
    @SchemaMapping(typeName = "CustomerItemModel", field = "orders")
    public List<Order> customerOrders(CustomerItemModel customer) {
        UUID customerId = customer.getCustomerId();
        return customerId == null ? List.of() : orderService.listOrdersForCustomer(customerId);
    }

    /**
     * Resolves payments for a single customer profile.
     *
     * @param customer customer profile source
     * @return matching payment list
     */
    @PreAuthorize("hasAnyAuthority('SCOPE_ADMIN', 'SCOPE_USER')")
    @SchemaMapping(typeName = "CustomerItemModel", field = "payments")
    public List<PaymentItemModel> customerPayments(CustomerItemModel customer) {
        UUID customerId = customer.getCustomerId();
        if (customerId == null) {
            return List.of();
        }
        List<Order> orders = orderService.listOrdersForCustomer(customerId);
        return paymentService.listPaymentsForOrderIds(orders.stream().map(Order::getOrderId)
                .filter(id -> id != null && !id.isBlank())
                .map(UUID::fromString)
                .collect(Collectors.toList()));
    }

    /**
     * Resolves all distinct products that a customer has ordered, using the
     * {@code customerProductsLoader} DataLoader for batched, request-scoped loading.
     *
     * @param customer customer profile source
     * @param env      GraphQL data fetching environment used to retrieve the DataLoader
     * @return future resolving to the list of ordered products, or an empty list when
     *         the customer has no orders or no matching products
     */
    @PreAuthorize("hasAnyAuthority('SCOPE_ADMIN', 'SCOPE_USER')")
    @SchemaMapping(typeName = "CustomerItemModel", field = "products")
    public CompletableFuture<List<ProductItemModel>> customerProducts(CustomerItemModel customer, DataFetchingEnvironment env) {
        UUID customerId = customer.getCustomerId();
        if (customerId == null) {
            return CompletableFuture.completedFuture(List.of());
        }
        DataLoader<UUID, List<ProductItemModel>> loader = env.getDataLoader(DataLoaderRegistryFactory.CUSTOMER_PRODUCTS_LOADER);
        return loader.load(customerId).thenApply(products -> products != null ? products : List.of());
    }

    /**
     * Returns all orders for a customer.
     *
     * @param customerId customer UUID
     * @return matching order list
     */
    @PreAuthorize("hasAnyAuthority('SCOPE_ADMIN', 'SCOPE_USER')")
    @QueryMapping
    public List<Order> ordersByCustomer(@Argument UUID customerId) {
        return orderService.listOrdersForCustomer(customerId);
    }

    /**
     * Returns all payments associated with a customer's orders.
     *
     * @param customerId customer UUID
     * @return matching payment list
     */
    @PreAuthorize("hasAnyAuthority('SCOPE_ADMIN', 'SCOPE_USER')")
    @QueryMapping
    public List<PaymentItemModel> paymentsByCustomer(@Argument UUID customerId) {
        List<Order> orders = orderService.listOrdersForCustomer(customerId);
        return paymentService.listPaymentsForOrderIds(orders.stream().map(Order::getOrderId)
                .filter(id -> id != null && !id.isBlank())
                .map(UUID::fromString)
                .collect(Collectors.toList()));
    }

    /**
     * Returns paginated customers with optional filters.
     *
     * @param pageSize requested page size
     * @param nextToken pagination cursor
     * @param filter optional customer filters
     * @return customer page result
     */
    @PreAuthorize("hasAnyAuthority('SCOPE_ADMIN', 'SCOPE_USER')")
    @QueryMapping
    public CustomerPage customers(@Argument Integer pageSize, @Argument String nextToken, @Argument CustomerFilterInput filter) {
        int effectivePageSize = pageSize == null || pageSize <= 0 ? 10 : pageSize;
        return customerService.getCustomers(effectivePageSize, nextToken, filter);
    }

    /**
     * Creates or updates a customer profile.
     *
     * @param customerInput customer payload
     * @return persisted customer
     */
    @PreAuthorize("hasAuthority('SCOPE_ADMIN')")
    @MutationMapping("customerUpsert")
    public CustomerItemModel createCustomer(@Argument("customer") CustomerItemModel customerInput) {
        return customerService.createCustomer(customerInput);
    }

    /**
     * Deletes a customer and all related orders and payments atomically.
     *
     * @param customerId customer UUID to delete
     * @return confirmation message
     */
    @PreAuthorize("hasAuthority('SCOPE_ADMIN')")
    @MutationMapping
    public String deleteCustomer(@Argument UUID customerId) {
        customerService.deleteCustomer(customerId);
        return String.format("Customer %s deleted successfully", customerId);
    }
}
