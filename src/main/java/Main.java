import com.sun.net.httpserver.HttpServer;
import config.ApplicationConfig;
import io.micrometer.core.instrument.Timer;
import io.micrometer.prometheusmetrics.PrometheusConfig;
import io.micrometer.prometheusmetrics.PrometheusMeterRegistry;
import model.Customer;
import model.Dish;
import model.Order;
import repository.InMemoryOrderRepository;
import repository.OrderRepository;
import service.OrderService;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

public class Main {
    public static void main(String[] args) throws IOException {
        if (args.length > 0 && args[0].equals("--check-config")) {
            ApplicationConfig config = ApplicationConfig.load(
                    Path.of(args[1]));
            printConfig(config);
            return;
        }

        if (args.length > 0 && args[0].equals("--promo-check")) {
            ApplicationConfig config = ApplicationConfig.load(
                    Path.of(args[1]));
            runPromoCheck(config);
            return;
        }

        Path configPath = args.length > 0
                ? Path.of(args[0]) : Path.of("config/dev.properties");
        ApplicationConfig config = ApplicationConfig.load(configPath);
        printConfig(config);

        PrometheusMeterRegistry meterRegistry =
                new PrometheusMeterRegistry(PrometheusConfig.DEFAULT);
        OrderRepository repository = new InMemoryOrderRepository();
        String promoSecret = System.getenv("ADMIN_PROMO_SECRET");
        OrderService orderService = new OrderService(
                repository,
                config.getMinimumOrderAmount(),
                config.getDeliveryCost(),
                promoSecret,
                meterRegistry);

        Timer orderDuration = Timer.builder("food_order_duration")
                .description("Food order processing duration")
                .register(meterRegistry);

        HttpServer server = HttpServer.create(
                new InetSocketAddress(8081), 0);
        server.createContext("/metrics", exchange -> {
            byte[] response = meterRegistry.scrape()
                    .getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set(
                    "Content-Type",
                    "text/plain; version=0.0.4; charset=utf-8");
            exchange.sendResponseHeaders(200, response.length);
            try (var output = exchange.getResponseBody()) {
                output.write(response);
            }
        });
        server.start();

        Customer customer = new Customer(1, "Иван");
        Order successfulOrder = new Order(1, customer);
        successfulOrder.addDish(new Dish(1, "Пицца", 400));
        successfulOrder.addDish(new Dish(2, "Напиток", 100));

        System.out.println("Клиент: " + customer.getName());
        System.out.println("Сумма товаров: "
                + successfulOrder.getTotalAmount());
        System.out.println("Стоимость доставки: "
                + config.getDeliveryCost());
        System.out.println("Итого: "
                + orderService.calculateTotal(successfulOrder));

        orderDuration.record(() -> orderService.createOrder(successfulOrder));
        System.out.println("Заказ успешно оформлен!");

        Order rejectedOrder = new Order(2, customer);
        rejectedOrder.addDish(new Dish(3, "Чай", 10));
        try {
            orderDuration.record(() -> orderService.createOrder(rejectedOrder));
        } catch (IllegalArgumentException exception) {
            System.out.println("Заказ не оформлен: " + exception.getMessage());
        }

        System.out.println("Метрики доступны на http://localhost:8081/metrics");
        server.stop(0);
    }

    private static void runPromoCheck(ApplicationConfig config) {
        String secret = System.getenv("ADMIN_PROMO_SECRET");
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException(
                    "Не передан тестовый административный секрет");
        }

        Order order = new Order(100, new Customer(100, "Тестовый клиент"));
        order.addDish(new Dish(100, "Тестовый заказ", 500));
        OrderService service = new OrderService(
                new InMemoryOrderRepository(),
                config.getMinimumOrderAmount(),
                config.getDeliveryCost(),
                secret);
        double total = service.applyAdminPromoCode(order, secret);
        System.out.println("Тест применения административного промокода пройден.");
        System.out.println("Итоговая стоимость с промокодом: " + total);
    }

    private static void printConfig(ApplicationConfig config) {
        System.out.println("Окружение: " + config.getEnvironment());
        System.out.println("Минимальная сумма заказа: "
                + config.getMinimumOrderAmount());
        System.out.println("Стоимость доставки: "
                + config.getDeliveryCost());
    }
}
