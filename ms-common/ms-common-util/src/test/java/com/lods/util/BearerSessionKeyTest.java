package com.lods.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class BearerSessionKeyTest {

    @Test
    void usesTokenDigestInsteadOfRawBearerValue() {
        String token = "opaque-bearer-token";
        String key = BearerSessionKey.fromToken(token);

        assertEquals("ms:auth:bearer:" + DigestUtil.sha256Hex(token), key);
        assertNotEquals("ms:auth:bearer:" + token, key);
        assertEquals(key, BearerSessionKey.fromTokenHash(DigestUtil.sha256Hex(token)));
    }
}
