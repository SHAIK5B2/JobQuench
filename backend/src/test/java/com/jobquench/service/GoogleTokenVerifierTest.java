package com.jobquench.service;

import com.jobquench.exception.BadRequestException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GoogleTokenVerifierTest {
    @Test
    void disabledWithoutClientId() {
        GoogleTokenVerifier v = new GoogleTokenVerifier();
        assertFalse(v.isEnabled());
        assertThrows(BadRequestException.class, () -> v.verify("any-token"));
    }
}
