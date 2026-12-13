package com.usta.inventory_b.exceptions;

/**
 * A business rule was broken (for example, not enough stock). The message is written for the
 * end user, so controllers can show it directly in the form.
 */
public class BusinessException extends RuntimeException {
    public BusinessException(String message) {
        super(message);
    }
}
