package com.financemanager.exception;

/**
 * Exception thrown when an unauthorized action is attempted.
 */
public class UnauthorizedActionException extends RuntimeException {
    public UnauthorizedActionException(String message) {
        super(message);
    }
}
