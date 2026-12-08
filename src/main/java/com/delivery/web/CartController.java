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

/**
 * Cart endpoints. The cart owner is always the authenticated user (session),
 * so there is no {userId} in the paths — a client can only ever touch their
 * own basket, by construction rather than by check.
 *
 * <p>Ordering is a client-only feature: administrators and couriers get 403 on
 * every cart endpoint (and {@code OrderService} would reject their checkout
 * anyway). The guard lives here so no handler can forget it.</p>
 *
 * <p>The GET response is grouped by restaurant id — that grouping IS the "two
 * baskets" feature: the frontend renders one section per key and each section
 * has its own checkout button.</p>
 */
public class CartController {

    private final CartService cartService;
    private final ProductRepository productRepository;

    public CartController(CartService cartService, ProductRepository productRepository) {
        this.cartService = cartService;
        this.productRepository = productRepository;
    }

    /** GET /api/cart — Map&lt;restaurantId, List&lt;CartLineDto&gt;&gt; for the session user. */
    public void getCart(Context ctx) {
        long userId = requireClientUserId(ctx);
        Map<Long, List<CartLine>> split = cartService.getSplitByRestaurant(userId);

        Map<Long, List<CartLineDto>> result = new LinkedHashMap<>();
        split.forEach((restaurantId, lines) ->
                result.put(restaurantId, lines.stream().map(this::toDto).toList()));
        ctx.json(result);
    }

    /** POST /api/cart/add — one more unit of a product into the session cart. */
    public void addToCart(Context ctx) {
        long userId = requireClientUserId(ctx);
        AddToCartRequest request = ctx.bodyAsClass(AddToCartRequest.class);
        cartService.addToCart(userId, request.productId());
        ctx.status(204).result();
    }

    /**
     * POST /api/cart/decrease — one unit less of a product. Removing the last
     * unit deletes the line (see {@link CartService#decrementItem}), so the
     * quantity can never go negative; the frontend reacts by showing the
     * "add to cart" button again.
     */
    public void decreaseItem(Context ctx) {
        long userId = requireClientUserId(ctx);
        AddToCartRequest request = ctx.bodyAsClass(AddToCartRequest.class);
        cartService.decrementItem(userId, request.productId());
        ctx.status(204).result();
    }

    /** DELETE /api/cart/item/{productId} — remove a whole line from the session cart. */
    public void removeItem(Context ctx) {
        long userId = requireClientUserId(ctx);
        long productId = pathId(ctx, "productId");
        cartService.removeItem(userId, productId);
        ctx.status(204).result();
    }

    /** DELETE /api/cart — empty the session user's whole cart. */
    public void clearCart(Context ctx) {
        long userId = requireClientUserId(ctx);
        cartService.clearCart(userId);
        ctx.status(204).result();
    }

    /**
     * The session user id, but only for clients — admins and couriers cannot
     * build an order at all, so their cart requests are refused with 403 here,
     * before any service call happens.
     */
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
