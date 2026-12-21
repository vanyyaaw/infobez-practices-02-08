package ru.edu.pr04;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.Locale;

import java.util.Scanner;
public class SelfCheck {
    private static int passed;
    private static int failed;

    private static void expect(Object expected, Object actual) {
        if (!Objects.equals(expected, actual)) {
            throw new AssertionError("ожидалось " + expected + ", получено " + actual);
        }
    }

    private static void error(Class<? extends RuntimeException> expected, Runnable action) {
        try {
            action.run();
        } catch (RuntimeException ex) {
            if (expected.isInstance(ex)) return;
            throw new AssertionError("ожидалось " + expected.getSimpleName() + ", получено " + ex, ex);
        }
        throw new AssertionError("ожидалось исключение " + expected.getSimpleName());
    }

    private static void test(String title, Runnable action) {
        try {
            action.run();
            passed++;
            System.out.println("PASS " + title);
        } catch (RuntimeException | AssertionError ex) {
            failed++;
            System.out.println("FAIL " + title + " — " + ex.getMessage());
        }
    }

    public static void main(String[] args) throws Exception {
        if (args.length > 0 && args[0].equals("--interactive")) {
            interactive();
            return;
        }
        unit();
        int number = 0;
        for (String line : Files.readAllLines(Path.of("data/sample.csv"))) {
            number++;
            if (line.isBlank() || line.startsWith("#") || header(line)) continue;
            test("data/" + number, () -> data(line));
        }
        System.out.printf("PASS=%d FAIL=%d%n", passed, failed);
        if (failed != 0) System.exit(1);
    }

    private static void checkInvalidProduct(String example, String expectedMessage, Runnable createProduct) {
        try {
            createProduct.run();
        } catch (IllegalArgumentException ex) {
            System.out.printf("%s -> %s: %s%n", example, ex.getClass().getSimpleName(), ex.getMessage());
            expect(expectedMessage, ex.getMessage());
            return;
        }
        throw new AssertionError("Ожидалось исключение для " + example);
    }

    private static void unit() {
        test("01 Товар создан", () -> { expect("P", product().getId()); });
        test("02 Пустой id null", () -> { error(IllegalArgumentException.class, () -> new Product(null, "P", 1)); });
        test("03 Пустой id", () -> checkInvalidProduct(
            "Product(\"\", \"Monitor\", 100)", "id is null or blank", () -> new Product("", "Monitor", 100)));
        test("04 Имя null", () -> checkInvalidProduct(
            "Product(\"M01\", null, 100)", "name is null or blank", () -> new Product("M01", null, 100)));
        test("05 Нулевая цена", () -> { error(IllegalArgumentException.class, () -> new Product("P", "P", 0)); });
        test("06 Отрицательная цена", () -> { error(IllegalArgumentException.class, () -> new Product("P", "P", -100)); });
        test("07 Корректная позиция", () -> { expect(2, new OrderItem(product(), 2).getQuantity()); });
        test("08 Количество 0", () -> { error(IllegalArgumentException.class, () -> new OrderItem(product(), 0)); });
        test("09 Количество 101", () -> { error(IllegalArgumentException.class, () -> new OrderItem(product(), 101)); });
        test("10 Количество 1", () -> { expect(1, new OrderItem(product(), 1).getQuantity()); });
        test("11 Количество 100", () -> { expect(100, new OrderItem(product(), 100).getQuantity()); });
        test("12 Увеличение количества", () -> { OrderItem item = new OrderItem(product(), 2); item.increase(3); expect(5, item.getQuantity()); });
        test("13 Разные товары", () -> { Order order = order(); order.addProduct(product(), 2); order.addProduct(new Product("Q", "Второй", 4), 2); expect(2, order.getItems().size()); });
        test("14 Повтор товара", () -> { Order order = order(); order.addProduct(product(), 2); order.addProduct(product(), 3); expect(1, order.getItems().size()); expect(5, order.getItems().get(0).getQuantity()); });
        test("15 Сумма позиций", () -> { Order order = order(); order.addProduct(product(), 2); order.addProduct(new Product("Q", "Второй", 4), 2); expect(14.0, order.total()); });
        test("16 Подтверждение", () -> { Order order = order(); order.addProduct(product(), 1); order.confirm(); expect(OrderStatus.CONFIRMED, order.getStatus()); });
        test("17 Пустой заказ", () -> { error(IllegalStateException.class, order()::confirm); });
        test("18 Добавление после подтверждения", () -> { Order order = Order.create().addProduct(product(), 1).confirm(); error(IllegalStateException.class, () -> order.addProduct(product(), 1)); });
        test("19 Цепочка Builder", () -> { Order result = Order.create().addProduct(product(), 2).addProduct(product(), 3).confirm(); expect(5, result.getItems().get(0).getQuantity()); });
        test("20 Пустой Builder", () -> { error(IllegalStateException.class, Order.create()::confirm); });
        test("21 Два шага Builder", () -> { OrderBuilder builder = Order.create(); builder.addProduct(product(), 2).confirm(); expect(2, OrderBuilder.addBuilderStepCount(builder)); });
        test("22 Неуспешный шаг не учитывается", () -> { OrderBuilder builder = Order.create(); error(IllegalStateException.class, builder::confirm); expect(0, OrderBuilder.addBuilderStepCount(builder)); });
        test("23 Снимок защищает количество", () -> { Order order = Order.create().addProduct(product(), 1).confirm(); order.getItems().get(0).increase(1); expect(3.0, order.total()); });
    }


