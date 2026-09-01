package com.projectflow.exception;

/**
 * Thrown when logging a timesheet line would push a user's total hours for that day
 * past the configured daily cap (projectflow.timesheet.daily-hour-cap).
 */
public class DailyHourCapExceededException extends RuntimeException {
    public DailyHourCapExceededException(String message) {
        super(message);
    }
}
