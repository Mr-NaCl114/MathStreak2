package com.lods.authentication.infrastructure.security;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class OpaqueTokenProviderTest {

    private final OpaqueTokenProvider provider = new OpaqueTokenProvider();

    @Test
    void issuesIndependentThirtyTwoByteUrlSafeTokens() {
        String first = provider.issue();
        String second = provider.issue();

        assertThat(first).hasSize(43).matches("^[A-Za-z0-9_-]+$");
        assertThat(second).hasSize(43).matches("^[A-Za-z0-9_-]+$");
        assertThat(first).isNotEqualTo(second);
    }

    @Test
    void hashesTokensWithSha256ForStorageLookup() {
        String token = provider.issue();

        assertThat(provider.hash(token)).hasSize(64).matches("^[0-9a-f]{64}$");
        assertThat(provider.hash(token)).isEqualTo(provider.hash(token));
        assertThat(provider.hash(token)).isNotEqualTo(token);
    }
}
