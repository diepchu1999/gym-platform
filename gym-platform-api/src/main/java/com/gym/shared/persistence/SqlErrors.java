package com.gym.shared.persistence;

import java.sql.SQLException;
import java.util.Locale;
import java.util.Optional;

public final class SqlErrors {
    private static final String UNIQUE_VIOLATION = "23505";

    private SqlErrors() {
    }

    public static boolean isUniqueViolation(Throwable exception) {
        for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
            if (cause instanceof SQLException sqlException
                    && UNIQUE_VIOLATION.equals(sqlException.getSQLState())) {
                return true;
            }
        }
        return false;
    }

    public static boolean mentionsConstraint(Throwable exception, String constraintName) {
        return mentionsText(exception, constraintName);
    }

    public static boolean mentionsText(Throwable exception, String text) {
        String normalizedText = text.toLowerCase(Locale.ROOT);
        for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
            if (cause instanceof SQLException sqlException
                    && sqlException.getMessage() != null
                    && sqlException.getMessage().toLowerCase(Locale.ROOT).contains(normalizedText)) {
                return true;
            }
        }
        return false;
    }

    public static Optional<String> findSqlMessageContaining(Throwable exception, String text) {
        String normalizedText = text.toLowerCase(Locale.ROOT);
        for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
            if (cause instanceof SQLException sqlException
                    && sqlException.getMessage() != null
                    && sqlException.getMessage().toLowerCase(Locale.ROOT).contains(normalizedText)) {
                return Optional.of(sqlException.getMessage());
            }
        }
        return Optional.empty();
    }
}
