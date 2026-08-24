package com.vcarrin87.grpc_dynamo_example.graphql;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.vcarrin87.grpc_dynamo_example.service.OrderService;
import com.vcarrin87.grpc.contracts.order.Order;

@ExtendWith(MockitoExtension.class)
class OrderControllerTest {

    @Mock
    private OrderService orderService;

    @InjectMocks
    private OrderController orderController;

    @Test
    void createOrder_returnsServiceResult() {
        Order input = Order.newBuilder().setCustomerId(UUID.randomUUID().toString()).build();
        Order saved = Order.newBuilder().setOrderId(UUID.randomUUID().toString()).build();
        when(orderService.createOrder(input)).thenReturn(saved);

        Order result = orderController.createOrder(input);

        assertEquals(saved, result);
    }

    @Test
    void deleteOrder_callsServiceAndReturnsMessage() {
        UUID orderId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();

        String result = orderController.deleteOrder(orderId, customerId);

        verify(orderService).deleteOrder(orderId, customerId);
        assertEquals(String.format("Order %s deleted successfully", orderId), result);
    }
}
