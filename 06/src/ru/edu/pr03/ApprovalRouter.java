package ru.edu.pr03;

public class ApprovalRouter {
    public static final long FINANCE_LIMIT = 500_000L;

    public ApprovalRoute route(long amount, boolean urgent, RiskLevel risk, boolean containsPersonalData) {
        return route(amount, urgent, risk, containsPersonalData, ContractType.STANDARD);
    }

    public ApprovalRoute route(long amount, boolean urgent, RiskLevel risk,
                               boolean containsPersonalData, ContractType type) {
        if (amount < 0) throw new IllegalArgumentException("amount must be >= 0, got " + amount);
        if (risk == null) throw new IllegalArgumentException("risk is null");
        ApprovalRoute priority = addContractTypePriority(type);
        if (priority != null) return priority;
        if (containsPersonalData) return ApprovalRoute.SECURITY_REVIEW;
        if (risk == RiskLevel.HIGH) return ApprovalRoute.DIRECTOR_REVIEW;
        if (amount >= FINANCE_LIMIT) return ApprovalRoute.FINANCE_REVIEW;
        if (urgent && amount < FINANCE_LIMIT) return ApprovalRoute.FAST_TRACK;
        return ApprovalRoute.STANDARD;
    }

    public ApprovalRoute addContractTypePriority(ContractType type) {
        if (type == null) throw new IllegalArgumentException("contract type is null");
        return switch (type) {
            case GOVERNMENT -> ApprovalRoute.SECURITY_REVIEW;
            case INTERNATIONAL -> ApprovalRoute.DIRECTOR_REVIEW;
            case STANDARD -> null;
        };
    }
}
