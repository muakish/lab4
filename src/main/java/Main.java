import config.ApplicationConfig;
import model.Customer;
import model.Dish;
import model.Order;
import repository.InMemoryOrderRepository;
import repository.OrderRepository;
import service.OrderService;

import java.nio.file.Path;

public class Main {
    public static void main(String[] args) {
        try {
            Path configPath = resolveConfigPath(args);
            ApplicationConfig config = ApplicationConfig.load(configPath);
            runSmokeScenario(config);
        } catch (Exception exception) {
            System.err.println("ОШИБКА ЗАПУСКА/ПРОВЕРКИ: " + exception.getMessage());
            exception.printStackTrace(System.err);
            System.exit(1);
        }
    }

    private static Path resolveConfigPath(String[] args) {
        String configured = System.getProperty("app.config");
        if (configured != null && !configured.isBlank()) return Path.of(configured);
        if (args.length > 0) return Path.of(args[0]);
        return Path.of("config/dev.properties");
    }

    private static void runSmokeScenario(ApplicationConfig config) {
        System.out.println("=== FOOD DELIVERY APPLICATION ===");
        System.out.println("Окружение: " + config.getEnvironment());
        System.out.println("Минимальная сумма заказа: " + config.getMinimumOrderAmount());
        System.out.println("Стоимость доставки: " + config.getDeliveryCost());

        OrderRepository repository = new InMemoryOrderRepository();
        OrderService service = new OrderService(repository,
                config.getMinimumOrderAmount(), config.getDeliveryCost(), null);

        Customer customer = new Customer(1, "Иван");
        Order validOrder = new Order(1, customer);
        validOrder.addDish(new Dish(1, "Пицца", 400));
        validOrder.addDish(new Dish(2, "Напиток", 100));

        double total = service.calculateTotal(validOrder);
        service.createOrder(validOrder);
        if (repository.findById(1) == null)
            throw new IllegalStateException("Smoke test: корректный заказ не сохранен");
        System.out.println("УСПЕХ: заказ на " + validOrder.getTotalAmount()
                + " руб. оформлен; итог с доставкой: " + total + " руб.");

        Order tooSmallOrder = new Order(2, customer);
        tooSmallOrder.addDish(new Dish(3, "Чай", 10));
        boolean rejected = false;
        try {
            service.createOrder(tooSmallOrder);
        } catch (IllegalArgumentException expected) {
            rejected = true;
            System.out.println("ОЖИДАЕМЫЙ ОТКАЗ: " + expected.getMessage());
        }
        if (!rejected || repository.findById(2) != null)
            throw new IllegalStateException("Smoke test: заказ ниже минимума не был отклонен");

        System.out.println("SMOKE TEST PASSED");
    }
}
