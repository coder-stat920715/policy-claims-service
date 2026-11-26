package com.enterprise.insurance.exception;

/** Message is intentionally generic - never embed identifiers or PII. */
public class ClaimNotFoundException extends RuntimeException {
    public ClaimNotFoundException() {
        super("Claim not found");
    }
}
