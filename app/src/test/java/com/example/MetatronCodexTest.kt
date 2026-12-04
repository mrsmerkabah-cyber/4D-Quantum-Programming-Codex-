package com.example

import com.example.codex.ALPHABET
import com.example.codex.MetatronCodex
import com.example.codex.MetatronTranslate
import com.example.codex.REFERENCE_PAYLOAD
import com.example.codex.WireFormat
import com.example.network.CodexWatchRepository
import com.example.network.HitTier
import com.example.network.WatchHit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs

class MetatronCodexTest {

    @Test
    fun `codex verifies all 36 states across spatial pulse and address layers`() {
        val verification = MetatronCodex.verifyCodex()
        assertEquals(36, verification.total)
        assertEquals(36, verification.passed)
        assertTrue(verification.ok)
    }

    @Test
    fun `reference payload QUANTUM reproduces all 7 rows exactly`() {
        val ref = MetatronCodex.verifyReference(REFERENCE_PAYLOAD)
        assertEquals(7, ref.total)
        assertEquals(7, ref.matched)
        assertTrue(ref.ok)
    }

    @Test
    fun `superposition state vector preserves unit norm`() {
        val analysis = MetatronCodex.analyze(ALPHABET)
        assertEquals(36, analysis.sup.count)
        assertTrue(abs(analysis.sup.normSquared - 1.0) < 1e-9)
        assertTrue(analysis.spatialOk)
        assertTrue(analysis.pulseOk)
    }

    @Test
    fun `wire formats verify round trip for all 9 carriers`() {
        val verification = MetatronTranslate.verifyWireFormats()
        assertEquals(18, verification.total)
        assertEquals(18, verification.passed)
        assertTrue(verification.referenceParseCount > 1L)
    }

    @Test
    fun `autoDetect recognizes morse, json, address-stream, and numeric alternatives`() {
        val morseGuesses = MetatronTranslate.autoDetect("--.- ..- .- -. - ..- --")
        assertEquals(WireFormat.MORSE, morseGuesses.first().format)

        val jsonWire = MetatronTranslate.encodePayload("QUANTUM", WireFormat.JSON)
        val jsonResult = MetatronTranslate.decodePayload(jsonWire)
        assertTrue(jsonResult.ok)
        assertEquals("QUANTUM", jsonResult.text)
        assertEquals(7, jsonResult.layerChecks)
        assertEquals(0, jsonResult.layerDisagreements)

        val addrStream = MetatronTranslate.encodePayload("EDEN", WireFormat.ADDRESS_STREAM)
        val addrResult = MetatronTranslate.decodePayload(addrStream)
        assertTrue(addrResult.ok)
        assertEquals("EDEN", addrResult.text)
    }

    @Test
    fun `vector4d detects cross-layer disagreement on tampered w`() {
        // Q is (5,3,4), w=0.7071 (1 dot). Replace w=-1.0 (4 dots -> corrupt for Q)
        val bad = MetatronTranslate.decodePayload("5,3,4,-1.0", WireFormat.VECTOR_4D)
        assertEquals("Q", bad.text)
        assertEquals(1, bad.layerChecks)
        assertEquals(1, bad.layerDisagreements)
    }

    @Test
    fun `phase formatting matches spec exact fractions`() {
        assertEquals("0", MetatronCodex.formatPhase(0.0))
        assertEquals("π/4", MetatronCodex.formatPhase(PI / 4.0))
        assertEquals("π/2", MetatronCodex.formatPhase(PI / 2.0))
        assertEquals("2π/3", MetatronCodex.formatPhase(2.0 * PI / 3.0))
        assertEquals("π", MetatronCodex.formatPhase(PI))
    }

    @Test
    fun `watch classifier distinguishes on-topic from loose hits`() {
        val onTopic = WatchHit("Metatron Hypercube Codex", "https://example.com", "36-qubit", HitTier.LOOSE)
        val loose = WatchHit("Tesseract OCR Engine", "https://example.com", "text recognition", HitTier.LOOSE)
        assertEquals(HitTier.ON_TOPIC, CodexWatchRepository.classify(onTopic))
        assertEquals(HitTier.LOOSE, CodexWatchRepository.classify(loose))
        assertFalse(CodexWatchRepository.classify(loose) == HitTier.ON_TOPIC)
    }
}
