package com.example.IMP.exception;

/**
 * Thrown when login fails (unknown email, wrong password, or deactivated
 * account). Mapped to {@code 401 Unauthorized}. The message is deliberately
 * generic to avoid leaking which accounts exist.
 */
public class InvalidCredentialsException extends RuntimeException {

    public InvalidCredentialsException(String message) {
        super(message);
    }
}
