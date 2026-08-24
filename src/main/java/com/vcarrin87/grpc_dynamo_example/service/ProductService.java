package com.vcarrin87.grpc_dynamo_example.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.vcarrin87.grpc_dynamo_example.models.ProductAggregate;
import com.vcarrin87.order.models.OrderLineItemModel;
import com.vcarrin87.product.models.ProductItemModel;
import com.vcarrin87.grpc.contracts.inventory.InventoryServiceGrpc;
import com.vcarrin87.grpc.contracts.inventory.ListInStockRequest;
import com.vcarrin87.grpc.contracts.order.ListOrderItemsByProductRequest;
import com.vcarrin87.grpc.contracts.order.OrderServiceGrpc;
import com.vcarrin87.grpc.contracts.product.DeleteProductRequest;
import com.vcarrin87.grpc.contracts.product.GetProductRequest;
import com.vcarrin87.grpc.contracts.product.ListAllProductsRequest;
import com.vcarrin87.grpc.contracts.product.ListProductsRequest;
import com.vcarrin87.grpc.contracts.product.Product;
import com.vcarrin87.grpc.contracts.product.ProductServiceGrpc;
import com.vcarrin87.grpc.contracts.product.UpsertProductRequest;

@Service
public class ProductService {

    private final ProductServiceGrpc.ProductServiceBlockingStub productStub;
    private final InventoryServiceGrpc.InventoryServiceBlockingStub inventoryStub;
    private final OrderServiceGrpc.OrderServiceBlockingStub orderStub;

    public ProductService(
            ProductServiceGrpc.ProductServiceBlockingStub productStub,
            InventoryServiceGrpc.InventoryServiceBlockingStub inventoryStub,
            OrderServiceGrpc.OrderServiceBlockingStub orderStub) {
        this.productStub = productStub;
        this.inventoryStub = inventoryStub;
        this.orderStub = orderStub;
    }

    public ProductItemModel createProduct(ProductItemModel product) {
        return fromProto(productStub.upsertProduct(UpsertProductRequest.newBuilder().setProduct(toProto(product)).build()).getProduct());
    }

    public ProductItemModel getProductById(UUID id) {
        var response = productStub.getProduct(GetProductRequest.newBuilder().setProductId(id.toString()).build());
        return response.hasProduct() ? fromProto(response.getProduct()) : null;
    }

    public ProductItemModel updateProduct(ProductItemModel product) {
        ProductItemModel existing = getProductById(product.getProductId());
        if (existing == null) {
            return null;
        }
        ProductItemModel merged = ProductItemModel.builder()
                .productId(existing.getProductId())
                .name(product.getName() != null ? product.getName() : existing.getName())
                .description(product.getDescription() != null ? product.getDescription() : existing.getDescription())
                .price(product.getPrice() != null ? product.getPrice() : existing.getPrice())
                .build();
        return createProduct(merged);
    }

    public List<ProductItemModel> getProductsByIds(List<UUID> productIds) {
        if (productIds == null || productIds.isEmpty()) {
            return List.of();
        }
        return productStub.listProducts(ListProductsRequest.newBuilder().addAllProductIds(productIds.stream().map(UUID::toString).toList()).build())
                .getProductsList().stream().map(ProductService::fromProto).toList();
    }

    public boolean deleteProduct(UUID id) {
        return productStub.deleteProduct(DeleteProductRequest.newBuilder().setProductId(id.toString()).build()).getDeleted();
    }

    public List<ProductItemModel> getAllProducts() {
        return productStub.listAllProducts(ListAllProductsRequest.newBuilder().build()).getProductsList().stream()
                .map(ProductService::fromProto)
                .toList();
    }

    public ProductAggregate getProductWithOrderItems(UUID productId) {
        ProductItemModel product = getProductById(productId);
        if (product == null) {
            return null;
        }
        List<OrderLineItemModel> orderItems = orderStub.listOrderItemsByProduct(
            ListOrderItemsByProductRequest.newBuilder().setProductId(productId.toString()).build())
            .getOrderItemsList().stream()
            .map(item -> OrderLineItemModel.builder()
                .pKey(item.getPKey())
                .sKey(item.getSKey())
                .entityType(item.getEntityType())
                .orderItemId(item.getOrderItemId().isBlank() ? null : UUID.fromString(item.getOrderItemId()))
                .orderId(item.getOrderId().isBlank() ? null : UUID.fromString(item.getOrderId()))
                .productId(item.getProductId().isBlank() ? null : UUID.fromString(item.getProductId()))
                .quantity(item.getQuantity())
                .price(BigDecimal.valueOf(item.getPrice()))
                .build())
            .toList();
        return ProductAggregate.builder().product(product).orderItems(orderItems).build();
    }

    public List<ProductItemModel> getProductsInStock() {
        List<UUID> productIds = inventoryStub.listInStock(ListInStockRequest.newBuilder().build())
                .getInventoryItemsList().stream()
                .map(i -> UUID.fromString(i.getProductId()))
                .toList();
        return getProductsByIds(productIds);
    }

    private static Product toProto(ProductItemModel item) {
        Product.Builder builder = Product.newBuilder()
                .setProductId(item.getProductId() == null ? "" : item.getProductId().toString())
                .setName(item.getName() == null ? "" : item.getName())
                .setDescription(item.getDescription() == null ? "" : item.getDescription());
        if (item.getPrice() != null) {
            builder.setPrice(item.getPrice().doubleValue());
        }
        return builder.build();
    }

    private static ProductItemModel fromProto(Product product) {
        return ProductItemModel.builder()
                .productId(product.getProductId().isBlank() ? null : UUID.fromString(product.getProductId()))
                .name(product.getName())
                .description(product.getDescription())
                .price(BigDecimal.valueOf(product.getPrice()))
                .build();
    }
}
