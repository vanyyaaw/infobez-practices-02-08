package ru.edu.pr04;

import java.util.Objects;

public class OrderBuilder {
    private final Order order;
    private int stepCount;

    public OrderBuilder(Employee employee) {
        order = new Order(employee);
    }

    public OrderBuilder addProduct(Product product, int quantity) {
        order.addProduct(product, quantity);
        stepCount++;
        return this;
    }

    public Order confirm() {
        order.confirm();
        stepCount++;
        return order;
    }

    public int getStepCount() { return stepCount; }

    public static int addBuilderStepCount(OrderBuilder builder) {
        return Objects.requireNonNull(builder, "builder is null").getStepCount();
    }
}
