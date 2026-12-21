package ru.edu.pr05;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.Locale;
import java.time.LocalDate;
import java.util.List;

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

    private static void unit() {
        test("01 Конструктор", () -> { expect(TripStatus.DRAFT, trip().getStatus()); });
        test("02 Идентификатор null", () -> { error(IllegalArgumentException.class, () -> new BusinessTrip(null, END, END)); });
        test("03 Пустой идентификатор", () -> { error(IllegalArgumentException.class, () -> new BusinessTrip("", END, END)); });
        test("04 Дата начала null", () -> { error(IllegalArgumentException.class, () -> new BusinessTrip("T", null, END)); });
        test("05 Дата начала позже даты окончания", () -> {
            LocalDate start = LocalDate.of(2026, 10, 12);
            LocalDate end = LocalDate.of(2026, 10, 10);
            try {
                new BusinessTrip("T", start, end);
            } catch (IllegalArgumentException ex) {
                System.out.printf("start=%s, end=%s -> %s: %s%n",
                    start, end, ex.getClass().getSimpleName(), ex.getMessage());
                expect("start must be <= end", ex.getMessage());
                return;
            }
            throw new AssertionError("Ожидалась ошибка порядка дат");
        });
        test("06 Отправка из DRAFT", () -> { BusinessTrip t = trip(); t.submit(); expect(TripStatus.SUBMITTED, t.getStatus()); });
        test("07 Повторная отправка", () -> { BusinessTrip t = trip(); t.submit(); error(IllegalStateException.class, t::submit); });
        test("08 Одобрение", () -> { expect(TripStatus.APPROVED, approved().getStatus()); });
        test("09 Одобрение черновика", () -> { error(IllegalStateException.class, trip()::approve); });
        test("10 Отклонение с причиной длины 10", () -> { BusinessTrip t = trip(); t.submit(); t.reject("0123456789"); expect(TripStatus.REJECTED, t.getStatus()); expect("0123456789", t.getRejectionReason()); });
        test("11 Короткая причина", () -> { BusinessTrip t = trip(); t.submit(); error(IllegalArgumentException.class, () -> t.reject("abc")); });
        test("12 Отклонение черновика", () -> { error(IllegalStateException.class, () -> trip().reject("0123456789")); });
        test("13 Отмена черновика", () -> { BusinessTrip t = trip(); t.cancel(); expect(TripStatus.CANCELLED, t.getStatus()); });
        test("14 Отмена после завершения", () -> { BusinessTrip t = approved(); t.complete(END); error(IllegalStateException.class, t::cancel); });
        test("15 Завершение в дату end", () -> { BusinessTrip t = approved(); t.complete(END); expect(TripStatus.COMPLETED, t.getStatus()); });
        test("16 Завершение из SUBMITTED", () -> { BusinessTrip t = trip(); t.submit(); error(IllegalStateException.class, () -> t.complete(END)); });
        test("17 Завершение раньше end", () -> { error(IllegalStateException.class, () -> approved().complete(END.minusDays(1))); });
        test("18 Чтение причины", () -> { BusinessTrip t = trip(); t.submit(); t.reject("Нет финансирования"); expect("Нет финансирования", t.getRejectionReason()); });
        test("19 Продление и задержка 6 дней", () -> { BusinessTrip t = approved(); t.extend(); error(IllegalStateException.class, () -> t.complete(END.plusDays(6))); expect(TripStatus.APPROVED, t.getStatus()); });
        test("20 Завершение при задержке 7 дней", () -> { BusinessTrip t = approved(); t.extend(); t.complete(END.plusDays(7)); expect(TripStatus.COMPLETED, t.getStatus()); });
        test("21 Обычная командировка", () -> { expect(false, BusinessTrip.addExtendedStatus(trip())); });
        test("22 Продлённая командировка", () -> { BusinessTrip t = approved(); t.extend(); expect(true, BusinessTrip.addExtendedStatus(t)); });
        test("23 Поиск в сервисе", () -> { BusinessTripService service = new BusinessTripService(); BusinessTrip t = service.create("A", END, END); t.submit(); expect(List.of(t), service.findByStatus(TripStatus.SUBMITTED)); });
        test("24 Даты начала и окончания совпадают", () -> {
            LocalDate date = LocalDate.of(2026, 10, 10);
            BusinessTrip trip = new BusinessTrip("T", date, date);
            System.out.printf("start=%s, end=%s -> %s%n", trip.getStart(), trip.getEnd(), trip.getStatus());
            expect(date, trip.getStart());
            expect(date, trip.getEnd());
            expect(TripStatus.DRAFT, trip.getStatus());
        });
    }


    private static final LocalDate END = LocalDate.of(2026, 10, 12);
    private static BusinessTrip trip() { return new BusinessTrip("T", END.minusDays(2), END); }

    private static BusinessTrip approved() {
        BusinessTrip trip = trip();
        trip.submit();
        trip.approve();
        return trip;
    }

    private static boolean header(String line) { return line.startsWith("id;"); }

    private static void action(BusinessTrip trip, String command, LocalDate today) {
        String[] parts = command.split(":", 2);
        switch (parts[0]) {
            case "SUBMIT" -> trip.submit();
            case "APPROVE" -> trip.approve();
            case "REJECT" -> trip.reject(parts.length == 2 ? parts[1] : "Нет финансирования");
            case "CANCEL" -> trip.cancel();
            case "EXTEND" -> trip.extend();
            case "COMPLETE" -> trip.complete(parts.length == 2 ? LocalDate.parse(parts[1]) : today);
            default -> throw new IllegalArgumentException("Неизвестная команда: " + command);
        }
    }

    private static String exercise(String[] fields) {
        BusinessTrip trip;
        try {
            for (int i = 0; i < 4; i++) {
                if (!fields[i].equals(fields[i].strip())) throw new IllegalArgumentException("лишние пробелы");
            }
            trip = new BusinessTrip(fields[0], LocalDate.parse(fields[1]), LocalDate.parse(fields[2]));
        } catch (IllegalArgumentException | java.time.DateTimeException ex) {
            return "SKIP:" + ex.getMessage();
        }
        try {
            for (String command : fields[3].split(",")) {
                if (command.equals("EXTENDED")) return "OK:extended=" + BusinessTrip.addExtendedStatus(trip);
                action(trip, command, LocalDate.now());
            }
            return "OK:status=" + trip.getStatus();
        } catch (IllegalArgumentException | IllegalStateException ex) {
            return "ERROR:" + ex.getClass().getSimpleName();
        }
    }

    private static void data(String line) {
        String[] fields = line.split(";", -1);
        expect(5, fields.length);
        String expected = switch (fields[4]) {
            case "ERROR:ISE" -> "ERROR:IllegalStateException";
            case "ERROR:IAE" -> "ERROR:IllegalArgumentException";
            default -> fields[4];
        };
        expect(expected, exercise(fields));
    }

    private static void interactive() {
        try (Scanner scanner = new Scanner(System.in)) {
LocalDate today = LocalDate.now();
BusinessTrip trip = new BusinessTrip("DEMO", today.minusDays(2), today);
System.out.println("Введите SUBMIT, APPROVE, REJECT:причина, CANCEL, EXTEND или COMPLETE.");
while (scanner.hasNextLine()) {
    String line = scanner.nextLine();
    if (line.isBlank() || line.equalsIgnoreCase("exit")) return;
    try {
        action(trip, line, LocalDate.now());
    } catch (IllegalArgumentException | IllegalStateException ex) {
        System.out.println("Ошибка: " + ex.getMessage());
    }
    System.out.println("Статус: " + trip.getStatus());
}
        }
    }

}
