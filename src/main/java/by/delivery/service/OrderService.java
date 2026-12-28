package by.delivery.service;

import by.delivery.config.ApplicationConfig;
import by.delivery.model.Customer;
import by.delivery.model.Dish;
import by.delivery.model.Order;
import by.delivery.repository.InMemoryOrderRepository;
import by.delivery.repository.OrderRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.prometheus.PrometheusMeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;

import com.sun.net.httpserver.HttpServer;

public class OrderService {

    private static final Logger logger = LoggerFactory.getLogger(OrderService.class);
    
    private final MeterRegistry meterRegistry;
    private final Counter ordersTotalCounter;
    private final Counter ordersSuccessCounter;
    private final Counter ordersErrorCounter;
    private final OrderRepository repository; // <-- Вернул это поле!
    private final ApplicationConfig config;

    public OrderService(OrderRepository repository, ApplicationConfig config, MeterRegistry meterRegistry) {
        this.repository = repository;
        this.config = config;
        this.meterRegistry = meterRegistry;
        
        this.ordersTotalCounter = meterRegistry.counter("delivery_orders_total");
        this.ordersSuccessCounter = meterRegistry.counter("delivery_orders_success_total");
        this.ordersErrorCounter = meterRegistry.counter("delivery_orders_error_total");
    }

    public boolean createOrder(Order order) {
        logger.info("Оформление доставки для клиента: {}", order.getCustomer().getName());
        ordersTotalCounter.increment();

        try {
            if (order.getTotalAmount() < config.getMinOrderAmount()) {
                logger.warn("Сумма заказа {} ниже минимальной ({})", 
                        order.getTotalAmount(), config.getMinOrderAmount());
                ordersErrorCounter.increment();
                return false;
            }
            repository.saveOrder(order);
            logger.info("Доставка успешно оформлена. Сумма: {}", order.getTotalAmount());
            ordersSuccessCounter.increment();
            return true;
        } catch (Exception e) {
            logger.error("Ошибка при оформлении доставки: {}", e.getMessage(), e);
            ordersErrorCounter.increment();
            return false;
        }
    }

    public static void main(String[] args) throws Exception {
        // 1. Определение пути к конфигурации
        String configPath = System.getProperty("app.config");
        if (configPath == null || configPath.isEmpty()) {
            configPath = System.getenv("APP_CONFIG");
        }
        if (configPath == null || configPath.isEmpty()) {
            configPath = "config/dev.properties";
        }
        logger.info("Загрузка конфигурации из: {}", configPath);
        
        ApplicationConfig config = new ApplicationConfig(configPath);
        logger.info("Окружение: {}, Мин. сумма: {}, Стоимость доставки: {}", 
                config.getEnvironment(), config.getMinOrderAmount(), config.getDeliveryCost());

        // 2. Проверка секретного токена
        String secretToken = System.getenv("APP_SECRET_TOKEN");
        if (secretToken == null || secretToken.isEmpty()) {
            secretToken = config.getSecretToken();
        }
        
        if (secretToken == null || secretToken.isEmpty()) {
            logger.error("КРИТИЧЕСКАЯ ОШИБКА: Секретный токен не задан!");
            System.exit(1);
        } else {
            logger.info("Секретный токен успешно загружен (длина: {} символов)", secretToken.length());
        }

        // 3. Инициализация метрик и сервера
        PrometheusMeterRegistry registry = new PrometheusMeterRegistry(
                io.micrometer.prometheus.PrometheusConfig.DEFAULT
        );

        HttpServer server = HttpServer.create(new InetSocketAddress(8081), 0);
        server.createContext("/metrics", exchange -> {
            String metrics = registry.scrape(); 
            byte[] response = metrics.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "text/plain; version=0.0.4; charset=utf-8");
            exchange.sendResponseHeaders(200, response.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(response);
            }
        });
        server.setExecutor(null);
        server.start();

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            logger.info("Получен сигнал остановки. Завершение работы...");
            server.stop(0);
        }));

        // 4. Демонстрационный сценарий
        OrderRepository repository = new InMemoryOrderRepository();
        OrderService service = new OrderService(repository, config, registry);
        
        service.createOrder(new Order(new Customer(1, "User1"), List.of(new Dish("Pizza", 50))));
        service.createOrder(new Order(new Customer(2, "User2"), List.of(new Dish("Burger", 40))));
        service.createOrder(new Order(new Customer(3, "User3"), List.of(new Dish("Sushi", 60))));
        service.createOrder(new Order(new Customer(4, "User4"), List.of(new Dish("Water", 5))));
        service.createOrder(new Order(new Customer(9, "User44"), List.of(new Dish("Salad", 100))));
        
        logger.info("Эксперимент завершен. Конфигурация {} применена успешно.", config.getEnvironment());

        // 5. Умное завершение: в Jenkins выходим сразу, локально - ждем
        String buildNumber = System.getenv("BUILD_NUMBER");
        if (buildNumber != null && !buildNumber.isEmpty()) {
            logger.info("Обнаружено окружение Jenkins (Build #{}). Завершение работы...", buildNumber);
            server.stop(0);
            return; 
        }

        logger.info("Локальный режим. Приложение ожидает запросы на порту 8081...");
        Thread.currentThread().join(); 
    }
}