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

import com.vcarrin87.grpc_dynamo_example.service.InventoryService;
import com.vcarrin87.inventory.models.InventoryItemModel;

@ExtendWith(MockitoExtension.class)
class InventoryControllerTest {

    @Mock
    private InventoryService inventoryService;

    @InjectMocks
    private InventoryController inventoryController;

    @Test
    void createInventory_returnsServiceResult() {
        InventoryItemModel input = InventoryItemModel.builder().productId(UUID.randomUUID()).stockLevel(5).build();
        when(inventoryService.createInventoryRecord(input)).thenReturn(input);

        InventoryItemModel result = inventoryController.createInventory(input);

        assertEquals(input, result);
    }

    @Test
    void inventoryByProduct_delegatesToService() {
        UUID productId = UUID.randomUUID();
        InventoryItemModel expected = InventoryItemModel.builder().productId(productId).stockLevel(2).build();
        when(inventoryService.getInventoryByProductId(productId)).thenReturn(expected);

        InventoryItemModel actual = inventoryController.inventoryByProduct(productId);

        assertEquals(expected, actual);
        verify(inventoryService).getInventoryByProductId(productId);
    }
}
