
package service;

import model.Order;
import repository.OrderRepository;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class OrderService {

    private static final Logger logger =
            LoggerFactory.getLogger(OrderService.class);

    private final OrderRepository repository;
    private final double minimumOrderAmount;

    // Счетчик всех попыток создания заказа
    private final Counter ordersTotal;

    // Счетчик успешно созданных заказов
    private final Counter ordersSuccess;

    // Счетчик ошибок при создании заказов
    private final Counter ordersError;

    // Старый конструктор оставляем,
    // чтобы существующие тесты продолжили работать
    public OrderService(
            OrderRepository repository,
            double minimumOrderAmount) {

        this(repository, minimumOrderAmount,
                new SimpleMeterRegistry());
    }

    // Новый конструктор с поддержкой Micrometer
    public OrderService(
            OrderRepository repository,
            double minimumOrderAmount,
            MeterRegistry meterRegistry) {

        this.repository = repository;
        this.minimumOrderAmount = minimumOrderAmount;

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

        // Увеличиваем общее количество попыток
        ordersTotal.increment();

        logger.info("Начато оформление заказа");

        try {

            // Проверяем минимальную сумму заказа
            if (order.getTotalAmount() < minimumOrderAmount) {

                logger.warn(
                        "Заказ отклонен: сумма меньше минимальной");

                throw new IllegalArgumentException(
                        "Сумма заказа меньше минимальной");
            }

            // Сохраняем заказ
            repository.save(order);

            // Если сохранение прошло успешно,
            // увеличиваем счетчик успешных заказов
            ordersSuccess.increment();

            logger.info("Заказ успешно оформлен");

        } catch (RuntimeException e) {

            // Если произошла ошибка,
            // увеличиваем счетчик ошибок
            ordersError.increment();

            logger.error("Ошибка при оформлении заказа", e);

            throw e;
        }
    }

    public Order findOrderById(int id) {
        return repository.findById(id);
    }
}
