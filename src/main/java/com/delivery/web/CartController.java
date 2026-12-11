package com.delivery.web;

import com.delivery.model.CartLine;
import com.delivery.model.Product;
import com.delivery.model.Role;
import com.delivery.repository.ProductRepository;
import com.delivery.security.AuthorizationException;
import com.delivery.service.CartService;
import com.delivery.web.dto.AddToCartRequest;
import com.delivery.web.dto.CartLineDto;
import io.javalin.http.Context;

import static com.delivery.web.Contexts.currentUserId;
import static com.delivery.web.Contexts.pathId;
import static com.delivery.web.Contexts.requireSession;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class CartController {

    private final CartService cartService;
    private final ProductRepository productRepository;

    public CartController(CartService cartService, ProductRepository productRepository) {
        this.cartService = cartService;
        this.productRepository = productRepository;
    }

    public void getCart(Context ctx) {
        long userId = requireClientUserId(ctx);
        Map<Long, List<CartLine>> split = cartService.getSplitByRestaurant(userId);

        Map<Long, List<CartLineDto>> result = new LinkedHashMap<>();
        split.forEach((restaurantId, lines) ->
                result.put(restaurantId, lines.stream().map(this::toDto).toList()));
        ctx.json(result);
    }

    public void addToCart(Context ctx) {
        long userId = requireClientUserId(ctx);
        AddToCartRequest request = ctx.bodyAsClass(AddToCartRequest.class);
        cartService.addToCart(userId, request.productId());
        ctx.status(204).result();
    }

    public void decreaseItem(Context ctx) {
        long userId = requireClientUserId(ctx);
        AddToCartRequest request = ctx.bodyAsClass(AddToCartRequest.class);
        cartService.decrementItem(userId, request.productId());
        ctx.status(204).result();
    }

    public void removeItem(Context ctx) {
        long userId = requireClientUserId(ctx);
        long productId = pathId(ctx, "productId");
        cartService.removeItem(userId, productId);
        ctx.status(204).result();
    }

    public void clearCart(Context ctx) {
        long userId = requireClientUserId(ctx);
        cartService.clearCart(userId);
        ctx.status(204).result();
    }

    private long requireClientUserId(Context ctx) {
        if (requireSession(ctx).getRole() != Role.CLIENT) {
            throw new AuthorizationException("Only clients can use the cart");
        }
        return currentUserId(ctx);
    }

    private CartLineDto toDto(CartLine line) {
        Product product = productRepository.findById(line.getProductId())
                .orElseThrow(() -> new IllegalStateException(
                        "Product disappeared from the catalog: " + line.getProductId()));
        double lineTotal = Math.round(product.getPrice() * line.getQuantity() * 100.0) / 100.0;
        return new CartLineDto(product.getId(), product.getName(), product.getPrice(),
                line.getQuantity(), lineTotal);
    }
}
