package com.gym.shared.error;

import java.util.Optional;

/** Resolves module-specific database invariants into safe, actionable API messages. */
public interface DataIntegrityViolationMessageResolver {
    Optional<String> resolve(Throwable exception);
}
