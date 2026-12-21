package ru.edu.pr02;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.Locale;
import java.util.Arrays;
import static ru.edu.pr02.TimesheetAnalyzer.*;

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

    private static void checkInvalidHoursFormat(String input, int position) {
        try {
            parseHours(input);
        } catch (IllegalArgumentException ex) {
            expect("Ошибка: позиция " + position + " -- неверный формат", ex.getMessage());
            System.out.printf("parseHours(\"%s\") -> %s%n", input, ex.getMessage());
            return;
        }
        throw new AssertionError("Ожидалась ошибка формата для " + input);
    }

    private static void unit() {
        test("01 Разбор пяти значений", () -> { expect("[8, 9, 10, 8, 8]", Arrays.toString(parseHours("8;9;10;8;8"))); });
        test("02 Пустая строка", () -> { error(IllegalArgumentException.class, () -> parseHours("")); });
        test("03 Вне диапазона", () -> { error(IllegalArgumentException.class, () -> parseHours("8;8;17;8;8")); });
        test("04 Неверный формат", () -> checkInvalidHoursFormat("8;abc;8;8;8", 2));
        test("05 Четыре значения", () -> { error(IllegalArgumentException.class, () -> parseHours("8;8;8;8")); });
        test("06 Лишний разделитель", () -> { error(IllegalArgumentException.class, () -> parseHours("8;8;8;8;8;")); });
        test("07 Ведущий ноль", () -> checkInvalidHoursFormat("08;8;8;8;8", 1));
        test("08 Типовая сумма", () -> { expect(43, total(new int[]{8,9,10,8,8})); });
        test("09 Минимальная сумма", () -> { expect(0, total(new int[5])); });
        test("10 Максимальная сумма", () -> { expect(80, total(new int[]{16,16,16,16,16})); });
        test("11 Типовое среднее", () -> { expect(8.6, average(new int[]{8,9,10,8,8})); });
        test("12 Целое среднее", () -> { expect(8.0, average(new int[]{8,8,8,8,8})); });
        test("13 Дробное среднее", () -> { expect(7.8, average(new int[]{7,8,9,8,7})); });
        test("14 Нет дневной переработки", () -> { expect(0, overtimeDays(new int[]{8,8,8,8,8})); });
        test("15 Два дня переработки", () -> { expect(2, overtimeDays(new int[]{9,8,7,10,8})); });
        test("16 Восемь часов не считаются", () -> { expect(1, overtimeDays(new int[]{8,9,8,8,8})); });
        test("17 Неделя ровно 40", () -> { expect(0, weeklyOvertime(new int[]{8,8,8,8,8})); });
        test("18 Неделя 50", () -> { expect(10, weeklyOvertime(new int[]{10,10,10,10,10})); });
        test("19 Неделя меньше 40", () -> { expect(0, weeklyOvertime(new int[]{6,6,6,6,6})); });
        test("20 Разбор с комментарием", () -> { expect(43, total(parseHours("8;9;10;8;8# текст;ещё"))); });
        test("21 Выходной обнуляет среднее", () -> { expect(0.0, average(parseHours("8;0;8;8;8"))); });
        test("22 Удаление от первого знака", () -> { expect("8;8", addCommentlessLine("8;8#a#b")); });
        test("23 Строка без комментария", () -> { expect("8;8", addCommentlessLine("8;8")); });
    }


    private static boolean header(String line) { return false; }

    private static String analyze(String input) {
        int[] hours = parseHours(input);
        return String.format(Locale.ROOT, "OK:sum=%d,avg=%.2f,od=%d,wo=%d",
            total(hours), average(hours), overtimeDays(hours), weeklyOvertime(hours));
    }

    private static void data(String line) {
        String[] fields = line.split("\\|", -1);
        expect(3, fields.length);
        String input = fields[0].equals("EMPTY") ? "" : fields[0];
        String actual;
        try {
            actual = analyze(input);
        } catch (IllegalArgumentException ex) {
            actual = "ERROR:" + ex.getMessage().substring("Ошибка: ".length()).split(" -- ", 2)[0];
        }
        expect(fields[1], actual);
    }

    private static void interactive() {
        try (Scanner scanner = new Scanner(System.in)) {
System.out.println("Введите пять значений через точку с запятой. Для выхода — exit.");
while (scanner.hasNextLine()) {
    String line = scanner.nextLine();
    if (line.isBlank() || line.equalsIgnoreCase("exit")) return;
    try {
        System.out.println(analyze(line));
    } catch (IllegalArgumentException ex) {
        System.out.println(ex.getMessage());
    }
}
        }
    }

}
