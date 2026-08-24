package com.vcarrin87.grpc_dynamo_example.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.vcarrin87.grpc.contracts.order.CreateOrderLineItemResponse;
import com.vcarrin87.grpc.contracts.order.ListOrderItemsResponse;
import com.vcarrin87.grpc.contracts.order.OrderServiceGrpc;
import com.vcarrin87.grpc_dynamo_example.models.EntityType;
import com.vcarrin87.grpc_dynamo_example.models.Keys;
import com.vcarrin87.order.models.OrderLineItemModel;

@ExtendWith(MockitoExtension.class)
class OrderItemsServiceTest {

    @Mock
    private OrderServiceGrpc.OrderServiceBlockingStub orderStub;

    @InjectMocks
    private OrderItemsService orderItemsService;

    @Test
    void createOrderItem_buildsKeysAndPersists() {
        UUID orderId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();

        OrderLineItemModel input = OrderLineItemModel.builder()
            .orderItemId(UUID.randomUUID())
                .orderId(orderId)
                .productId(productId)
                .quantity(3)
                .price(BigDecimal.valueOf(19.99))
                .build();
        com.vcarrin87.grpc.contracts.order.OrderLineItem created = com.vcarrin87.grpc.contracts.order.OrderLineItem.newBuilder()
            .setPKey(Keys.orderPk(orderId.toString()))
            .setEntityType(EntityType.ORDER_ITEM.name())
            .setOrderItemId(input.getOrderItemId().toString())
            .setOrderId(orderId.toString())
            .setProductId(productId.toString())
            .setQuantity(3)
            .setPrice(19.99)
            .build();
        when(orderStub.createOrderLineItem(org.mockito.ArgumentMatchers.any()))
            .thenReturn(CreateOrderLineItemResponse.newBuilder().setOrderItem(created).build());

        OrderLineItemModel saved = orderItemsService.createOrderItem(input);

        assertNotNull(saved.getOrderItemId());
        assertEquals(Keys.orderPk(orderId.toString()), saved.getPKey());
        assertEquals(EntityType.ORDER_ITEM.name(), saved.getEntityType());
        assertEquals(3, saved.getQuantity());
        verify(orderStub).createOrderLineItem(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void getAllOrderItems_returnsRepositoryItems() {
        List<OrderLineItemModel> expected = List.of(OrderLineItemModel.builder()
            .pKey("")
            .sKey("")
            .entityType("")
            .orderItemId(UUID.randomUUID())
            .quantity(0)
                .price(BigDecimal.valueOf(0.0))
            .build());
        when(orderStub.listOrderItems(org.mockito.ArgumentMatchers.any()))
            .thenReturn(ListOrderItemsResponse.newBuilder().addOrderItems(toProto(expected.get(0))).build());

        List<OrderLineItemModel> actual = orderItemsService.getAllOrderItems();

        assertEquals(expected, actual);
        verify(orderStub).listOrderItems(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void getOrderItemsByOrderId_returnsRepositoryItems() {
        UUID orderId = UUID.randomUUID();
        List<OrderLineItemModel> expected = List.of(OrderLineItemModel.builder().orderId(orderId).build());
        when(orderStub.listOrderItemsByOrder(org.mockito.ArgumentMatchers.any()))
            .thenReturn(ListOrderItemsResponse.newBuilder().addOrderItems(toProto(expected.get(0))).build());

        List<OrderLineItemModel> actual = orderItemsService.getOrderItemsByOrderId(orderId);

        assertFalse(actual.isEmpty());
        assertEquals(orderId, actual.get(0).getOrderId());
        verify(orderStub).listOrderItemsByOrder(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void getOrderItemsByOrderIds_aggregatesAcrossOrders() {
        UUID orderId1 = UUID.randomUUID();
        UUID orderId2 = UUID.randomUUID();
        OrderLineItemModel item1 = OrderLineItemModel.builder().orderId(orderId1).build();
        OrderLineItemModel item2 = OrderLineItemModel.builder().orderId(orderId2).build();

        when(orderStub.listOrderItemsByOrder(org.mockito.ArgumentMatchers.any()))
            .thenReturn(ListOrderItemsResponse.newBuilder().addOrderItems(toProto(item1)).build())
            .thenReturn(ListOrderItemsResponse.newBuilder().addOrderItems(toProto(item2)).build());

        List<OrderLineItemModel> actual = orderItemsService.getOrderItemsByOrderIds(List.of(orderId1, orderId2));

        assertEquals(2, actual.size());
        assertEquals(orderId1, actual.get(0).getOrderId());
        assertEquals(orderId2, actual.get(1).getOrderId());
    }

    @Test
    void getOrderItemsByOrderIds_whenEmptyList_returnsEmpty() {
        List<OrderLineItemModel> actual = orderItemsService.getOrderItemsByOrderIds(List.of());

        assertTrue(actual.isEmpty());
    }

    private static com.vcarrin87.grpc.contracts.order.OrderLineItem toProto(OrderLineItemModel item) {
        return com.vcarrin87.grpc.contracts.order.OrderLineItem.newBuilder()
                .setOrderItemId(item.getOrderItemId() == null ? "" : item.getOrderItemId().toString())
                .setOrderId(item.getOrderId() == null ? "" : item.getOrderId().toString())
                .setProductId(item.getProductId() == null ? "" : item.getProductId().toString())
                .setQuantity(item.getQuantity() == null ? 0 : item.getQuantity())
                .setPrice(item.getPrice() == null ? 0 : item.getPrice().doubleValue())
                .build();
    }
}
