package tz.co.vodacom.mpesa.b2c.lib.idmask.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import tz.co.vodacom.mpesa.b2c.lib.idmask.exception.IdMaskException;
import tz.co.vodacom.mpesa.b2c.lib.idmask.exception.InvalidMaskedIdException;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;

class HashidsIdMaskerTests {

    private final IdMasker masker = new HashidsIdMasker("test-salt-for-interop", 32, null);

    /** Values produced by the hashids npm package (2.3.0), as used by nestjs-id-masking. */
    @ParameterizedTest
    @CsvSource({
            "0, aJO843Lvz06Er7xqgNB2ngKyYPVweQmk",
            "1, R721AB9VOPqMELW1QW3Km0n4Xw5QYJep",
            "42, MA1OJXj2mw05ZzD6aNVeg6qYPpyKda48",
            "123456789, 21AB9VOPqMELW1aqO27W3Km0n4Xw5QYJ",
            "9007199254740991, Jw24Xz6gQeDYXZBBrBL06BNbqOaodZPL"
    })
    void matchesNestjsIdMasking(long id, String expected) {
        assertThat(masker.mask(id)).isEqualTo(expected);
        assertThat(masker.unmask(expected)).isEqualTo(id);
    }

    @Test
    void honoursMinLength() {
        assertThat(new HashidsIdMasker("test-salt-for-interop", 0, "").mask(42)).isEqualTo("6a");
        assertThat(masker.mask(7)).hasSize(32);
    }

    @Test
    void roundTripsNullables() {
        assertThat(masker.maskNullable(null)).isNull();
        assertThat(masker.unmaskNullable(null)).isNull();
        assertThat(masker.unmaskNullable(masker.maskNullable(99L))).isEqualTo(99L);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "not-a-masked-id", "!!!!", "MA1OJXj2mw05ZzD6aNVeg6qYPpyKda4", "MA1OJXj2mw05ZzD6aNVeg6qYPpyKda49"})
    void rejectsInvalidValuesWithTheGivenMessage(String value) {
        assertThatThrownBy(() -> masker.unmask(value, "Invalid user id"))
                .isInstanceOf(InvalidMaskedIdException.class)
                .hasMessage("Invalid user id");
    }

    @Test
    void usesDefaultMessage() {
        assertThatThrownBy(() -> masker.unmask("nope"))
                .isInstanceOf(InvalidMaskedIdException.class)
                .hasMessage("Invalid ID provided");
    }

    @Test
    void rejectsIdsMaskedWithAnotherSalt() {
        String other = new HashidsIdMasker("another-salt", 32, null).mask(42);
        assertThatThrownBy(() -> masker.unmask(other)).isInstanceOf(InvalidMaskedIdException.class);
    }

    @Test
    void rejectsSeveralNumbersInOneValue() {
        String two = new org.hashids.Hashids("test-salt-for-interop", 32).encode(1, 2);
        assertThatThrownBy(() -> masker.unmask(two)).isInstanceOf(InvalidMaskedIdException.class);
    }

    @ParameterizedTest
    @ValueSource(longs = {-1, IdMasker.MAX_ID + 1, Long.MAX_VALUE})
    void rejectsIdsOutOfRange(long id) {
        assertThatThrownBy(() -> masker.mask(id)).isInstanceOf(IdMaskException.class);
    }

    @Test
    void requiresSalt() {
        assertThatThrownBy(() -> new HashidsIdMasker(" ", 32, null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new HashidsIdMasker("salt", -1, null)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void supportsCustomAlphabet() {
        IdMasker custom = new HashidsIdMasker("salt", 10, "abcdefghijklmnopqrstuvwxyz");
        String masked = custom.mask(12345);
        assertThat(masked).matches("[a-z]{10,}");
        assertThat(custom.unmask(masked)).isEqualTo(12345);
    }
}
