package com.financemanager.exception;

/**
 * Exception thrown when attempting to register a user with an existing username or email.
 */
public class UserAlreadyExistsException extends RuntimeException {
    public UserAlreadyExistsException(String message) {
        super(message);
    }
}
