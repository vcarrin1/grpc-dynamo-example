package com.vcarrin87.grpc_dynamo_example.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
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

import com.vcarrin87.grpc_dynamo_example.models.ProductAggregate;
import com.vcarrin87.grpc.contracts.inventory.InventoryServiceGrpc;
import com.vcarrin87.grpc.contracts.inventory.ListInStockResponse;
import com.vcarrin87.grpc.contracts.order.ListOrderItemsResponse;
import com.vcarrin87.grpc.contracts.order.OrderServiceGrpc;
import com.vcarrin87.grpc.contracts.product.DeleteProductResponse;
import com.vcarrin87.grpc.contracts.product.GetProductResponse;
import com.vcarrin87.grpc.contracts.product.ListAllProductsResponse;
import com.vcarrin87.grpc.contracts.product.ListProductsResponse;
import com.vcarrin87.grpc.contracts.product.Product;
import com.vcarrin87.grpc.contracts.product.ProductServiceGrpc;
import com.vcarrin87.grpc.contracts.product.UpsertProductResponse;
import com.vcarrin87.order.models.OrderLineItemModel;
import com.vcarrin87.product.models.ProductItemModel;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductServiceGrpc.ProductServiceBlockingStub productStub;

    @Mock
    private InventoryServiceGrpc.InventoryServiceBlockingStub inventoryStub;

    @Mock
    private OrderServiceGrpc.OrderServiceBlockingStub orderStub;

    @InjectMocks
    private ProductService productService;

    @Test
    void createProduct_mapsGrpcResponse() {
        UUID productId = UUID.randomUUID();
        Product responseProduct = Product.newBuilder()
                .setProductId(productId.toString())
                .setName("Laptop")
                .setPrice(1999)
                .build();
        when(productStub.upsertProduct(any())).thenReturn(UpsertProductResponse.newBuilder().setProduct(responseProduct).build());

        ProductItemModel saved = productService.createProduct(ProductItemModel.builder().name("Laptop").price(BigDecimal.valueOf(1999)).build());

        assertEquals("Laptop", saved.getName());
        assertEquals(productId, saved.getProductId());
        assertEquals(BigDecimal.valueOf(1999.0), saved.getPrice());
    }

    @Test
    void updateProduct_whenMissing_returnsNull() {
        UUID productId = UUID.randomUUID();
        when(productStub.getProduct(any())).thenReturn(GetProductResponse.newBuilder().build());

        ProductItemModel updated = productService.updateProduct(ProductItemModel.builder().productId(productId).name("New").build());

        assertNull(updated);
    }

    @Test
    void getProductWithOrderItems_buildsAggregate() {
        UUID productId = UUID.randomUUID();
        OrderLineItemModel item = OrderLineItemModel.builder().productId(productId).build();
        when(productStub.getProduct(any())).thenReturn(
                GetProductResponse.newBuilder().setProduct(Product.newBuilder().setProductId(productId.toString()).setName("A").build()).build());
        when(orderStub.listOrderItemsByProduct(any())).thenReturn(ListOrderItemsResponse.newBuilder()
            .addOrderItems(com.vcarrin87.grpc.contracts.order.OrderLineItem.newBuilder()
                .setProductId(productId.toString())
                .build())
            .build());

        ProductAggregate aggregate = productService.getProductWithOrderItems(productId);

        assertEquals(productId, aggregate.getProduct().getProductId());
        assertEquals(1, aggregate.getOrderItems().size());
        verify(orderStub).listOrderItemsByProduct(any());
    }

    @Test
    void getProductsInStock_filtersProductsByInventory() {
        UUID idInStock = UUID.randomUUID();

        when(inventoryStub.listInStock(any())).thenReturn(ListInStockResponse.newBuilder()
                .addInventoryItems(com.vcarrin87.grpc.contracts.inventory.InventoryItem.newBuilder()
                        .setProductId(idInStock.toString())
                        .setStockLevel(1)
                        .build())
                .build());
        when(productStub.listProducts(any())).thenReturn(ListProductsResponse.newBuilder()
                .addProducts(Product.newBuilder().setProductId(idInStock.toString()).setName("In").build())
                .build());

        List<ProductItemModel> inStock = productService.getProductsInStock();

        assertEquals(1, inStock.size());
        assertEquals(idInStock, inStock.get(0).getProductId());
    }

    @Test
    void deleteProduct_returnsGrpcDeletionFlag() {
        UUID productId = UUID.randomUUID();
        when(productStub.deleteProduct(any())).thenReturn(DeleteProductResponse.newBuilder().setDeleted(true).build());

        boolean deleted = productService.deleteProduct(productId);

        assertTrue(deleted);
        verify(productStub).deleteProduct(any());
    }

    @Test
    void getProductsByIds_returnsFoundItems() {
        UUID id1 = UUID.randomUUID();
        UUID id2 = UUID.randomUUID();
        when(productStub.listProducts(any())).thenReturn(ListProductsResponse.newBuilder()
                .addProducts(Product.newBuilder().setProductId(id1.toString()).setName("A").build())
                .addProducts(Product.newBuilder().setProductId(id2.toString()).setName("B").build())
                .build());

        List<ProductItemModel> actual = productService.getProductsByIds(List.of(id1, id2));

        assertEquals(2, actual.size());
        assertTrue(actual.stream().anyMatch(item -> id1.equals(item.getProductId())));
        assertTrue(actual.stream().anyMatch(item -> id2.equals(item.getProductId())));
    }

    @Test
    void getProductsByIds_filtersOutMissingItems() {
        UUID presentId = UUID.randomUUID();
        UUID missingId = UUID.randomUUID();
        when(productStub.listProducts(any())).thenReturn(ListProductsResponse.newBuilder()
                .addProducts(Product.newBuilder().setProductId(presentId.toString()).setName("Present").build())
                .build());

        List<ProductItemModel> actual = productService.getProductsByIds(List.of(presentId, missingId));

        assertEquals(1, actual.size());
        assertEquals(presentId, actual.get(0).getProductId());
    }

    @Test
    void getProductsByIds_whenAllMissing_returnsEmpty() {
        UUID id = UUID.randomUUID();
        when(productStub.listProducts(any())).thenReturn(ListProductsResponse.newBuilder().build());

        List<ProductItemModel> actual = productService.getProductsByIds(List.of(id));

        assertTrue(actual.isEmpty());
    }

    @Test
    void getAllProducts_mapsGrpcResponse() {
        UUID id = UUID.randomUUID();
        when(productStub.listAllProducts(any())).thenReturn(ListAllProductsResponse.newBuilder()
                .addProducts(Product.newBuilder().setProductId(id.toString()).setName("All").build())
                .build());

        List<ProductItemModel> actual = productService.getAllProducts();

        assertEquals(1, actual.size());
        assertEquals(id, actual.get(0).getProductId());
    }
}
