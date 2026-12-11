package com.delivery.web.dto;

public record UpdateProductRequest(String name, String description,
                                   Double price, Boolean isAvailable) {
}
