package com.delivery;

import com.delivery.db.DatabaseManager;
import com.delivery.model.Client;
import com.delivery.model.Courier;
import com.delivery.model.District;
import com.delivery.model.Product;
import com.delivery.model.Restaurant;
import com.delivery.model.Role;
import com.delivery.model.User;
import com.delivery.observer.ClientNotifier;
import com.delivery.observer.ConsoleOrderObserver;
import com.delivery.observer.CourierNotifier;
import com.delivery.observer.OrderObserver;
import com.delivery.repository.ClientRepository;
import com.delivery.repository.CourierRepository;
import com.delivery.repository.DistrictRepository;
import com.delivery.repository.OrderRepository;
import com.delivery.repository.ProductRepository;
import com.delivery.repository.RestaurantRepository;
import com.delivery.repository.UserRepository;
import com.delivery.security.PasswordHasher;
import com.delivery.repository.impl.SqliteClientRepository;
import com.delivery.repository.impl.SqliteCourierRepository;
import com.delivery.repository.impl.SqliteDistrictRepository;
import com.delivery.repository.impl.SqliteOrderRepository;
import com.delivery.repository.impl.SqliteProductRepository;
import com.delivery.repository.impl.SqliteRestaurantRepository;
import com.delivery.repository.impl.SqliteUserRepository;
import com.delivery.service.AuthService;
import com.delivery.service.CartService;
import com.delivery.service.CatalogService;
import com.delivery.service.CourierService;
import com.delivery.service.OrderService;
import com.delivery.service.UserService;
import com.delivery.strategy.DeliveryCostStrategy;
import com.delivery.strategy.DeliveryCostStrategyFactory;
import com.delivery.web.WebServer;

import java.util.List;

public class Main {

