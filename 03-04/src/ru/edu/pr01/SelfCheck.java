package ru.edu.pr01;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.Locale;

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

    private static void unit() {
        test("01 Типовой расчёт", () -> { expect(200.0, OrderCalculator.calculateBase(2, 100)); expect(180.0, OrderCalculator.applyDiscount(200, 10)); expect(36.0, OrderCalculator.calculateVat(180, 20)); });
        test("02 Минимум количества и скидки", () -> { expect(true, OrderCalculator.isValid(1, 0.01, 0)); });
        test("03 Максимумы", () -> { expect(true, OrderCalculator.isValid(10_000, 5_000_000, 30)); });
        test("04 Количество ноль", () -> { expect(false, OrderCalculator.isValid(0, 100, 0)); });
        test("05 Количество выше максимума", () -> { expect(false, OrderCalculator.isValid(10_001, 100, 0)); });
        test("06 Цена выше максимума", () -> { expect(false, OrderCalculator.isValid(1, 5_000_000.01, 0)); });
        test("07 Скидка выше максимума", () -> { expect(false, OrderCalculator.isValid(1, 100, 30.01)); });
        test("08 Цена ноль", () -> { expect(false, OrderCalculator.isValid(1, 0, 0)); });
        test("09 Цена NaN", () -> { expect(false, OrderCalculator.isValid(1, Double.NaN, 0)); });
        test("10 Обработка ниже порога (34)", () -> expect(false, OrderCalculator.qualifiesForFreeProcessing(34)));
        test("11 Обработка на пороге (35)", () -> expect(true, OrderCalculator.qualifiesForFreeProcessing(35)));
        test("12 Обработка выше порога (36)", () -> expect(true, OrderCalculator.qualifiesForFreeProcessing(36)));
    }


    private static boolean header(String line) { return line.startsWith("quantity;"); }

    private static void data(String line) {
        String[] parts = line.split(";", -1);
        String actual = "ERROR";
        try {
            int quantity = Integer.parseInt(parts[0]);
            double price = Double.parseDouble(parts[1]);
            double discount = Double.parseDouble(parts[2]);
            if (OrderCalculator.isValid(quantity, price, discount)) {
                actual = String.format(Locale.ROOT, "%.2f", OrderCalculator.calculateTotal(quantity, price, discount, 20));
            }
        } catch (NumberFormatException ignored) {
            // Отсутствующее либо некорректное поле означает ошибку формата.
        }
        expect(parts[3], actual);
    }

}
