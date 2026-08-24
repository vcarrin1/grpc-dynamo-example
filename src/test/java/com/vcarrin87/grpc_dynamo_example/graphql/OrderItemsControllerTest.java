package com.vcarrin87.grpc_dynamo_example.graphql;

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

import com.vcarrin87.grpc_dynamo_example.service.OrderItemsService;
import com.vcarrin87.order.models.OrderLineItemModel;

@ExtendWith(MockitoExtension.class)
class OrderItemsControllerTest {

    @Mock
    private OrderItemsService orderItemsService;

    @InjectMocks
    private OrderItemsController orderItemsController;

    @Test
    void createOrderItem_returnsServiceResult() {
        OrderLineItemModel input = OrderLineItemModel.builder().orderId(UUID.randomUUID()).build();
        when(orderItemsService.createOrderItem(input)).thenReturn(input);

        OrderLineItemModel result = orderItemsController.createOrderItem(input);

        assertEquals(input, result);
    }

    @Test
    void orderItems_returnsAll() {
        List<OrderLineItemModel> expected = List.of(OrderLineItemModel.builder().orderItemId(UUID.randomUUID()).build());
        when(orderItemsService.getAllOrderItems()).thenReturn(expected);

        List<OrderLineItemModel> result = orderItemsController.orderItems();

        assertEquals(expected, result);
    }

    @Test
    void orderItemsByOrder_returnsFilteredItems() {
        UUID orderId = UUID.randomUUID();
        List<OrderLineItemModel> expected = List.of(OrderLineItemModel.builder().orderId(orderId).build());
        when(orderItemsService.getOrderItemsByOrderId(orderId)).thenReturn(expected);

        List<OrderLineItemModel> result = orderItemsController.orderItemsByOrder(orderId);

        assertEquals(expected, result);
        verify(orderItemsService).getOrderItemsByOrderId(orderId);
    }
}
