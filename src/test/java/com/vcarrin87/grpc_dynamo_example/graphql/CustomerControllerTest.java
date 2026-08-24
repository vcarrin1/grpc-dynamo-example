package com.vcarrin87.grpc_dynamo_example.graphql;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.concurrent.CompletableFuture;
import java.util.List;
import java.util.UUID;

import org.dataloader.DataLoader;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import graphql.schema.DataFetchingEnvironment;

import com.vcarrin87.customer.models.CustomerItemModel;
import com.vcarrin87.grpc_dynamo_example.dataloader.DataLoaderRegistryFactory;
import com.vcarrin87.grpc_dynamo_example.service.CustomerService;
import com.vcarrin87.grpc.contracts.order.Order;
import com.vcarrin87.payment.models.PaymentItemModel;
import com.vcarrin87.product.models.ProductItemModel;
import com.vcarrin87.grpc_dynamo_example.service.OrderService;
import com.vcarrin87.grpc_dynamo_example.service.PaymentService;

@ExtendWith(MockitoExtension.class)
class CustomerControllerTest {

    @Mock
    private CustomerService customerService;

    @Mock
    private OrderService orderService;

    @Mock
    private PaymentService paymentService;

    @Mock
    private DataLoader<UUID, CustomerItemModel> customerLoader;

    @Mock
    private DataFetchingEnvironment dataFetchingEnvironment;

    @InjectMocks
    private CustomerController customerController;

    @Test
    void customer_whenNotFound_returnsNull() {
        UUID customerId = UUID.randomUUID();
        when(dataFetchingEnvironment.<UUID, CustomerItemModel>getDataLoader(DataLoaderRegistryFactory.CUSTOMER_LOADER))
                .thenReturn(customerLoader);
        when(customerLoader.load(customerId)).thenReturn(CompletableFuture.completedFuture(null));

        assertNull(customerController.customer(customerId, dataFetchingEnvironment).join());
    }

    @Test
    void ordersByCustomer_returnsOrders() {
        UUID customerId = UUID.randomUUID();
        List<Order> expected = List.of(Order.newBuilder().setOrderId(UUID.randomUUID().toString()).build());
        when(orderService.listOrdersForCustomer(customerId)).thenReturn(expected);

        CustomerItemModel customer = CustomerItemModel.builder().customerId(customerId).build();
        List<Order> actual = customerController.customerOrders(customer);

        assertEquals(expected, actual);
    }

    @Test
    void paymentsByCustomer_usesOrderIds() {
        UUID customerId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        List<Order> orders = List.of(Order.newBuilder().setOrderId(orderId.toString()).build());
        CustomerItemModel customer = CustomerItemModel.builder().customerId(customerId).build();
        List<PaymentItemModel> payments = List.of(PaymentItemModel.builder().paymentId(UUID.randomUUID()).orderId(orderId).build());

        when(orderService.listOrdersForCustomer(customerId)).thenReturn(orders);
        when(paymentService.listPaymentsForOrderIds(List.of(orderId))).thenReturn(payments);

        List<PaymentItemModel> actual = customerController.customerPayments(customer);

        assertEquals(payments, actual);
    }

    @Test
    void customerUpsert_returnsServiceResult() {
        CustomerItemModel input = CustomerItemModel.builder().name("Jane").build();
        when(customerService.createCustomer(input)).thenReturn(input);

        CustomerItemModel actual = customerController.createCustomer(input);

        assertEquals(input, actual);
    }

    @Test
    void deleteCustomer_callsServiceAndReturnsMessage() {
        UUID customerId = UUID.randomUUID();

        String actual = customerController.deleteCustomer(customerId);

        verify(customerService).deleteCustomer(customerId);
        assertEquals(String.format("Customer %s deleted successfully", customerId), actual);
    }

    @Test
    @SuppressWarnings("unchecked")
    void customerProducts_loadsProductsViaDataLoader() {
        UUID customerId = UUID.randomUUID();
        CustomerItemModel customer = CustomerItemModel.builder().customerId(customerId).build();
        List<ProductItemModel> expectedProducts = List.of(
                ProductItemModel.builder().productId(UUID.randomUUID()).name("Widget").build());

        DataLoader<UUID, List<ProductItemModel>> productsLoader = mock(DataLoader.class);
        when(dataFetchingEnvironment.<UUID, List<ProductItemModel>>getDataLoader(DataLoaderRegistryFactory.CUSTOMER_PRODUCTS_LOADER))
                .thenReturn(productsLoader);
        when(productsLoader.load(customerId))
                .thenReturn(CompletableFuture.completedFuture(expectedProducts));

        List<ProductItemModel> actual = customerController.customerProducts(customer, dataFetchingEnvironment).join();

        assertEquals(expectedProducts, actual);
    }

    @Test
    void customerProducts_whenNullCustomerId_returnsEmptyList() {
        CustomerItemModel customer = CustomerItemModel.builder().build(); // no customerId

        List<ProductItemModel> actual = customerController.customerProducts(customer, dataFetchingEnvironment).join();

        assertTrue(actual.isEmpty());
    }

    @Test
    @SuppressWarnings("unchecked")
    void customerProducts_whenLoaderReturnsNull_returnsEmptyList() {
        UUID customerId = UUID.randomUUID();
        CustomerItemModel customer = CustomerItemModel.builder().customerId(customerId).build();

        DataLoader<UUID, List<ProductItemModel>> productsLoader = mock(DataLoader.class);
        when(dataFetchingEnvironment.<UUID, List<ProductItemModel>>getDataLoader(DataLoaderRegistryFactory.CUSTOMER_PRODUCTS_LOADER))
                .thenReturn(productsLoader);
        when(productsLoader.load(customerId)).thenReturn(CompletableFuture.completedFuture(null));

        List<ProductItemModel> actual = customerController.customerProducts(customer, dataFetchingEnvironment).join();

        assertTrue(actual.isEmpty());
    }
}
