package by.delivery.service;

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

    private final OrderRepository repository;
    private final double minAmount;

    public OrderService(OrderRepository repository, double minAmount, MeterRegistry meterRegistry) {
        this.repository = repository;
        this.minAmount = minAmount;
        this.meterRegistry = meterRegistry;
        
        this.ordersTotalCounter = meterRegistry.counter("delivery_orders_total");
        this.ordersSuccessCounter = meterRegistry.counter("delivery_orders_success_total");
        this.ordersErrorCounter = meterRegistry.counter("delivery_orders_error_total");
    }

    public boolean createOrder(Order order) {
        logger.info("Оформление доставки для клиента: {}", order.getCustomer().getName());
        
        ordersTotalCounter.increment();

        try {
            if (order.getTotalAmount() < minAmount) {
                logger.warn("Сумма заказа {} ниже минимальной ({})", 
                        order.getTotalAmount(), minAmount);
                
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
        PrometheusMeterRegistry registry = new PrometheusMeterRegistry(
                io.micrometer.prometheus.PrometheusConfig.DEFAULT
        );
        
        OrderRepository repository = new InMemoryOrderRepository();
        OrderService service = new OrderService(repository, 20, registry);

        Order validOrder = new Order(
                new Customer(1, "Ivan"),
                List.of(new Dish("Pizza", 50))
        );
        service.createOrder(validOrder);

        Order invalidOrder = new Order(
                new Customer(2, "Anna"),
                List.of(new Dish("Burger", 10))
        );
        service.createOrder(invalidOrder);


        service.createOrder(new Order(new Customer(1, "User1"), List.of(new Dish("Pizza", 50))));
        Thread.sleep(6000); 

        service.createOrder(new Order(new Customer(2, "User2"), List.of(new Dish("Burger", 40))));
        Thread.sleep(6000);

        service.createOrder(new Order(new Customer(3, "User3"), List.of(new Dish("Sushi", 60))));
        Thread.sleep(6000);

        service.createOrder(new Order(new Customer(4, "User4"), List.of(new Dish("Water", 5))));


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
        
        System.out.println("Откройте http://localhost:8081/metrics в браузере");
        System.out.println("Приложение работает. Нажмите Ctrl+C для остановки.");
    }
}



// mvn clean package -DskipTests
// & "C:\Program Files\Eclipse Adoptium\jdk-17.0.20.101-hotspot\bin\java.exe" -jar target/delivery-app.jar