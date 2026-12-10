package service;

import model.Customer;
import model.Dish;
import model.Order;
import org.junit.jupiter.api.Test;
import repository.InMemoryOrderRepository;
import repository.OrderRepository;

import static org.junit.jupiter.api.Assertions.*;

class OrderServiceTest {
    private Order createOrder(double price) {
        Order order = new Order(1, new Customer(1, "Иван"));
        order.addDish(new Dish(1, "Блюдо", price));
        return order;
    }

    @Test
    void shouldCreateOrderWhenAmountIsEnough() {
        OrderRepository repository = new InMemoryOrderRepository();
        OrderService service = new OrderService(repository, 500, 20, null);

        service.createOrder(createOrder(600));

        assertNotNull(repository.findById(1));
    }

    @Test
    void shouldRejectOrderWhenAmountIsTooLow() {
        OrderRepository repository = new InMemoryOrderRepository();
        OrderService service = new OrderService(repository, 500, 20, null);

        assertThrows(IllegalArgumentException.class,
                () -> service.createOrder(createOrder(200)));
        assertNull(repository.findById(1));
    }

    @Test
    void shouldAcceptOrderWhenAmountEqualsMinimum() {
        OrderService service = new OrderService(
                new InMemoryOrderRepository(), 500, 20, null);

        assertEquals(520, service.calculateTotal(createOrder(500)), 0.001);
    }

    @Test
    void shouldCalculateDeliveryInTotal() {
        OrderService service = new OrderService(
                new InMemoryOrderRepository(), 100, 25, null);

        assertEquals(225, service.calculateTotal(createOrder(200)), 0.001);
    }

    @Test
    void shouldRejectNegativeDeliveryCost() {
        assertThrows(IllegalArgumentException.class,
                () -> new OrderService(
                        new InMemoryOrderRepository(), 100, -1, null));
    }

    @Test
    void shouldRejectZeroMinimumOrderAmount() {
        assertThrows(IllegalArgumentException.class,
                () -> new OrderService(
                        new InMemoryOrderRepository(), 0, 10, null));
    }

    @Test
    void shouldRejectNegativeMinimumOrderAmount() {
        assertThrows(IllegalArgumentException.class,
                () -> new OrderService(
                        new InMemoryOrderRepository(), -10, 10, null));
    }

    @Test
    void shouldApplyAdminPromoWithCorrectSecret() {
        OrderService service = new OrderService(
                new InMemoryOrderRepository(), 100, 20,
                "FAKE-ADMIN-SECRET");
        assertEquals(200, service.applyAdminPromoCode(createOrder(200),
                "FAKE-ADMIN-SECRET"), 0.001);
    }

    @Test
    void shouldRejectAdminPromoWithWrongSecret() {
        OrderService service = new OrderService(
                new InMemoryOrderRepository(), 100, 20,
                "FAKE-ADMIN-SECRET");
        assertThrows(SecurityException.class,
                () -> service.applyAdminPromoCode(
                        createOrder(200), "WRONG-SECRET"));
    }
}
