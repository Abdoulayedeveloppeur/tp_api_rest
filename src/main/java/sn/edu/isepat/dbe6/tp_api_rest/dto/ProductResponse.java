package sn.edu.isepat.dbe6.tp_api_rest.dto;

import sn.edu.isepat.dbe6.tp_api_rest.entity.Product;

import java.math.BigDecimal;

public record ProductResponse(Long id, String name, String description, BigDecimal price) {

    public static ProductResponse from(Product product) {
        return new ProductResponse(product.getId(), product.getName(),
                product.getDescription(), product.getPrice());
    }
}