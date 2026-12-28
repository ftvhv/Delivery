package by.delivery.config;

import java.io.FileInputStream;
import java.io.IOException;
import java.util.Properties;

public class ApplicationConfig {
    private String environment;
    private double minOrderAmount;
    private double deliveryCost;
    private String secretToken;

    public ApplicationConfig(String configPath) {
        Properties props = new Properties();
        try (FileInputStream fis = new FileInputStream(configPath)) {
            props.load(fis);
        } catch (IOException e) {
            throw new RuntimeException("Ошибка загрузки конфигурации: " + configPath, e);
        }
        loadAndValidate(props);
    }

    private void loadAndValidate(Properties props) {
        environment = props.getProperty("app.environment");
        if (environment == null || environment.isBlank()) {
            throw new IllegalArgumentException("Обязательный параметр app.environment отсутствует");
        }

        String minAmountStr = props.getProperty("min.order.amount");
        if (minAmountStr == null) throw new IllegalArgumentException("Параметр min.order.amount отсутствует");
        try {
            minOrderAmount = Double.parseDouble(minAmountStr);
            if (minOrderAmount < 0) throw new IllegalArgumentException("Минимальная сумма не может быть отрицательной");
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Некорректное числовое значение min.order.amount");
        }

        String costStr = props.getProperty("delivery.cost");
        if (costStr == null) throw new IllegalArgumentException("Параметр delivery.cost отсутствует");
        try {
            deliveryCost = Double.parseDouble(costStr);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Некорректное числовое значение delivery.cost");
        }

        secretToken = props.getProperty("app.secret.token");
    }

    public String getEnvironment() { return environment; }
    public double getMinOrderAmount() { return minOrderAmount; }
    public double getDeliveryCost() { return deliveryCost; }
    public String getSecretToken() { return secretToken; }
}