# NyamNyam — система доставки еды

Учебный проект: аналог сервиса доставки еды (каталог, корзина, заказы, курьеры,
три роли) на **чистой Java 17** без application-фреймворка. Веб-приложение с REST
API и одностраничным фронтендом на vanilla JS.

## Инструменты и технологии

| Инструмент | Роль в проекте |
|---|---|
| **Java 17** | Язык проекта (source/target 17 в `maven-compiler-plugin`): records для DTO, switch-выражения, лямбды |
| **Maven** | Сборка проекта (`pom.xml`), единая точка зависимостей и компиляции |
| **SQLite + sqlite-jdbc 3.42.0.0** | Встраиваемая файловая БД `nyam_nyam.db`; схема и версионные миграции — в `DatabaseManager` (schema_version, пересоздание при несовпадении версии) |
| **Javalin 5.6.1** | Веб-слой: маршрутизация REST API, раздача статики из `/public`, before-фильтр аутентификации, exception-мапперы (доменные исключения → HTTP-коды) |
| **Jackson (jackson-databind 2.15.0)** | JSON-сериализация ответов (`ctx.json(...)`) — используется Javalin |
| **SLF4J Simple 2.0.7** | Логирование (внутренние логи Javalin) |
| **Git** | Контроль версий |
| **IntelliJ IDEA** | Среда разработки |
| **HTML/CSS/vanilla JS** | SPA-фронтенд без сборки и фреймворков — `src/main/resources/public/index.html` |

## Структура проекта

```
src/main/java/com/delivery/
├── Main.java                  # Composition root: вся сборка приложения (DI через
│                              # конструкторы), сидирование демо-данных, shutdown hook
├── db/
│   └── DatabaseManager.java   # SQLite-соединение, схема БД, миграции по версиям
├── model/                     # Доменная модель (богатый домен, инкапсулированные
│                              # инварианты и бизнес-методы)
│   ├── AbstractEntity.java    # База сущностей: жизненный цикл primary key
│   ├── Order.java             # Контекст паттерна State: хранит состояние заказа,
│   │                          # делегирует ему действия, уведомляет наблюдателей
│   ├── OrderState.java        # Паттерн State: классы состояний жизненного цикла
│   ├── OrderAction.java       # Семантические действия как иерархия классов
│   ├── OrderStatus.java       # Статусы как ключ идентификации (имя в колонке БД)
│   └── User, Client, Courier, Restaurant, Product, District, OrderItem, CartLine, Role
├── repository/                # Интерфейсы репозиториев: Repository<T> + по
│   │                          # одному на сущность (ISP)
│   └── impl/                  # Реализации на SQLite поверх AbstractSqliteRepository
│                              # (Template Method: table(), insertColumns(), bindFields())
├── service/                   # Бизнес-логика: AuthService, CartService,
│   │                          # CatalogService, CourierService, OrderService, UserService
│   ├── OrderActionPolicy.java # Матрица «роль × статус → разрешённые действия»:
│   │                          # единый источник прав для UI и бэкенда
│   └── ServiceGuards.java     # Переиспользуемые проверки существования сущностей
├── strategy/                  # Стратегии стоимости доставки (FlatRate,
│                              # ThresholdFree) + фабрика по режиму
├── observer/                  # Наблюдатели заказа: консоль, уведомления клиента
│                              # и курьера (AbstractOrderNotifier — Template Method)
├── security/                  # PasswordHasher (SHA-256 + соль на пользователя),
│                              # AuthenticationException / AuthorizationException
└── web/                       # presentation-слой: WebServer (Javalin-конфигурация,
    │                          # фильтр сессии, мапперы исключений) и контроллеры
    │                          # Auth, Catalog, Cart, Order, Courier, User + Contexts
    └── dto/                   # DTO-записи (immutable) для передачи на фронтенд
src/main/resources/public/
└── index.html                 # SPA-фронтенд (логин, меню, корзина, заказы, бордер)
```

