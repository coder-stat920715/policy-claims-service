package com.enterprise.insurance.util;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class PiiMaskingUtilTest {

    @Test
    void masksSsnKeepingLastFour() {
        assertThat(PiiMaskingUtil.maskSsn("123-45-6789")).isEqualTo("***-**-6789");
        assertThat(PiiMaskingUtil.maskSsn("6789")).isEqualTo("***-**-6789");
    }

    @Test
    void fullyMasksShortOrNullSsn() {
        assertThat(PiiMaskingUtil.maskSsn(null)).isEqualTo("***-**-****");
        assertThat(PiiMaskingUtil.maskSsn("12")).isEqualTo("***-**-****");
    }

    @Test
    void masksPolicyNumberKeepingLastFour() {
        assertThat(PiiMaskingUtil.maskPolicyNumber("POL-ABCD1234")).isEqualTo("********1234");
        assertThat(PiiMaskingUtil.maskPolicyNumber(null)).isEqualTo("****");
    }

    @Test
    void masksNamesToInitials() {
        assertThat(PiiMaskingUtil.maskName("Jane Doe")).isEqualTo("J*** D***");
        assertThat(PiiMaskingUtil.maskName(" ")).isEqualTo("***");
    }
}
