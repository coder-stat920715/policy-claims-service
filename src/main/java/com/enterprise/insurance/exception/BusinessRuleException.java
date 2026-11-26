package com.enterprise.insurance.exception;

/** Business rule violation. Messages must be static, PII-free strings. */
public class BusinessRuleException extends RuntimeException {
    public BusinessRuleException(String message) {
        super(message);
    }
}
