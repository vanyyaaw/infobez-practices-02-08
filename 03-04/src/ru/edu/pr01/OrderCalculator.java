package ru.edu.pr01;

import java.util.Locale;
import java.util.Scanner;

public class OrderCalculator {
    private static final double MAX_DISCOUNT = 30;
    private static final double VAT_RATE = 20;
    private static final int FREE_PROCESSING_THRESHOLD = 35;

    public static boolean isValid(int quantity, double price, double discount) {
        return quantity > 0 && quantity <= 10_000
            && price > 0 && price <= 5_000_000
            && discount >= 0 && discount <= MAX_DISCOUNT;
    }

    public static double calculateBase(int quantity, double price) {
        return quantity * price;
    }

    public static boolean qualifiesForFreeProcessing(int quantity) {
        return quantity >= FREE_PROCESSING_THRESHOLD;
    }

    public static double applyDiscount(double base, double percent) {
        return base - base * percent / 100;
    }

    public static double calculateVat(double net, double percent) {
        return net * percent / 100;
    }

    public static double calculateTotal(int quantity, double unitPrice, double discountPercent, double vatPercent) {
        double base = calculateBase(quantity, unitPrice);
        double net = applyDiscount(base, discountPercent);
        return net + calculateVat(net, vatPercent);
    }

    public static void main(String[] args) {
        try (Scanner input = new Scanner(System.in).useLocale(Locale.ROOT)) {
            System.out.println("Введите количество, цену и скидку в процентах.");
            if (!input.hasNextInt()) {
                System.out.println("Ошибка: количество должно быть целым числом.");
                return;
            }
            int quantity = input.nextInt();
            if (!input.hasNextDouble()) {
                System.out.println("Ошибка: укажите цену числом.");
                return;
            }
            double price = input.nextDouble();
            if (!input.hasNextDouble()) {
                System.out.println("Ошибка: укажите скидку числом.");
                return;
            }
            double discount = input.nextDouble();
            if (!isValid(quantity, price, discount)) {
                System.out.printf("Ошибка диапазона: количество 1–10000, цена (0, 5000000], скидка [0, %.0f].%n", MAX_DISCOUNT);
                return;
            }
            double base = calculateBase(quantity, price);
            double net = applyDiscount(base, discount);
            double vat = calculateVat(net, VAT_RATE);
            System.out.printf(Locale.ROOT,
                "База: %.2f руб.%nСкидка: %.2f руб.%nНДС: %.2f руб.%nИтого: %.2f руб.%n",
                base, base - net, vat, net + vat);
            System.out.printf("Бесплатная обработка: %s.%n",
                qualifiesForFreeProcessing(quantity) ? "да" : "нет");
        }
    }
}
