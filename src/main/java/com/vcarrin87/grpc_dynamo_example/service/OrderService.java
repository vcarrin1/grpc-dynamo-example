package com.vcarrin87.grpc_dynamo_example.service;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.vcarrin87.grpc.contracts.order.CreateOrderRequest;
import com.vcarrin87.grpc.contracts.order.DeleteOrderRequest;
import com.vcarrin87.grpc.contracts.order.ListOrdersByCustomerRequest;
import com.vcarrin87.grpc.contracts.order.Order;
import com.vcarrin87.grpc.contracts.order.OrderServiceGrpc;

import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;

@Service
public class OrderService {

    private final OrderServiceGrpc.OrderServiceBlockingStub orderStub;

    public OrderService(OrderServiceGrpc.OrderServiceBlockingStub orderStub) {
        this.orderStub = orderStub;
    }

    public List<Order> listOrdersForCustomer(UUID customerId) {
        return orderStub.listOrdersByCustomer(
                        ListOrdersByCustomerRequest.newBuilder().setCustomerId(customerId.toString()).build())
                .getOrdersList();
    }

    public Order createOrder(Order orderInput) {
        var response = orderStub.createOrder(CreateOrderRequest.newBuilder().setOrder(orderInput).build());
        return response.getOrder();
    }

    public void deleteOrder(UUID orderId, UUID customerId) {
        orderStub.deleteOrder(
                DeleteOrderRequest.newBuilder().setOrderId(orderId.toString()).setCustomerId(customerId.toString()).build());
    }

    public List<TransactWriteItem> buildDeleteOperationsForCustomer(UUID customerId, List<Order> orders) {
        return List.of();
    }
}
