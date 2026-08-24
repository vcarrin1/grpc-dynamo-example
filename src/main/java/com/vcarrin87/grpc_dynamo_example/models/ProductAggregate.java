package com.vcarrin87.grpc_dynamo_example.models;

import java.util.List;

import com.vcarrin87.order.models.OrderLineItemModel;
import com.vcarrin87.product.models.ProductItemModel;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductAggregate {
    private ProductItemModel product;
    private List<OrderLineItemModel> orderItems;
}
