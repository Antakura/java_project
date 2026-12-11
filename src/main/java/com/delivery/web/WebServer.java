package com.delivery.web;

import com.delivery.security.AuthenticationException;
import com.delivery.security.AuthorizationException;
import com.delivery.repository.ClientRepository;
import com.delivery.repository.DistrictRepository;
import com.delivery.repository.ProductRepository;
import com.delivery.repository.RestaurantRepository;
import com.delivery.repository.UserRepository;
import com.delivery.service.AuthService;
import com.delivery.service.CartService;
import com.delivery.service.CatalogService;
import com.delivery.service.CourierService;
import com.delivery.service.OrderService;
import com.delivery.service.UserService;
import io.javalin.Javalin;
import io.javalin.http.HttpStatus;
import io.javalin.http.staticfiles.Location;

import java.util.Map;

public class WebServer {
    private static final int PORT = 7000;

    private final Javalin app;

    public WebServer(AuthService authService,
                     UserService userService,
                     CatalogService catalogService,
                     CartService cartService,
                     OrderService orderService,
                     CourierService courierService,
                     UserRepository userRepository,
                     ClientRepository clientRepository,
                     RestaurantRepository restaurantRepository,
                     ProductRepository productRepository,
                     DistrictRepository districtRepository) {

        AuthController authController = new AuthController(authService);
        UserController userController = new UserController(userService, clientRepository);
        CatalogController catalogController = new CatalogController(
                catalogService, districtRepository, restaurantRepository);
        CartController cartController = new CartController(cartService, productRepository);
        OrderController orderController = new OrderController(
                orderService, clientRepository, userRepository,
                restaurantRepository, productRepository);
        CourierController courierController = new CourierController(
                courierService, districtRepository);

        this.app = Javalin.create(config -> {
            config.showJavalinBanner = false;
            config.staticFiles.add("/public", Location.CLASSPATH);
        }).start(PORT);

        app.post("/api/auth/login", authController::login);
        app.post("/api/auth/logout", authController::logout);
        app.get("/api/auth/me", authController::me);

        app.before("/api/*", ctx -> {
            if ("/api/auth/login".equals(ctx.path())) {
                return;
            }
            AuthService.Session session = authService.resolve(ctx.header(Contexts.AUTH_HEADER));
            ctx.attribute(Contexts.SESSION_ATTRIBUTE, session);
        });

        app.get("/api/clients/me", userController::getClientProfile);
        app.put("/api/clients/me/profile", userController::updateProfile);

        app.get("/api/restaurants", catalogController::getRestaurants);
        app.get("/api/restaurants/{id}", catalogController::getRestaurantMenu);
        app.get("/api/products", catalogController::getAllProducts);
        app.get("/api/districts", catalogController::getDistricts);
        app.put("/api/products/{id}", catalogController::updateProduct);

        app.get("/api/cart", cartController::getCart);
        app.post("/api/cart/add", cartController::addToCart);
        app.post("/api/cart/decrease", cartController::decreaseItem);
        app.delete("/api/cart/item/{productId}", cartController::removeItem);
        app.delete("/api/cart", cartController::clearCart);

        app.get("/api/orders", orderController::getAllOrders);
        app.get("/api/orders/user/{userId}", orderController::getClientHistory);
        app.post("/api/orders", orderController::createOrder);
        app.post("/api/orders/{id}/status", orderController::updateStatus);

        app.get("/api/couriers/me", courierController::getProfile);
        app.put("/api/couriers/me/district", courierController::setDistrict);
        app.post("/api/couriers/me/shift/start", courierController::startShift);
        app.post("/api/couriers/me/shift/end", courierController::endShift);

        app.exception(AuthenticationException.class, (e, ctx) ->
                ctx.status(HttpStatus.UNAUTHORIZED).json(errorBody(e)));
        app.exception(AuthorizationException.class, (e, ctx) ->
                ctx.status(HttpStatus.FORBIDDEN).json(errorBody(e)));
        app.exception(IllegalStateException.class, (e, ctx) ->
                ctx.status(HttpStatus.CONFLICT).json(errorBody(e)));
        app.exception(IllegalArgumentException.class, (e, ctx) ->
                ctx.status(HttpStatus.BAD_REQUEST).json(errorBody(e)));
        app.exception(NumberFormatException.class, (e, ctx) ->
                ctx.status(HttpStatus.BAD_REQUEST).json(errorBody(e)));

        System.out.println("[WebServer] Frontend available at http://localhost:" + PORT + "/");
    }

    private static Map<String, String> errorBody(Exception e) {
        String message = e.getMessage();
        return Map.of("error", message != null ? message : e.getClass().getSimpleName());
    }

    public void stop() {
        app.stop();
    }
}
