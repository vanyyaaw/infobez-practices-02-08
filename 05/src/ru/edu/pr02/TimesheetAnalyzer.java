package ru.edu.pr02;

public class TimesheetAnalyzer {
    private static final int DAYS = 5;

    public static String addCommentlessLine(String line) {
        if (line == null) throw new IllegalArgumentException("Ошибка: структура -- строка отсутствует");
        int comment = line.indexOf('#');
        return comment < 0 ? line : line.substring(0, comment);
    }

    public static int[] parseHours(String line) {
        String[] parts = addCommentlessLine(line).split(";", -1);
        if (parts.length != DAYS) throw new IllegalArgumentException("Ошибка: структура -- нужно ровно 5 значений");
        int[] hours = new int[DAYS];
        for (int i = 0; i < DAYS; i++) {
            String prefix = "Ошибка: позиция " + (i + 1) + " -- ";
            String part = parts[i];
            if (!part.matches("0|[1-9][0-9]*")) {
                throw new IllegalArgumentException(prefix + "неверный формат");
            }
            if (part.length() > 2 || Integer.parseInt(part) > 16) {
                throw new IllegalArgumentException(prefix + "вне диапазона [0, 16]");
            }
            hours[i] = Integer.parseInt(part);
        }
        return hours;
    }

    private static void requireWeek(int[] hours) {
        if (hours == null || hours.length != DAYS) throw new IllegalArgumentException("Нужно ровно 5 дней");
    }

    public static int total(int[] hours) {
        requireWeek(hours);
        int sum = 0;
        for (int value : hours) sum += value;
        return sum;
    }

    public static double average(int[] hours) {
        int sum = total(hours);
        for (int value : hours) if (value == 0) return 0.0;
        return Math.round(sum * 100.0 / DAYS) / 100.0;
    }

    public static int overtimeDays(int[] hours) {
        requireWeek(hours);
        int days = 0;
        for (int value : hours) if (value > 8) days++;
        return days;
    }

    public static int weeklyOvertime(int[] hours) {
        return Math.max(0, total(hours) - 40);
    }
}
