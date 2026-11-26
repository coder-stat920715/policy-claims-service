package com.enterprise.insurance.exception;

/** Message is intentionally generic - never embed identifiers or PII. */
public class PolicyNotFoundException extends RuntimeException {
    public PolicyNotFoundException() {
        super("Policy not found");
    }
}
