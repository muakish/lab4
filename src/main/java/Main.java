
import model.Customer;
import model.Dish;
import model.Order;

import repository.InMemoryOrderRepository;
import repository.OrderRepository;
import io.micrometer.core.instrument.Timer;
import service.OrderService;

import io.micrometer.prometheusmetrics.PrometheusMeterRegistry;
import io.micrometer.prometheusmetrics.PrometheusConfig;

import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

public class Main {

    public static void main(String[] args) throws IOException {

        // 1. Создаем реестр метрик Prometheus
        PrometheusMeterRegistry meterRegistry =
                new PrometheusMeterRegistry(PrometheusConfig.DEFAULT);

        // 2. Создаем репозиторий заказов
        OrderRepository repository =
                new InMemoryOrderRepository();

        // 3. Создаем сервис заказов
        // Передаем ему Prometheus Registry
        OrderService orderService =
                new OrderService(repository, 500, meterRegistry);
        Timer orderDuration = Timer.builder("food_order_duration")
                .description("Food order processing duration")
                .register(meterRegistry);
        // 4. Создаем HTTP-сервер
        HttpServer server = HttpServer.create(
                new InetSocketAddress(8080), 0);

        // 5. Создаем адрес /metrics
        server.createContext("/metrics", exchange -> {

            // Получаем все зарегистрированные метрики
            String response = meterRegistry.scrape();

            // Преобразуем текст в байты
            byte[] responseBytes =
                    response.getBytes(StandardCharsets.UTF_8);

            // Указываем формат ответа
            exchange.getResponseHeaders().set(
                    "Content-Type",
                    "text/plain; version=0.0.4; charset=utf-8"
            );

            // Отправляем HTTP-ответ
            exchange.sendResponseHeaders(200, responseBytes.length);

            // Записываем метрики в ответ
            try (var output = exchange.getResponseBody()) {
                output.write(responseBytes);
            }
        });

        // 6. Запускаем HTTP-сервер
        server.start();

        System.out.println(
                "Prometheus metrics: http://localhost:8080/metrics"
        );

        // 7. Создаем клиента
        Customer customer =
                new Customer(1, "Иван");

        // 8. Создаем блюда
        Dish pizza =
                new Dish(1, "Пицца", 600);

        Dish fries =
                new Dish(3, "Картошка", 200);

        // 9. Создаем заказ
        Order order =
                new Order(1, customer);

        order.addDish(pizza);
        order.addDish(fries);

        System.out.println("Клиент: " + customer.getName());

        System.out.println(
                "Сумма заказа: " + order.getTotalAmount()
        );

// Первая успешная операция
        orderDuration.record(() -> orderService.createOrder(order));

        System.out.println("Первый заказ оформлен!");

// Вторая успешная операция
        Order order2 = new Order(2, customer);
        order2.addDish(pizza);

        orderDuration.record(() -> orderService.createOrder(order2));

        System.out.println("Второй заказ оформлен!");

// Ошибочная операция
        Order order3 = new Order(3, customer);
        order3.addDish(new Dish(4, "Чай", 100));

        try {
            orderDuration.record(() -> orderService.createOrder(order3));
        } catch (IllegalArgumentException e) {
            System.out.println("Ошибка: " + e.getMessage());
        }
    }
}
