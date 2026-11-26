package com.enterprise.insurance.util;

import java.util.Arrays;
import java.util.stream.Collectors;

/** Central PII masking. Use for every log statement and API response that touches PII. */
public final class PiiMaskingUtil {

    private static final String MASKED_SSN = "***-**-****";

    private PiiMaskingUtil() {
    }

    public static String maskSsn(String ssn) {
        if (ssn == null) {
            return MASKED_SSN;
        }
        String digits = ssn.replaceAll("\\D", "");
        if (digits.length() < 4) {
            return MASKED_SSN;
        }
        return "***-**-" + digits.substring(digits.length() - 4);
    }

    /** Masks all but the last 4 characters, e.g. POL-ABCD1234 -> ********1234. */
    public static String maskPolicyNumber(String policyNumber) {
        if (policyNumber == null || policyNumber.length() <= 4) {
            return "****";
        }
        return "*".repeat(policyNumber.length() - 4) + policyNumber.substring(policyNumber.length() - 4);
    }

    /** Jane Doe -> J*** D***. */
    public static String maskName(String name) {
        if (name == null || name.isBlank()) {
            return "***";
        }
        return Arrays.stream(name.trim().split("\\s+"))
                .map(token -> token.charAt(0) + "***")
                .collect(Collectors.joining(" "));
    }
}
