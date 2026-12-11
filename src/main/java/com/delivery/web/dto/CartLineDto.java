package com.delivery.web.dto;

public record CartLineDto(long productId, String name, double price,
                          int quantity, double lineTotal) {
}
