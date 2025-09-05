package com.ims.util;

/**
 * Runtime exception when stock insufficient.
 */
public class InsufficientStockException extends RuntimeException {
    public InsufficientStockException(String message) { super(message); }
}