    public static void main(String[] args) {
        System.out.println("Starting NyamNyam System...");

        DatabaseManager db = new DatabaseManager();

        UserRepository userRepository = new SqliteUserRepository(db.getConnection());
        ClientRepository clientRepository = new SqliteClientRepository(db.getConnection());
        CourierRepository courierRepository = new SqliteCourierRepository(db.getConnection());
        SqliteDistrictRepository districtRepository = new SqliteDistrictRepository(db.getConnection());
        RestaurantRepository restaurantRepository = new SqliteRestaurantRepository(db.getConnection());
        ProductRepository productRepository = new SqliteProductRepository(db.getConnection());
        OrderRepository orderRepository = new SqliteOrderRepository(db.getConnection());

        PasswordHasher passwordHasher = new PasswordHasher();
        AuthService authService = new AuthService(userRepository, passwordHasher);

        CartService cartService = new CartService(productRepository);

        DeliveryCostStrategyFactory strategyFactory =
                new DeliveryCostStrategyFactory(150.0, 150.0, 2000.0);
        DeliveryCostStrategy deliveryFee =
                strategyFactory.create(DeliveryCostStrategyFactory.Mode.THRESHOLD_FREE);

        List<OrderObserver> observers = List.of(
                new ConsoleOrderObserver(),
                new ClientNotifier(),
                new CourierNotifier());

        OrderService orderService = new OrderService(
                orderRepository, clientRepository, productRepository, restaurantRepository,
                districtRepository, courierRepository, userRepository, cartService,
                deliveryFee, observers);
        UserService userService = new UserService(userRepository, clientRepository);
        CourierService courierService = new CourierService(
                userRepository, courierRepository, districtRepository);
        CatalogService catalogService = new CatalogService(
                userRepository, restaurantRepository, productRepository);

        seedIfEmpty(userRepository, clientRepository, courierRepository,
                districtRepository, restaurantRepository, productRepository, passwordHasher);

        WebServer webServer = new WebServer(
                authService, userService, catalogService, cartService, orderService, courierService,
                userRepository, clientRepository, restaurantRepository,
                productRepository, districtRepository);

        System.out.println("System is running. Frontend: http://localhost:7000/");
        System.out.println("Demo logins (password 123456, admin uses admin123):");
        System.out.println("  clients : Ivan Ivanov, Maria Petrova, Sergey Sokolov");
        System.out.println("  couriers: Petr Kuryerov (Центральный), Oleg Dostavshchikov (Пригородный), Anna Kurierova (Окраинный)");
        System.out.println("  admin   : admin");

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.out.println("Shutting down...");
            webServer.stop();
            db.close();
        }));
    }

    private static void seedIfEmpty(UserRepository users, ClientRepository clients,
                                    CourierRepository couriers,
                                    SqliteDistrictRepository districts,
                                    RestaurantRepository restaurants,
                                    ProductRepository products,
                                    PasswordHasher hasher) {
        if (!users.findAll().isEmpty()) {
            System.out.println("Seed data already present — skipping.");
            return;
        }

        District central = new District("Центральный");
        District suburb = new District("Пригородный");
        District outskirts = new District("Окраинный");
        districts.save(central);
        districts.save(suburb);
        districts.save(outskirts);
        districts.addNeighbor(central.getId(), suburb.getId());
        districts.addNeighbor(suburb.getId(), central.getId());
        districts.addNeighbor(suburb.getId(), outskirts.getId());
        districts.addNeighbor(outskirts.getId(), suburb.getId());

        Restaurant pizza = new Restaurant("Пицца «Маргарита»", "ул. Тверская, д. 10", central.getId());
        Restaurant burgers = new Restaurant("Бургерная «Гавань»", "Ленинский пр-т, д. 42", suburb.getId());
        Restaurant sushi = new Restaurant("Суши-бар «Волна»", "ул. Полевая, д. 7", outskirts.getId());
        restaurants.save(pizza);
        restaurants.save(burgers);
        restaurants.save(sushi);

        products.save(new Product("Пицца Маргарита 30 см", "Томатный соус, моцарелла, свежий базилик",
                450.0, "https://placehold.co/300x200?text=Pizza+Margherita", true, pizza.getId()));
        products.save(new Product("Пицца Пепперони 30 см", "Острая пепперони, моцарелла, томатный соус",
                520.0, "https://placehold.co/300x200?text=Pizza+Pepperoni", true, pizza.getId()));
        products.save(new Product("Салат Цезарь", "Курица гриль, романо, пармезан, цезарная заправка",
                380.0, "https://placehold.co/300x200?text=Caesar+Salad", true, pizza.getId()));

        products.save(new Product("Бургер «Классик»", "Говяжья котлета, чеддер, маринованные огурцы, фирменный соус",
                390.0, "https://placehold.co/300x200?text=Classic+Burger", true, burgers.getId()));
        products.save(new Product("Картофель фри", "Хрустящий картофель с солью",
                180.0, "https://placehold.co/300x200?text=Fries", true, burgers.getId()));
        products.save(new Product("Кока-кола 0.5 л", "Охлаждённый напиток в бутылке",
                120.0, "https://placehold.co/300x200?text=Coca+Cola", true, burgers.getId()));

        products.save(new Product("Сет «Филадельфия»", "Лосось, сливочный сыр, огурец, авокадо",
                890.0, "https://placehold.co/300x200?text=Philadelphia+Set", true, sushi.getId()));
        products.save(new Product("Ролл «Калифорния»", "Краб, авокадо, огурец, икра тобико",
                450.0, "https://placehold.co/300x200?text=California+Roll", true, sushi.getId()));

        PasswordHasher.HashedPassword adminPw = hasher.hash("admin123");
        User admin = new User("admin", adminPw.hashHex(), adminPw.saltHex(), Role.ADMIN);
        users.save(admin);

        seedClient(users, clients, hasher, "Ivan Ivanov", "+7 900 111-22-33", "ул. Тверская, д. 1");
        seedClient(users, clients, hasher, "Maria Petrova", "+7 900 222-33-44", "Ленинский пр-т, д. 5");
        seedClient(users, clients, hasher, "Sergey Sokolov", "+7 900 333-44-55", "ул. Садовая, д. 12");

        seedCourier(users, couriers, hasher, "Petr Kuryerov", central.getId());
        seedCourier(users, couriers, hasher, "Oleg Dostavshchikov", suburb.getId());
        seedCourier(users, couriers, hasher, "Anna Kurierova", outskirts.getId());

        System.out.println("Seed data created: 3 districts (neighbor graph), 3 restaurants, " +
                "8 products, 1 admin, 3 clients, 3 couriers.");
    }

    private static void seedClient(UserRepository users, ClientRepository clients,
                                   PasswordHasher hasher,
                                   String username, String phone, String address) {
        PasswordHasher.HashedPassword pw = hasher.hash("123456");
        User user = new User(username, pw.hashHex(), pw.saltHex(), Role.CLIENT);
        users.save(user);
        clients.save(new Client(user.getId(), phone, address));
    }

    private static void seedCourier(UserRepository users, CourierRepository couriers,
                                    PasswordHasher hasher,
                                    String username, long districtId) {
        PasswordHasher.HashedPassword pw = hasher.hash("123456");
        User user = new User(username, pw.hashHex(), pw.saltHex(), Role.COURIER);
        users.save(user);
        Courier courier = new Courier(user.getId());
        courier.changeDistrict(districtId);
        courier.startShift();
        couriers.save(courier);
    }
}
