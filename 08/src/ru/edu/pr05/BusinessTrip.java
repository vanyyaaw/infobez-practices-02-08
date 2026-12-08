package ru.edu.pr05;

import java.time.LocalDate;
import java.util.Objects;

public class BusinessTrip {
    private final String id;
    private final LocalDate start;
    private final LocalDate end;
    private TripStatus status = TripStatus.DRAFT;
    private String rejectionReason;
    private boolean extended;

    public BusinessTrip(String id, LocalDate start, LocalDate end) {
        if (id == null || id.isBlank()) throw new IllegalArgumentException("id is null or blank");
        if (start == null || end == null || start.isAfter(end)) {
            throw new IllegalArgumentException("start must be <= end");
        }
        this.id = id;
        this.start = start;
        this.end = end;
    }

    private IllegalStateException transitionError(TripStatus target) {
        return new IllegalStateException("Ошибка перехода: " + status + " → " + target + " недопустим");
    }

    private void requireStatus(TripStatus from, TripStatus to) {
        if (status != from) throw transitionError(to);
    }

    public void submit() {
        requireStatus(TripStatus.DRAFT, TripStatus.SUBMITTED);
        status = TripStatus.SUBMITTED;
    }

    public void approve() {
        requireStatus(TripStatus.SUBMITTED, TripStatus.APPROVED);
        status = TripStatus.APPROVED;
    }

    public void reject(String reason) {
        requireStatus(TripStatus.SUBMITTED, TripStatus.REJECTED);
        int length = reason == null ? 0 : reason.length();
        if (length < 10 || reason.isBlank()) {
            throw new IllegalArgumentException("rejectionReason must be at least 10 characters, got " + length);
        }
        rejectionReason = reason;
        status = TripStatus.REJECTED;
    }

    public void cancel() {
        if (status == TripStatus.REJECTED || status == TripStatus.COMPLETED || status == TripStatus.CANCELLED) {
            throw transitionError(TripStatus.CANCELLED);
        }
        status = TripStatus.CANCELLED;
    }

    public void extend() {
        if (status != TripStatus.APPROVED || extended) {
            throw new IllegalStateException("Продление доступно один раз для APPROVED");
        }
        extended = true;
    }

    public void complete() {
        complete(LocalDate.now());
    }

    public void complete(LocalDate today) {
        requireStatus(TripStatus.APPROVED, TripStatus.COMPLETED);
        if (today.isBefore(end) || (extended && java.time.temporal.ChronoUnit.DAYS.between(end, today) < 7)) {
            throw new IllegalStateException("complete возможен только после " + end + (extended ? " + 7 дней" : " (включительно)"));
        }
        status = TripStatus.COMPLETED;
    }

    public static boolean addExtendedStatus(BusinessTrip trip) {
        return Objects.requireNonNull(trip, "trip is null").extended;
    }

    public String getId() { return id; }
    public LocalDate getStart() { return start; }
    public LocalDate getEnd() { return end; }
    public TripStatus getStatus() { return status; }
    public String getRejectionReason() { return rejectionReason; }
}
