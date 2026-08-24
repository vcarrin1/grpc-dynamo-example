package com.vcarrin87.grpc_dynamo_example.service;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.vcarrin87.grpc.contracts.order.CreateOrderLineItemRequest;
import com.vcarrin87.grpc.contracts.order.OrderLineItem.Builder;
import com.vcarrin87.grpc.contracts.order.OrderServiceGrpc;
import com.vcarrin87.order.models.OrderLineItemModel;

import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public class OrderItemsService {

    private final OrderServiceGrpc.OrderServiceBlockingStub orderStub;

    /**
     * Creates the order items service.
     *
     * @param orderStub order gRPC client
     */
    public OrderItemsService(OrderServiceGrpc.OrderServiceBlockingStub orderStub) {
        this.orderStub = orderStub;
    }

    /**
     * Creates a new order item.
     *
     * @param orderItemInput order item payload
     * @return persisted order item
     */
    public OrderLineItemModel createOrderItem(OrderLineItemModel orderItemInput) {
        var response = orderStub.createOrderLineItem(CreateOrderLineItemRequest.newBuilder()
            .setOrderItem(toProto(orderItemInput))
            .build());
        OrderLineItemModel created = fromProto(response.getOrderItem());
        log.info("Order item created: {}", created);
        return created;
    }

    /**
     * Returns all order items.
     *
     * @return all order items
     */
    public List<OrderLineItemModel> getAllOrderItems() {
        List<OrderLineItemModel> allOrderItems = orderStub.listOrderItems(com.google.protobuf.Empty.getDefaultInstance())
            .getOrderItemsList().stream().map(OrderItemsService::fromProto).toList();
        log.info("Retrieved all order items: {}", allOrderItems);
        return allOrderItems;
    }

    /**
     * Returns order items for a list of order IDs in a single pass.
     *
     * @param orderIds order UUIDs to fetch line items for
     * @return combined list of order items for all supplied orders
     */
    public List<OrderLineItemModel> getOrderItemsByOrderIds(List<UUID> orderIds) {
        return orderIds.stream().flatMap(orderId -> getOrderItemsByOrderId(orderId).stream()).collect(Collectors.toList());
    }

    /**
     * Returns order items by order ID.
     *
     * @param orderId order UUID
     * @return matching order items
     */
    public List<OrderLineItemModel> getOrderItemsByOrderId(UUID orderId) {
        List<OrderLineItemModel> orderItems = orderStub.listOrderItemsByOrder(
            com.vcarrin87.grpc.contracts.order.ListOrderItemsByOrderRequest.newBuilder()
                .setOrderId(orderId.toString()).build())
            .getOrderItemsList().stream().map(OrderItemsService::fromProto).toList();
        if (orderItems != null && !orderItems.isEmpty()) {
            log.info("Order items found for order ID {}: {}", orderId, orderItems);
        } else {
            log.warn("No order items found for order ID {}", orderId);
        }
        return orderItems;
    }

    private static com.vcarrin87.grpc.contracts.order.OrderLineItem toProto(OrderLineItemModel item) {
        Builder builder = com.vcarrin87.grpc.contracts.order.OrderLineItem.newBuilder()
                .setOrderItemId(item.getOrderItemId() == null ? "" : item.getOrderItemId().toString())
                .setOrderId(item.getOrderId().toString())
                .setProductId(item.getProductId().toString())
                .setQuantity(item.getQuantity())
                .setPrice(item.getPrice().doubleValue());
        return builder.build();
    }

    private static OrderLineItemModel fromProto(com.vcarrin87.grpc.contracts.order.OrderLineItem item) {
        return OrderLineItemModel.builder()
                .pKey(item.getPKey())
                .sKey(item.getSKey())
                .entityType(item.getEntityType())
                .orderItemId(item.getOrderItemId().isBlank() ? null : UUID.fromString(item.getOrderItemId()))
                .orderId(item.getOrderId().isBlank() ? null : UUID.fromString(item.getOrderId()))
                .productId(item.getProductId().isBlank() ? null : UUID.fromString(item.getProductId()))
                .quantity(item.getQuantity())
                .price(java.math.BigDecimal.valueOf(item.getPrice()))
                .build();
    }
}
