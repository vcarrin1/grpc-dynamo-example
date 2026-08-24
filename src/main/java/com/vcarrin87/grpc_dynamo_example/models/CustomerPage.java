package com.vcarrin87.grpc_dynamo_example.models;

import java.util.List;

import com.vcarrin87.customer.models.CustomerItemModel;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Builder
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
public class CustomerPage {

    private List<CustomerItemModel> items;
    private String nextToken;
}
