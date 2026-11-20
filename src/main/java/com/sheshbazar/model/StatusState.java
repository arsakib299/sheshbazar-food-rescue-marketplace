package com.sheshbazar.model;

import com.sheshbazar.exception.InvalidStateTransitionException;

import java.util.Set;

/**
 * State pattern: every status enum declares which next states are legal,
 * and transitions are enforced in one place.
 */
public interface StatusState<S extends Enum<S> & StatusState<S>> {

    Set<S> allowedNext();

    default boolean canTransitionTo(S next) {
        return allowedNext().contains(next);
    }

    default S transitionTo(S next) {
        if (!canTransitionTo(next)) {
            throw new InvalidStateTransitionException(((Enum<?>) this).name(), next.name());
        }
        return next;
    }
}
