package config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class ApplicationConfig {
    private final String environment;
    private final double minimumOrderAmount;
    private final double deliveryCost;

    private ApplicationConfig(
            String environment,
            double minimumOrderAmount,
            double deliveryCost) {
        this.environment = environment;
        this.minimumOrderAmount = minimumOrderAmount;
        this.deliveryCost = deliveryCost;
    }

    public static ApplicationConfig load(Path path) {
        if (path == null || !Files.isRegularFile(path)) {
            throw new IllegalArgumentException(
                    "Файл конфигурации не найден: " + path);
        }

        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(path)) {
            properties.load(input);
        } catch (IOException exception) {
            throw new IllegalArgumentException(
                    "Не удалось прочитать конфигурацию", exception);
        }

        String environment = required(properties, "app.environment");
        if (!environment.equals("dev") && !environment.equals("test")) {
            throw new IllegalArgumentException(
                    "Неподдерживаемое окружение: " + environment);
        }

        double minimum = parseNumber(
                required(properties, "delivery.min-order-amount"),
                "delivery.min-order-amount");
        double delivery = parseNumber(
                required(properties, "delivery.cost"),
                "delivery.cost");

        if (minimum <= 0) {
            throw new IllegalArgumentException(
                    "Минимальная сумма заказа должна быть больше нуля");
        }
        if (delivery < 0) {
            throw new IllegalArgumentException(
                    "Стоимость доставки не может быть отрицательной");
        }

        return new ApplicationConfig(environment, minimum, delivery);
    }

    private static String required(Properties properties, String key) {
        String value = properties.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    "Отсутствует обязательная настройка: " + key);
        }
        return value.trim();
    }

    private static double parseNumber(String value, String key) {
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(
                    "Настройка " + key + " должна быть числом", exception);
        }
    }

    public String getEnvironment() {
        return environment;
    }

    public double getMinimumOrderAmount() {
        return minimumOrderAmount;
    }

    public double getDeliveryCost() {
        return deliveryCost;
    }
}
