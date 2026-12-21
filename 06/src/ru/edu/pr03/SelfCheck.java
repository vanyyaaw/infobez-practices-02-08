package ru.edu.pr03;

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

    private static void checkFinanceLimit(long amount, boolean urgent, ApprovalRoute expected) {
        ApprovalRoute actual = new ApprovalRouter().route(amount, urgent, RiskLevel.LOW, false);
        System.out.printf("route(%d, %b, LOW, false) -> %s%n", amount, urgent, actual);
        expect(expected, actual);
    }

    private static void unit() {
        test("01 Базовый сценарий 1", () -> { data("10000;true;LOW;true;SECURITY_REVIEW"); });
        test("02 Базовый сценарий 2", () -> { data("10000;true;HIGH;false;DIRECTOR_REVIEW"); });
        test("03 Базовый сценарий 3", () -> { data("10000;false;HIGH;true;SECURITY_REVIEW"); });
        test("04 Базовый сценарий 4", () -> { data("600000;true;LOW;false;FINANCE_REVIEW"); });
        test("05 Базовый сценарий 5", () -> { data("10000;true;LOW;false;FAST_TRACK"); });
        test("06 Сумма равна FINANCE_LIMIT", () -> checkFinanceLimit(500_000L, false, ApprovalRoute.FINANCE_REVIEW));
        test("07 Базовый сценарий 7", () -> { data("10000;false;LOW;false;STANDARD"); });
        test("08 Базовый сценарий 8", () -> { data("10000;false;MEDIUM;false;STANDARD"); });
        test("09 Базовый сценарий 9", () -> { data("10000;false;LOW;true;SECURITY_REVIEW"); });
        test("10 Срочная заявка ниже FINANCE_LIMIT", () -> checkFinanceLimit(499_999L, true, ApprovalRoute.FAST_TRACK));
        test("11 Базовый сценарий 11", () -> { data("500001;false;LOW;false;FINANCE_REVIEW"); });
        test("12 Базовый сценарий 12", () -> { data("-1;true;LOW;false;ERROR"); });
        test("13 Базовый сценарий 13", () -> { data("10000;true;null;false;ERROR"); });
        test("14 Госконтракт имеет приоритет", () -> { data("10000;true;HIGH;false;GOVERNMENT;SECURITY_REVIEW"); });
        test("15 Международный контракт имеет приоритет", () -> { data("10000;false;LOW;true;INTERNATIONAL;DIRECTOR_REVIEW"); });
        test("16 Метод выбора приоритета", () -> { expect(ApprovalRoute.SECURITY_REVIEW, new ApprovalRouter().addContractTypePriority(ContractType.GOVERNMENT)); expect(ApprovalRoute.DIRECTOR_REVIEW, new ApprovalRouter().addContractTypePriority(ContractType.INTERNATIONAL)); });
        test("17 Стандартный контракт оставляет базовые правила", () -> { expect(null, new ApprovalRouter().addContractTypePriority(ContractType.STANDARD)); });
    }


    private static boolean header(String line) { return line.startsWith("amount;"); }

    private static boolean flag(String token) {
        if (!token.equals("true") && !token.equals("false")) {
            throw new IllegalArgumentException("Ожидалось true или false");
        }
        return Boolean.parseBoolean(token);
    }

    private static ApprovalRoute route(String[] fields, int count) {
        if (count != 4 && count != 5) throw new IllegalArgumentException("Ожидалось 4 или 5 значений");
        long amount = Long.parseLong(fields[0]);
        RiskLevel risk = fields[2].equals("null") ? null : RiskLevel.valueOf(fields[2]);
        ContractType type = count == 5 ? ContractType.valueOf(fields[4]) : ContractType.STANDARD;
        return new ApprovalRouter().route(amount, flag(fields[1]), risk, flag(fields[3]), type);
    }

    private static void data(String line) {
        String[] fields = line.split(";", -1);
        String actual;
        try {
            actual = route(fields, fields.length - 1).name();
        } catch (IllegalArgumentException ex) {
            actual = "ERROR";
        }
        expect(fields[fields.length - 1], actual);
    }

    private static void interactive() {
        try (Scanner scanner = new Scanner(System.in)) {
System.out.println("Введите сумму;срочность;риск;персональные_данные[;тип_контракта]");
while (scanner.hasNextLine()) {
    String line = scanner.nextLine();
    if (line.isBlank() || line.equalsIgnoreCase("exit")) return;
    String[] fields = line.split(";", -1);
    try {
        System.out.println("Маршрут: " + route(fields, fields.length));
    } catch (IllegalArgumentException ex) {
        System.out.println("Ошибка: " + ex.getMessage());
    }
}
        }
    }

}
