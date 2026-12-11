package com.delivery.web;

import com.delivery.model.Client;
import com.delivery.model.Order;
import com.delivery.model.OrderItem;
import com.delivery.model.OrderStatus;
import com.delivery.model.Product;
import com.delivery.model.Restaurant;
import com.delivery.model.Role;
import com.delivery.model.User;
import com.delivery.repository.ClientRepository;
import com.delivery.repository.ProductRepository;
import com.delivery.repository.RestaurantRepository;
import com.delivery.repository.UserRepository;
import com.delivery.security.AuthorizationException;
import com.delivery.service.AuthService;
import com.delivery.service.OrderActionPolicy;
import com.delivery.service.OrderService;
import com.delivery.service.ServiceGuards;
import com.delivery.web.dto.CreateOrderRequest;
import com.delivery.web.dto.OrderActionDto;
import com.delivery.web.dto.OrderDto;
import com.delivery.web.dto.OrderItemDto;
import com.delivery.web.dto.StatusUpdateRequest;
import io.javalin.http.Context;

import static com.delivery.web.Contexts.currentUserId;
import static com.delivery.web.Contexts.pathId;
import static com.delivery.web.Contexts.requireSession;

import java.util.List;

public class OrderController {

    private final OrderService orderService;
    private final ClientRepository clientRepository;
    private final UserRepository userRepository;
    private final RestaurantRepository restaurantRepository;
    private final ProductRepository productRepository;

    public OrderController(OrderService orderService,
                           ClientRepository clientRepository,
                           UserRepository userRepository,
                           RestaurantRepository restaurantRepository,
                           ProductRepository productRepository) {
        this.orderService = orderService;
        this.clientRepository = clientRepository;
        this.userRepository = userRepository;
        this.restaurantRepository = restaurantRepository;
        this.productRepository = productRepository;
    }

    public void getAllOrders(Context ctx) {
        Role role = requireSession(ctx).getRole();
        if (role != Role.ADMIN && role != Role.COURIER) {
            throw new AuthorizationException("Only administrators and couriers can list all orders");
        }
        List<OrderDto> orders = orderService.getAllOrders().stream()
                .map(order -> toDto(order, role))
                .toList();
        ctx.json(orders);
    }

    public void getClientHistory(Context ctx) {
        long userId = pathId(ctx, "userId");
        AuthService.Session session = requireSession(ctx);
        if (session.getUserId() != userId && session.getRole() != Role.ADMIN) {
            throw new AuthorizationException("You may only view your own order history");
        }
        User user = ServiceGuards.requireUser(userRepository, userId);
        Client client = clientRepository.findByIdUser(user.getId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "User " + userId + " has no client profile"));
        List<OrderDto> orders = orderService.getOrderHistory(client.getId()).stream()
                .map(order -> toDto(order, session.getRole()))
                .toList();
        ctx.json(orders);
    }

    public void createOrder(Context ctx) {
        CreateOrderRequest request = ctx.bodyAsClass(CreateOrderRequest.class);
        Order order = orderService.createOrderFromCart(
                currentUserId(ctx), request.restaurantId(), request.deliveryAddress());
        ctx.status(201).json(toDto(order, requireSession(ctx).getRole()));
    }

    public void updateStatus(Context ctx) {
        long orderId = pathId(ctx, "id");
        StatusUpdateRequest request = ctx.bodyAsClass(StatusUpdateRequest.class);
        OrderStatus newStatus;
        try {
            newStatus = OrderStatus.valueOf(request.status().toUpperCase());
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new IllegalArgumentException("Unknown status: " + request.status());
        }
        Order order = orderService.updateStatus(orderId, newStatus, currentUserId(ctx));
        ctx.json(toDto(order, requireSession(ctx).getRole()));
    }

    private OrderDto toDto(Order order, Role viewerRole) {
        String clientName = clientRepository.findById(order.getClientId())
                .flatMap(c -> userRepository.findById(c.getIdUser()))
                .map(User::getUsername)
                .orElse("?");
        String restaurantName = restaurantRepository.findById(order.getRestaurantId())
                .map(Restaurant::getName)
                .orElse("?");

        List<OrderItemDto> items = order.getItems().stream()
                .map(this::toItemDto)
                .toList();

        List<OrderActionDto> actions = OrderActionPolicy
                .allowedActions(viewerRole, order.getStatus()).stream()
                .map(a -> new OrderActionDto(a.getName(), a.getTargetStatus().name(), a.getLabelRu()))
                .toList();

        return new OrderDto(
                order.getId(),
                order.getClientId(), clientName,
                order.getRestaurantId(), restaurantName,
                order.getCourierId(),
                order.getStatus().name(), order.getStatus().labelRu(),
                order.getTotalPrice(),
                order.getDeliveryAddress(),
                order.getCreatedAt().toString(),
                items, actions);
    }

    private OrderItemDto toItemDto(OrderItem item) {
        String name = productRepository.findById(item.getProductId())
                .map(Product::getName)
                .orElse("?");
        return new OrderItemDto(item.getProductId(), name,
                item.getQuantity(), item.getPriceAtOrder());
    }
}
