
package service;

import by.delivery.config.ApplicationConfig;
import by.delivery.model.Customer;
import by.delivery.model.Dish;
import by.delivery.model.Order;
import by.delivery.repository.InMemoryOrderRepository;
import by.delivery.repository.OrderRepository;
import by.delivery.service.OrderService;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class OrderServiceTest {
    private ApplicationConfig getConfigWithLimit(double limit) {
        return new ApplicationConfig("config/dev.properties");
    }

    @Test
    void firstTest() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        OrderRepository repository = new InMemoryOrderRepository();
        ApplicationConfig config = new ApplicationConfig("config/dev.properties");
        OrderService service = new OrderService(repository, config, registry);

        Order order = new Order(
                new Customer(1, "Dima"),
                List.of(
                        new Dish("Salad", 25),
                        new Dish("Coffee", 2)
                )
        );

        boolean result = service.createOrder(order);

        assertTrue(result, "Заказ с достаточной суммой должен быть принят");
        assertEquals(1.0, registry.get("delivery_orders_total").counter().count(), 
                "Счетчик общих операций должен увеличиться");
        assertEquals(1.0, registry.get("delivery_orders_success_total").counter().count(), 
                "Счетчик успешных операций должен увеличиться");
    }

    @Test
    void secondTest() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        OrderRepository repository = new InMemoryOrderRepository();
        ApplicationConfig config = new ApplicationConfig("config/dev.properties");
        OrderService service = new OrderService(repository, config, registry);

        Order order = new Order(
                new Customer(1, "Dima"),
                List.of(
                        new Dish("Salad", 1),
                        new Dish("Coffee", 3)
                )
        );

        boolean result = service.createOrder(order);

        assertFalse(result, "Заказ меньше минимальной суммы должен быть отклонён");
        assertEquals(1.0, registry.get("delivery_orders_error_total").counter().count(), 
                "Счетчик ошибок должен увеличиться при низкой сумме");
    }

    @Test
    void thirdTest() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        OrderRepository repository = new InMemoryOrderRepository();
        ApplicationConfig config = new ApplicationConfig("config/dev.properties");
        OrderService service = new OrderService(repository, config, registry);

        Order order = new Order(
                new Customer(1, "Dima"),
                List.of(new Dish("Salad", 20))
        );

        boolean result = service.createOrder(order);

        assertTrue(result, "Заказ на минимальную сумму должен быть принят");
        assertEquals(1.0, registry.get("delivery_orders_success_total").counter().count());
    }

    @Test
    void fourthTest() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        OrderRepository repository = new InMemoryOrderRepository();
        ApplicationConfig config = new ApplicationConfig("config/dev.properties");
        OrderService service = new OrderService(repository, config, registry);

        Order order = new Order(
                new Customer(2, "Ivan"),
                List.of(new Dish("Burger", 20))
        );

        boolean result = service.createOrder(order);
        
        assertTrue(result, "Заказ на минимальную сумму (20) должен быть принят");
        assertEquals(1.0, registry.get("delivery_orders_total").counter().count());
    }
}