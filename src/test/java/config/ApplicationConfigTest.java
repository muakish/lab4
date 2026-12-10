package config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ApplicationConfigTest {
    @TempDir
    Path tempDir;

    @Test
    void shouldLoadDevConfiguration() {
        ApplicationConfig config = ApplicationConfig.load(
                Path.of("config/dev.properties"));

        assertEquals("dev", config.getEnvironment());
        assertEquals(100, config.getMinimumOrderAmount(), 0.001);
        assertEquals(20, config.getDeliveryCost(), 0.001);
    }

    @Test
    void shouldLoadTestConfiguration() {
        ApplicationConfig config = ApplicationConfig.load(
                Path.of("config/test.properties"));

        assertEquals("test", config.getEnvironment());
        assertEquals(300, config.getMinimumOrderAmount(), 0.001);
        assertEquals(50, config.getDeliveryCost(), 0.001);
    }

    @Test
    void shouldRejectNegativeDeliveryCost() throws Exception {
        Path file = writeConfig("dev", "100", "-5");
        assertThrows(IllegalArgumentException.class,
                () -> ApplicationConfig.load(file));
    }

    @Test
    void shouldRejectInvalidMinimumAmount() throws Exception {
        Path file = writeConfig("dev", "0", "10");
        assertThrows(IllegalArgumentException.class,
                () -> ApplicationConfig.load(file));
    }

    @Test
    void shouldRejectNonNumericValue() throws Exception {
        Path file = writeConfig("dev", "abc", "10");
        assertThrows(IllegalArgumentException.class,
                () -> ApplicationConfig.load(file));
    }

    @Test
    void shouldRejectUnsupportedEnvironment() throws Exception {
        Path file = writeConfig("production", "100", "10");
        assertThrows(IllegalArgumentException.class,
                () -> ApplicationConfig.load(file));
    }

    @Test
    void shouldRejectMissingFile() {
        assertThrows(IllegalArgumentException.class,
                () -> ApplicationConfig.load(tempDir.resolve("missing.properties")));
    }

    private Path writeConfig(String environment, String minimum, String delivery)
            throws Exception {
        Path file = tempDir.resolve("application.properties");
        Files.writeString(file,
                "app.environment=" + environment + "\n"
                + "delivery.min-order-amount=" + minimum + "\n"
                + "delivery.cost=" + delivery + "\n");
        return file;
    }
}
