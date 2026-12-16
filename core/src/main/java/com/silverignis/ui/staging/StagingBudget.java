package com.silverignis.ui.staging;

import com.silverignis.systems.staging.StagingRules.Preview;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Display-only projection. The session owns both pricing and eligibility. */
public record StagingBudget(float available, float debt, float after, String hint) {
    public static StagingBudget project(float available, float debt, Preview price) {
        if (price == null) return new StagingBudget(available, debt, available, "");
        if (!price.allowed()) {
            String hint = switch (price.failure()) {
                case CAPACITY_REACHED -> "SLOTS FULL";
                case DEBT_LIMIT_EXCEEDED -> "DEBT LIMIT EXCEEDED";
                case INSUFFICIENT_MANA -> "INSUFFICIENT MANA";
                default -> "";
            };
            return new StagingBudget(available, debt, available, hint);
        }
        float after = Math.max(0f, available - price.cost());
        String hint = price.cost() == 0 ? "NO MANA COST"
            : price.projectedDebt() > 0 ? "AFTER PICK   DEBT " + debtText(price.projectedDebt())
            : "AFTER PICK   " + manaText(after) + " MP";
        return new StagingBudget(available, debt, after, hint);
    }

    public static String debtText(float value) { return format(value, RoundingMode.CEILING); }
    public static String manaText(float value) { return format(value, RoundingMode.FLOOR); }

    private static String format(float value, RoundingMode rounding) {
        return new BigDecimal(Float.toString(value)).setScale(2, rounding).stripTrailingZeros().toPlainString();
    }
}