Слоистая архитектура: зависимости направлены строго сверху вниз
(`web → service → repository → model`); нижние слои не знают о верхних,
сервисы работают только с интерфейсами репозиториев.

## Паттерны проектирования

### Паттерны GoF

- **State (Состояние)** — жизненный цикл заказа. `Order` (Context) хранит ссылку
  на текущий объект `OrderState` и делегирует ему все бизнес-действия
  (`startCooking()`, `cancel()` и другие). Каждое состояние — отдельный класс
  (`Created`, `Cooking`, `ReadyForDelivery`, `Delivering`, `Completed`,
  `Cancelled`); в базовом классе действия запрещены по умолчанию, конкретное
  состояние разрешает только свои переходы, нелегальное действие бросает
  `IllegalStateException`. Таблица переходов распределена по классам состояний
  вместо if-ов или enum-таблицы.
- **Observer (Наблюдатель)** — `Order` является Subject: список
  `OrderObserver` и `notifyObservers()` при каждой смене состояния.
  Реализации: `ConsoleOrderObserver`, `ClientNotifier`, `CourierNotifier`.
- **Strategy (Стратегия)** — стоимость доставки: интерфейс
  `DeliveryCostStrategy` и взаимозаменяемые реализации `FlatRateDeliveryStrategy`
  («фиксированная») и `ThresholdFreeDeliveryStrategy` («бесплатно от N рублей»).
  Стратегия внедряется в `OrderService` через конструктор — политика ценообразования
  меняется без правки сервиса.
- **Factory Method (Фабричный метод)** — `DeliveryCostStrategyFactory.create(Mode)`
  создаёт стратегию по режиму; в домене — две статические фабрики `Order`:
  `create(...)` (новый заказ, все правила жизненного цикла) и `rehydrate(...)`
  (восстановление из БД без повторного прогона бизнес-правил).
- **Template Method (Template-метод)** — `AbstractSqliteRepository` задаёт каркас
  работы с JDBC (помощники запросов, мапперы строк), а конкретные репозитории
  реализуют абстрактные хуки `table()`, `insertColumns()`, `bindFields(...)`;
  `AbstractOrderNotifier` фиксирует формат сообщения (`final onStatusChanged`)
  и отдаёт наследникам хук `verb()`.
- **Singleton (Одиночка)** — состояния заказа и действия — stateless-синглтоны:
  экземпляры `OrderState` создаются один раз и разделяются всеми заказами, все
  данные живут в Контексте.

### Архитектурные и прочие паттерны

- **Layered Architecture** — слои web / service / repository / model / db с
  односторонними зависимостями.
- **Repository** — доступ к данным спрятан за интерфейсами (`Repository<T>`,
  `OrderRepository`, ...); сервисы не знают о JDBC и SQLite.
- **DTO (Data Transfer Object)** — неизменяемые records в `web/dto`
  (`OrderDto`, `ProductDto`, ...): домен не утекает на фронтенд как есть.
- **Dependency Injection через конструктор + Composition Root** — единственное
  место сборки конкретных классов — `Main.java`; все слои получают зависимости
  только через конструкторы.
- **Единая точка обработки HTTP (Front Controller-подобная схема)** — весь
  HTTP-поток проходит через `WebServer`: before-фильтр `/api/*` проверяет сессию,
  exception-мапперы превращают доменные исключения в HTTP-коды (401/403/409/400).

## ООП-принципы и механики

- **Инкакапсуляция** — приватные поля и конструкторы; инварианты заказывает
  доменная модель: позиции добавляются только в состоянии `CREATED`, курьер
  привязывается к заказу ровно один раз и только в момент старта доставки,
  `totalPrice` фиксируется при создании; `setState` у `Order` пакетный — менять
  состояние заказа могут только классы-состояния.
- **Наследование и абстракция** — `AbstractEntity` (общий жизненный цикл id),
  абстрактные `OrderState`, `OrderAction`, `AbstractOrderNotifier`,
  `AbstractSqliteRepository`: общее в базе, вариативность в наследниках.