    private static final Employee EMPLOYEE = new Employee("E01", "Сотрудник");
    private static final Order DATA_ORDER = order();

    private static Product product() { return new Product("P", "Товар", 3); }
    private static Order order() { return new OrderService().createOrder(EMPLOYEE); }

    private static boolean header(String line) { return line.startsWith("productId;"); }

    private static OrderItem find(Order order, String id) {
        for (OrderItem item : order.getItems()) if (item.getProduct().getId().equals(id)) return item;
        return null;
    }

    private static String add(Order order, String[] fields) {
        if (fields.length < 4) throw new IllegalArgumentException("Четыре поля обязательны");
        for (int i = 0; i < 4; i++) {
            if (!fields[i].equals(fields[i].strip())) throw new IllegalArgumentException("лишние пробелы");
        }
        Product product = new Product(fields[0], fields[1], Double.parseDouble(fields[2]));
        boolean merged = find(order, product.getId()) != null;
        order.addProduct(product, Integer.parseInt(fields[3]));
        return "OK:" + (merged ? "merged," : "") + "qty=" + find(order, product.getId()).getQuantity();
    }

    private static void data(String line) {
        String[] fields = line.split(";", -1);
        switch (fields[0]) {
            case "TOTAL" -> {
                expect(fields[1], "positions=" + DATA_ORDER.getItems().size());
                expect(fields[2], String.format(Locale.ROOT, "sum=%.2f", DATA_ORDER.total()));
            }
            case "BUILDER" -> builderData(fields);
            default -> {
                expect(5, fields.length);
                String actual;
                try {
                    actual = add(DATA_ORDER, fields);
                } catch (IllegalArgumentException ex) {
                    actual = "SKIP:" + ex.getMessage();
                } catch (IllegalStateException ex) {
                    actual = "ERROR:IllegalStateException";
                }
                if (fields[4].startsWith("SKIP:") && actual.startsWith(fields[4])) return;
                expect(fields[4], actual);
            }
        }
    }

    private static void builderData(String[] fields) {
        expect(5, fields.length);
        OrderBuilder builder = Order.create(EMPLOYEE);
        String actual;
        try {
            for (String token : fields[1].split(",")) {
                if (!token.isEmpty()) builder.addProduct(product(), Integer.parseInt(token));
            }
            Order order = builder.confirm();
            actual = "OK:qty=" + order.getItems().get(0).getQuantity();
        } catch (IllegalStateException | IllegalArgumentException ex) {
            actual = "ERROR:" + ex.getClass().getSimpleName();
        }
        expect(fields[4], actual);
        expect(Integer.parseInt(fields[2]), OrderBuilder.addBuilderStepCount(builder));
    }

    private static void interactive() {
        try (Scanner scanner = new Scanner(System.in)) {
Order order = order();
System.out.println("Введите id;название;цена;количество или confirm.");
while (scanner.hasNextLine()) {
    String line = scanner.nextLine();
    if (line.isBlank() || line.equalsIgnoreCase("exit")) return;
    try {
        if (line.equalsIgnoreCase("confirm")) {
            order.confirm();
            System.out.println(order.getStatus());
        } else {
            System.out.println(add(order, line.split(";", -1)));
        }
        System.out.printf(Locale.ROOT, "Итого: %.2f%n", order.total());
    } catch (IllegalArgumentException | IllegalStateException ex) {
        System.out.println("Ошибка: " + ex.getMessage());
    }
}
        }
    }

}
