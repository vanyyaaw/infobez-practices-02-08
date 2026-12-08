package ru.edu.pr04;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class Order {
    private final Employee employee;
    private final List<OrderItem> items = new ArrayList<>();
    private OrderStatus status = OrderStatus.DRAFT;

    public Order(Employee employee) {
        this.employee = Objects.requireNonNull(employee, "employee is null");
    }

    public static OrderBuilder create() {
        return create(new Employee("DEMO", "Демонстрационный сотрудник"));
    }

    public static OrderBuilder create(Employee employee) {
        return new OrderBuilder(employee);
    }

    private void requireDraft() {
        if (status == OrderStatus.CONFIRMED) throw new IllegalStateException("order is confirmed");
    }

    public void addProduct(Product product, int quantity) {
        requireDraft();
        if (product == null) throw new IllegalArgumentException("product is null");
        for (OrderItem item : items) {
            if (item.getProduct().getId().equals(product.getId())) {
                item.increase(quantity);
                return;
            }
        }
        items.add(new OrderItem(product, quantity));
    }

    public void removeProduct(String productId) {
        requireDraft();
        items.removeIf(item -> item.getProduct().getId().equals(productId));
    }

    public double total() {
        double sum = 0;
        for (OrderItem item : items) sum += item.getLineTotal();
        return sum;
    }

    public void confirm() {
        requireDraft();
        if (items.isEmpty()) throw new IllegalStateException("order is empty");
        status = OrderStatus.CONFIRMED;
    }

    public List<OrderItem> getItems() {
        List<OrderItem> snapshot = new ArrayList<>();
        for (OrderItem item : items) snapshot.add(new OrderItem(item.getProduct(), item.getQuantity()));
        return List.copyOf(snapshot);
    }

    public OrderStatus getStatus() { return status; }
    public Employee getEmployee() { return employee; }
}
