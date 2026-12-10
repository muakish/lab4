package service;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import model.Order;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import repository.OrderRepository;

public class OrderService {
    private static final Logger logger =
            LoggerFactory.getLogger(OrderService.class);
    private static final double ADMIN_PROMO_DISCOUNT = 0.10;

    private final OrderRepository repository;
    private final double minimumOrderAmount;
    private final double deliveryCost;
    private final String adminPromoSecret;
    private final Counter ordersTotal;
    private final Counter ordersSuccess;
    private final Counter ordersError;

    public OrderService(OrderRepository repository, double minimumOrderAmount) {
        this(repository, minimumOrderAmount, 0, null, new SimpleMeterRegistry());
    }

    public OrderService(
            OrderRepository repository,
            double minimumOrderAmount,
            MeterRegistry meterRegistry) {
        this(repository, minimumOrderAmount, 0, null, meterRegistry);
    }

    public OrderService(
            OrderRepository repository,
            double minimumOrderAmount,
            double deliveryCost,
            String adminPromoSecret) {
        this(repository, minimumOrderAmount, deliveryCost,
                adminPromoSecret, new SimpleMeterRegistry());
    }

    public OrderService(
            OrderRepository repository,
            double minimumOrderAmount,
            double deliveryCost,
            String adminPromoSecret,
            MeterRegistry meterRegistry) {
        if (repository == null || meterRegistry == null) {
            throw new IllegalArgumentException(
                    "Репозиторий и реестр метрик обязательны");
        }
        if (!Double.isFinite(minimumOrderAmount)
                || minimumOrderAmount <= 0) {
            throw new IllegalArgumentException(
                    "Минимальная сумма заказа должна быть больше нуля");
        }
        if (!Double.isFinite(deliveryCost) || deliveryCost < 0) {
            throw new IllegalArgumentException(
                    "Стоимость доставки не может быть отрицательной");
        }

        this.repository = repository;
        this.minimumOrderAmount = minimumOrderAmount;
        this.deliveryCost = deliveryCost;
        this.adminPromoSecret = adminPromoSecret;

        ordersTotal = Counter.builder("food.orders")
                .description("Total number of food order attempts")
                .register(meterRegistry);
        ordersSuccess = Counter.builder("food.orders.success")
                .description("Number of successful food orders")
                .register(meterRegistry);
        ordersError = Counter.builder("food.orders.error")
                .description("Number of failed food order attempts")
                .register(meterRegistry);
    }

    public void createOrder(Order order) {
        ordersTotal.increment();
        logger.info("Начато оформление заказа");

        try {
            validateOrder(order);
            repository.save(order);
            ordersSuccess.increment();
            logger.info("Заказ успешно оформлен");
        } catch (RuntimeException exception) {
            ordersError.increment();
            logger.error("Ошибка при оформлении заказа", exception);
            throw exception;
        }
    }

    public double calculateTotal(Order order) {
        validateOrder(order);
        return order.getTotalAmount() + deliveryCost;
    }

    public double applyAdminPromoCode(Order order, String providedSecret) {
        validateOrder(order);
        if (adminPromoSecret == null || adminPromoSecret.isBlank()) {
            throw new IllegalStateException(
                    "Административный промокод не настроен");
        }
        if (providedSecret == null || !adminPromoSecret.equals(providedSecret)) {
            throw new SecurityException(
                    "Недействительный административный секрет");
        }
        double discountedFoodAmount =
                order.getTotalAmount() * (1 - ADMIN_PROMO_DISCOUNT);
        return discountedFoodAmount + deliveryCost;
    }

    private void validateOrder(Order order) {
        if (order == null) {
            throw new IllegalArgumentException("Заказ не может быть null");
        }
        if (!Double.isFinite(order.getTotalAmount())
                || order.getTotalAmount() < minimumOrderAmount) {
            logger.warn("Заказ отклонен: сумма меньше минимальной");
            throw new IllegalArgumentException(
                    "Сумма заказа меньше минимальной");
        }
    }

    public Order findOrderById(int id) {
        return repository.findById(id);
    }
}
