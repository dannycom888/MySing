package com.dannycom888.shieldkaraoke.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Source-error classification (v1.1.16): Media3's
 * `ERROR_CODE_IO_*` family is SOURCE — the drive/SAF/file
 * failures the fallback ladder cannot heal and must not
 * burn its rungs on. Everything else, including an empty
 * or unknown name, is OTHER and stays the ladder's
 * business.
 */
class SourceErrorPolicyTest {

    @Test
    fun ioErrorCodesClassifyAsSource() {
        assertEquals(
            SourceErrorPolicy.Kind.SOURCE,
            SourceErrorPolicy.classify("ERROR_CODE_IO_UNSPECIFIED"),
        )
        assertEquals(
            SourceErrorPolicy.Kind.SOURCE,
            SourceErrorPolicy.classify("ERROR_CODE_IO_FILE_NOT_FOUND"),
        )
        assertEquals(
            SourceErrorPolicy.Kind.SOURCE,
            SourceErrorPolicy.classify("ERROR_CODE_IO_NETWORK_CONNECTION_FAILED"),
        )
        assertTrue(SourceErrorPolicy.isSourceError("ERROR_CODE_IO_UNSPECIFIED"))
        assertTrue(SourceErrorPolicy.isSourceError("ERROR_CODE_IO_FILE_NOT_FOUND"))
    }

    @Test
    fun nonIoErrorCodesClassifyAsOther() {
        assertEquals(
            SourceErrorPolicy.Kind.OTHER,
            SourceErrorPolicy.classify("ERROR_CODE_FAILED_RUNTIME_CHECK"),
        )
        assertEquals(
            SourceErrorPolicy.Kind.OTHER,
            SourceErrorPolicy.classify("ERROR_CODE_DECODER_INIT_FAILED"),
        )
        assertFalse(SourceErrorPolicy.isSourceError("ERROR_CODE_FAILED_RUNTIME_CHECK"))
        assertFalse(SourceErrorPolicy.isSourceError("ERROR_CODE_DECODER_INIT_FAILED"))
    }

    @Test
    fun emptyNameClassifiesAsOther() {
        // No evidence of an IO fault: let the ladder try.
        assertEquals(SourceErrorPolicy.Kind.OTHER, SourceErrorPolicy.classify(""))
        assertFalse(SourceErrorPolicy.isSourceError(""))
    }

    @Test
    fun ioPrefixMustLeadTheName() {
        // The family is a prefix, not a substring: a name
        // that merely contains the IO marker is not an IO
        // error.
        assertEquals(
            SourceErrorPolicy.Kind.OTHER,
            SourceErrorPolicy.classify("ERROR_CODE_DECODER_ERROR_CODE_IO_X"),
        )
        assertEquals(
            SourceErrorPolicy.Kind.OTHER,
            SourceErrorPolicy.classify("ERROR_CODE_IO"),
        )
    }
}