- **Полиморфизм** — поведение выбирается объектом, а не ветвлением:
  текущее состояние заказа само решает, разрешить ли действие; стратегия
  считает стоимость; наблюдатель сам форматирует своё уведомление.
- **Композиция вместо наследования** — `Order` агрегирует позиции и наблюдателей,
  сервисы — репозитории, `Main` собирает все слои приложения.
- **Интерфейсы как контракты** — `OrderObserver`, `DeliveryCostStrategy`,
  `Repository<T>`: зависимости на уровне абстракций (DIP).
- **SOLID**:
  - *SRP* — у каждого пакета/класса одна зона ответственности: `OrderActionPolicy`
    — только матрица прав, `DatabaseManager` — только схема и миграции;
  - *OCP* — новая стратегия доставки или новое состояние добавляется новым
    классом без изменения существующих;
  - *LSP* — любую реализацию `OrderState`/`DeliveryCostStrategy`/`OrderObserver`
    можно подставить вместо интерфейса без поломки клиента;
  - *ISP* — узкие репозиторные интерфейсы вместо одного «богатого» DAO;
  - *DIP* — сервисы зависят от интерфейсов репозиториев, конкретика
    подключается только в `Main`.
- **Иммутабельность** — DTO-records, `final`-поля, `Collections.unmodifiableList`
  для списков на наружу.
- **Tell, Don't Ask / богатый домен** — вызывающий не меняет статус заказа
  напрямую и не собирает правила сам: он просит заказ о семантическом действии,
  а заказ (через своё состояние) проверяет легитимность перехода.
- **DRY** — `ServiceGuards`, `Contexts`, `AbstractOrderNotifier`,
  `AbstractSqliteRepository` устраняют дублирование между слоями.

## Запуск

```bash
mvn clean compile exec:java    # либо просто Main из IDE (IntelliJ)
```

- Фронтенд: **http://localhost:7000/**
- Файл БД `nyam_nyam.db` создаётся при первом запуске и наполняется демо-данными
  (сидирование идемпотентно: пропускается, если данные уже есть). Схема версионируется:
  при несовпадении версии таблицы пересоздаются.

### Демо-доступы

| Роль | Логин | Пароль |
|---|---|---|
| Клиент | `Ivan Ivanov` | `123456` |
| Клиент | `Maria Petrova` | `123456` |
| Клиент | `Sergey Sokolov` | `123456` |
| Курьер | `Petr Kuryerov` (Центральный) | `123456` |
| Курьер | `Oleg Dostavshchikov` (Пригородный) | `123456` |
| Курьер | `Anna Kurierova` (Окраинный) | `123456` |
| Админ | `admin` | `admin123` |

### Аутентификация и безопасность

- Пароли хранятся как **SHA-256 + индивидуальная случайная соль** (16 байт из
  `SecureRandom`) на каждого пользователя; сравнение — constant-time
  (`MessageDigest.isEqual`). Для учебного проекта этого достаточно, в продакшене
  использовали бы BCrypt/Argon2.
- Сессия — непрозрачный **UUID-токен** (TTL 60 минут, in-memory), передаётся в
  заголовке `X-Auth-Token`; before-фильтр проверяет его для всех `/api/*` кроме логина.
  Роль и userId берутся **только из сессии**, никогда из параметров запроса.
- Курьер может забрать заказ, только если он на смене и работает в районе
  ресторана или соседнем с ним (граф районов — таблица смежности в БД).

## REST API (кратко)

- `/api/auth/login`, `/api/auth/logout`, `/api/auth/me` — аутентификация;
- `/api/products`, `/api/restaurants`, `/api/districts` — каталог;
- `/api/cart`, `/api/cart/add`, `/api/cart/decrease`, `/api/cart/item/{productId}` — корзина;
- `/api/orders`, `/api/orders/user/{userId}`, `/api/orders/{id}/status` — заказы и переходы статусов;
- `/api/clients/me`, `/api/clients/me/profile` — профиль клиента;
- `/api/couriers/me`, `/api/couriers/me/district`, `/api/couriers/me/shift/start|end` — курьер.
