package com.vcarrin87.grpc_dynamo_example.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.vcarrin87.grpc.contracts.order.CreateOrderRequest;
import com.vcarrin87.grpc.contracts.order.CreateOrderResponse;
import com.vcarrin87.grpc.contracts.order.DeleteOrderRequest;
import com.vcarrin87.grpc.contracts.order.ListOrdersByCustomerRequest;
import com.vcarrin87.grpc.contracts.order.ListOrdersByCustomerResponse;
import com.vcarrin87.grpc.contracts.order.Order;
import com.vcarrin87.grpc.contracts.order.OrderServiceGrpc;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderServiceGrpc.OrderServiceBlockingStub orderStub;

    @InjectMocks
    private OrderService orderService;

    @Test
    void listOrdersForCustomer_returnsGrpcOrders() {
        UUID customerId = UUID.randomUUID();
        Order expected = Order.newBuilder().setOrderId(UUID.randomUUID().toString()).setCustomerId(customerId.toString()).build();
        when(orderStub.listOrdersByCustomer(ListOrdersByCustomerRequest.newBuilder().setCustomerId(customerId.toString()).build()))
                .thenReturn(ListOrdersByCustomerResponse.newBuilder().addOrders(expected).build());

        List<Order> actual = orderService.listOrdersForCustomer(customerId);

        assertEquals(List.of(expected), actual);
    }

    @Test
    void createOrder_returnsCreatedOrder() {
        Order input = Order.newBuilder().setCustomerId(UUID.randomUUID().toString()).setOrderStatus("CREATED").build();
        Order created = Order.newBuilder()
                .setOrderId(UUID.randomUUID().toString())
                .setCustomerId(input.getCustomerId())
                .setOrderStatus(input.getOrderStatus())
                .build();
        when(orderStub.createOrder(CreateOrderRequest.newBuilder().setOrder(input).build())).thenReturn(CreateOrderResponse.newBuilder().setOrder(created).build());

        Order actual = orderService.createOrder(input);

        assertEquals(created, actual);
    }

    @Test
    void deleteOrder_callsGrpcDelete() {
        UUID orderId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();

        orderService.deleteOrder(orderId, customerId);

        verify(orderStub).deleteOrder(DeleteOrderRequest.newBuilder().setOrderId(orderId.toString()).setCustomerId(customerId.toString()).build());
    }
}
