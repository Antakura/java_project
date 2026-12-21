package com.delivery.service;

import com.delivery.model.CartLine;
import com.delivery.model.Client;
import com.delivery.model.Courier;
import com.delivery.model.Order;
import com.delivery.model.OrderItem;
import com.delivery.model.OrderState;
import com.delivery.model.Product;
import com.delivery.model.Restaurant;
import com.delivery.model.Role;
import com.delivery.model.User;
import com.delivery.observer.OrderObserver;
import com.delivery.repository.ClientRepository;
import com.delivery.repository.CourierRepository;
import com.delivery.repository.DistrictRepository;
import com.delivery.repository.OrderRepository;
import com.delivery.repository.ProductRepository;
import com.delivery.repository.RestaurantRepository;
import com.delivery.repository.UserRepository;
import com.delivery.security.AuthorizationException;
import com.delivery.strategy.DeliveryCostStrategy;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class OrderService {

    private final OrderRepository orderRepository;
    private final ClientRepository clientRepository;
    private final ProductRepository productRepository;
    private final RestaurantRepository restaurantRepository;
    private final DistrictRepository districtRepository;
    private final CourierRepository courierRepository;
    private final UserRepository userRepository;
    private final CartService cartService;
    private final DeliveryCostStrategy deliveryCostStrategy;
    private final List<OrderObserver> observers;

    public OrderService(OrderRepository orderRepository,
                        ClientRepository clientRepository,
                        ProductRepository productRepository,
                        RestaurantRepository restaurantRepository,
                        DistrictRepository districtRepository,
                        CourierRepository courierRepository,
                        UserRepository userRepository,
                        CartService cartService,
                        DeliveryCostStrategy deliveryCostStrategy,
                        List<OrderObserver> observers) {
        this.orderRepository = orderRepository;
        this.clientRepository = clientRepository;
        this.productRepository = productRepository;
        this.restaurantRepository = restaurantRepository;
        this.districtRepository = districtRepository;
        this.courierRepository = courierRepository;
        this.userRepository = userRepository;
        this.cartService = cartService;
        this.deliveryCostStrategy = deliveryCostStrategy;
        this.observers = List.copyOf(observers);
    }

    public Order createOrderFromCart(long clientUserId, long restaurantId, String deliveryAddress) {
        User user = ServiceGuards.requireUser(userRepository, clientUserId);
        if (user.getRole() != Role.CLIENT) {
            throw new IllegalStateException("Only clients can place orders");
        }
        Client client = ServiceGuards.requireClientProfile(clientRepository, user.getId());
        ServiceGuards.requireRestaurant(restaurantRepository, restaurantId);

        List<CartLine> lines = cartService.getLinesForRestaurant(clientUserId, restaurantId);
        if (lines.isEmpty()) {
            throw new IllegalArgumentException("The cart has no items from this restaurant");
        }

        double goodsTotal = 0.0;
        List<OrderItem> items = new ArrayList<>();
        for (CartLine line : lines) {
            Product product = ServiceGuards.requireProduct(productRepository, line.getProductId());
            if (!product.isAvailable()) {
                throw new IllegalStateException("Product is no longer available: " + product.getName());
            }
            items.add(OrderItem.of(0, product.getId(), line.getQuantity(), product.getPrice()));
            goodsTotal += line.getQuantity() * product.getPrice();
        }

        double fee = deliveryCostStrategy.calculateCost(goodsTotal);
        double totalPrice = Math.round((goodsTotal + fee) * 100.0) / 100.0;

        Order order = Order.create(client.getId(), restaurantId, totalPrice, deliveryAddress, items);
        for (OrderObserver observer : observers) {
            order.addObserver(observer);
        }
        orderRepository.save(order);
        cartService.clearRestaurant(clientUserId, restaurantId);
        return order;
    }

    public Order updateStatus(long orderId, String targetStatusName, long actorUserId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found: " + orderId));
        for (OrderObserver observer : observers) {
            order.addObserver(observer);
        }
        User actor = ServiceGuards.requireUser(userRepository, actorUserId);
        OrderState target = OrderState.fromName(targetStatusName);

        if (!OrderActionPolicy.isPermitted(actor.getRole(),
                order.getStatus().getName(), target.getName())) {
            throw new AuthorizationException(
                    "Role \"%s\" cannot move an order from status \"%s\" to \"%s\""
                            .formatted(actor.getRole().getDbValue(),
                                    order.getStatus().getLabelRu(), target.getLabelRu()));
        }

        switch (target.getName()) {
            case "COOKING" -> order.startCooking();
            case "READY_FOR_DELIVERY" -> order.markReadyForDelivery();
            case "DELIVERING" -> {
                Courier courier = eligibleCourierForRestaurant(actor, order.getRestaurantId());
                order.startDelivery(courier.getId());
            }
            case "COMPLETED" -> {
                Courier courier = requireCourierProfile(actor);
                if (order.getCourierId() == null || !order.getCourierId().equals(courier.getId())) {
                    throw new IllegalStateException("Only the assigned courier can complete this order");
                }
                order.completeDelivery();
            }
            case "CANCELLED" -> {
                boolean isOwner = actor.getRole() == Role.CLIENT && clientRepository
                        .findByIdUser(actor.getId())
                        .map(profile -> profile.getId() == order.getClientId())
                        .orElse(false);
                if (!isOwner && actor.getRole() != Role.ADMIN) {
                    throw new IllegalStateException("Only the order owner or an admin can cancel it");
                }
                order.cancel();
            }
            default -> throw new IllegalStateException("Unsupported target status: " + target.getName());
        }

        orderRepository.save(order);
        return order;
    }

    public List<Order> getOrderHistory(long clientProfileId) {
        return orderRepository.findByClientId(clientProfileId);
    }

    public List<Order> getAllOrders() {
        return orderRepository.findAll();
    }

    private Courier requireCourierProfile(User actor) {
        ServiceGuards.requireRole(actor, Role.COURIER, "complete a delivery");
        return ServiceGuards.requireCourierProfile(courierRepository, actor.getId());
    }

    private Courier eligibleCourierForRestaurant(User actor, long restaurantId) {
        ServiceGuards.requireRole(actor, Role.COURIER, "take a delivery");
        Courier courier = ServiceGuards.requireCourierProfile(courierRepository, actor.getId());
        if (!courier.isOnShift()) {
            throw new IllegalStateException("The courier is not on shift");
        }
        Restaurant restaurant = ServiceGuards.requireRestaurant(restaurantRepository, restaurantId);

        Set<Long> allowedDistricts = new HashSet<>(
                districtRepository.findNeighborIds(restaurant.getDistrictId()));
        allowedDistricts.add(restaurant.getDistrictId());

        Long courierDistrict = courier.getCurrentDistrictId();
        if (courierDistrict == null || !allowedDistricts.contains(courierDistrict)) {
            throw new IllegalStateException(
                    "The courier works in a district that is not the restaurant's and not adjacent to it");
        }
        return courier;
    }
}
