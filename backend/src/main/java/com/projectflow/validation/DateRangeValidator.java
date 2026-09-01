package com.projectflow.validation;

import java.time.LocalDate;

/**
 * Small shared validation helper (kept as a plain utility rather than a bean-validation
 * annotation since the two callers — task creation and project creation — both need it
 * applied at the service layer, after the request DTO's own null checks pass).
 */
public final class DateRangeValidator {

    private DateRangeValidator() {}

    public static void requireEndNotBeforeStart(LocalDate start, LocalDate end, String fieldLabel) {
        if (start != null && end != null && end.isBefore(start)) {
            throw new IllegalArgumentException(fieldLabel + ": end date " + end + " is before start date " + start);
        }
    }
}
