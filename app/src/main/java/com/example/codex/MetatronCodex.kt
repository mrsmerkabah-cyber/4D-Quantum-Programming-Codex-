package com.example.codex

import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

const val ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789"
const val SPATIAL_SIZE = 6
const val MAX_DEPTH = 5
const val PHASE_TOLERANCE = 1e-9
const val REFERENCE_PAYLOAD = "QUANTUM"

val MORSE: Map<Char, String> = mapOf(
    'A' to ".-", 'B' to "-...", 'C' to "-.-.", 'D' to "-..", 'E' to ".",
    'F' to "..-.", 'G' to "--.", 'H' to "....", 'I' to "..", 'J' to ".---",
    'K' to "-.-", 'L' to ".-..", 'M' to "--", 'N' to "-.", 'O' to "---",
    'P' to ".--.", 'Q' to "--.-", 'R' to ".-.", 'S' to "...", 'T' to "-",
    'U' to "..-", 'V' to "...-", 'W' to ".--", 'X' to "-..-", 'Y' to "-.--",
    'Z' to "--..",
    '0' to "-----", '1' to ".----", '2' to "..---", '3' to "...--", '4' to "....-",
    '5' to ".....", '6' to "-....", '7' to "--...", '8' to "---..", '9' to "----.",
)

val MORSE_TO_CHAR: Map<String, Char> = MORSE.entries.associate { (ch, morse) -> morse to ch }

val PRESET_PAYLOADS: List<String> = listOf(
    "QUANTUM", "METATRON", "HYPERCUBE", "TESSERACT", "EDEN", "PROTOCOL",
    "MEPHISTOPHELES", "SIXSIX", "36QUBIT", "LUCIFER",
)

data class ReferenceRowSpec(
    val char: Char,
    val x: Int,
    val y: Int,
    val z: Int,
    val phi: Double,
    val w: Double,
    val pulse: String,
    val address: String,
)

val REFERENCE_ROWS: List<ReferenceRowSpec> = listOf(
    ReferenceRowSpec('Q', 5, 3, 4, PI / 4.0, sqrt(0.5), "0010", "100010"),
    ReferenceRowSpec('U', 3, 4, 3, 2.0 * PI / 3.0, -0.5, "110", "010011"),
    ReferenceRowSpec('A', 1, 1, 2, PI / 2.0, 0.0, "10", "000000"),
    ReferenceRowSpec('N', 2, 3, 2, PI / 2.0, 0.0, "01", "001010"),
    ReferenceRowSpec('T', 2, 4, 1, 0.0, 1.0, "0", "001011"),
    ReferenceRowSpec('U', 3, 4, 3, 2.0 * PI / 3.0, -0.5, "110", "010011"),
    ReferenceRowSpec('M', 1, 3, 2, 0.0, 1.0, "00", "000010"),
)

data class QuantumState(
    val char: Char,
    val k: Int,
    val x: Int,
    val y: Int,
    val z: Int,
    val morse: String,
    val pulse: String,
    val qubits: Int,
    val dots: Int,
    val dashes: Int,
    val phi: Double,
    val w: Double,
    val address: String,
    val ket: String,
    val pure: Boolean,
    val order: Int = 0,
)

data class PayloadEntry(
    val index: Int,
    val state: QuantumState,
)

data class EncodedText(
    val source: String,
    val states: List<QuantumState>,
    val dropped: Int,
)

data class SuperpositionTerm(
    val state: QuantumState,
    val coefficient: Double,
    val re: Double,
    val im: Double,
)

data class SuperpositionVector(
    val count: Int,
    val norm: Double,
    val terms: List<SuperpositionTerm>,
    val normSquared: Double,
)

data class PayloadStats(
    val states: Int,
    val classicalBits: Int,
    val codexBits: Int,
    val densityGain: Double,
    val qubitBits: Int,
    val maxDepth: Int,
    val distinctPoints: Int,
    val distinctDepths: Int,
    val vertices: Int,
    val phaseSpan: Double,
    val pure: Int,
    val superposed: Int,
)

data class CodexVerificationRow(
    val k: Int,
    val char: Char,
    val state: QuantumState,
    val spatial: Boolean,
    val pulse: Boolean,
    val address: Boolean,
    val ok: Boolean,
)

data class CodexVerification(
    val total: Int,
    val passed: Int,
    val rows: List<CodexVerificationRow>,
    val ok: Boolean,
)

data class ReferenceVerificationRow(
    val index: Int,
    val expected: ReferenceRowSpec,
    val actual: QuantumState?,
    val matched: Boolean,
)

data class ReferenceVerification(
    val payload: String,
    val total: Int,
    val matched: Int,
    val rows: List<ReferenceVerificationRow>,
    val ok: Boolean,
)

data class PayloadAnalysis(
    val source: String,
    val payload: List<PayloadEntry>,
    val states: List<QuantumState>,
    val dropped: Int,
    val sup: SuperpositionVector,
    val stats: PayloadStats,
    val verify: CodexVerification,
    val spatialDecoded: String,
    val pulseDecoded: String,
    val spatialOk: Boolean,
    val pulseOk: Boolean,
)

data class Vec4(
    val x: Double,
    val y: Double,
    val z: Double,
    val w: Double,
)

data class CreditEntry(
    val role: String,
    val name: String,
)

object CodexMetadata {
    const val NAME = "Metatron Hypercube"
    const val DESCRIPTION =
        "The 36-qubit alphanumeric codex: characters as 6×6 spatial addresses, superposed with Morse pulse vectors, folded into a 4D computational tesseract."
    const val CREDIT_HEADLINE = "Lead Creative Designer · Lucifer B. Mephistopheles"
    const val LICENSE = "MIT"
    const val LICENSE_YEAR = 2026
    val CREDITS = listOf(
        CreditEntry("lead creative designer", "Lucifer B. Mephistopheles"),
        CreditEntry("initial codex compile", "Gemini"),
        CreditEntry("technical support", "Nicholas Irizarry"),
    )
}

object MetatronCodex {

    fun bin3(n: Int): String = n.coerceIn(0, 7).toString(2).padStart(3, '0')

    fun indexOfChar(char: Char): Int = ALPHABET.indexOf(char.uppercaseChar())

    fun charOfIndex(k: Int): Char? = if (k in ALPHABET.indices) ALPHABET[k] else null

    fun coordsOfIndex(k: Int): Pair<Int, Int> = ((k % SPATIAL_SIZE) + 1) to ((k / SPATIAL_SIZE) + 1)

    fun indexOfCoords(x: Int, y: Int): Int = (y - 1) * SPATIAL_SIZE + (x - 1)

    fun morseOfChar(char: Char): String? = MORSE[char.uppercaseChar()]

    fun charOfMorse(morse: String): Char? = MORSE_TO_CHAR[morse]

    fun pulseOfMorse(morse: String): String =
        buildString(morse.length) {
            for (symbol in morse) append(if (symbol == '.') '1' else '0')
        }

    fun morseOfPulse(pulse: String): String =
        buildString(pulse.length) {
            for (bit in pulse) append(if (bit == '1') '.' else '-')
        }

    fun addressBits(x: Int, y: Int): String = bin3(x - 1) + bin3(y - 1)

    fun indexOfAddress(address: String): Int {
        if (address.length != 6) return -1
        val x = address.substring(0, 3).toIntOrNull(2)?.plus(1) ?: return -1
        val y = address.substring(3, 6).toIntOrNull(2)?.plus(1) ?: return -1
        return indexOfCoords(x, y)
    }

    fun phaseOfPulse(pulse: String): Double {
        val qubits = pulse.length
        if (qubits == 0) return 0.0
        var ones = 0
        for (bit in pulse) if (bit == '1') ones++
        return (PI * ones) / qubits.toDouble()
    }

    fun amplitudeOfPhase(phi: Double): Double = cos(phi)

    fun encodeCharacter(char: Char): QuantumState? {
        val glyph = char.uppercaseChar()
        val k = indexOfChar(glyph)
        if (k < 0) return null

        val (x, y) = coordsOfIndex(k)
        val morse = MORSE.getValue(glyph)
        val pulse = pulseOfMorse(morse)
        val qubits = pulse.length
        var dots = 0
        for (bit in pulse) if (bit == '1') dots++
        val phi = phaseOfPulse(pulse)
        val w = amplitudeOfPhase(phi)

        return QuantumState(
            char = glyph,
            k = k,
            x = x,
            y = y,
            z = qubits,
            morse = morse,
            pulse = pulse,
            qubits = qubits,
            dots = dots,
            dashes = qubits - dots,
            phi = phi,
            w = w,
            address = addressBits(x, y),
            ket = "|$x,$y,$qubits⟩",
            pure = abs(abs(w) - 1.0) < PHASE_TOLERANCE,
        )
    }

    fun decodeSpatial(state: QuantumState): Char? = charOfIndex(indexOfCoords(state.x, state.y))

    fun decodePulse(state: QuantumState): Char? = charOfMorse(morseOfPulse(state.pulse))

    fun encodeText(text: String): EncodedText {
        val rawStates = mutableListOf<QuantumState>()
        var dropped = 0
        for (glyph in text) {
            if (glyph.isWhitespace()) continue
            val state = encodeCharacter(glyph)
            if (state != null) rawStates.add(state)
            else dropped++
        }
        val ordered = rawStates.mapIndexed { idx, state -> state.copy(order = idx + 1) }
        return EncodedText(source = text, states = ordered, dropped = dropped)
    }

    fun superposition(states: List<QuantumState>): SuperpositionVector {
        val count = states.size
        val norm = if (count > 0) 1.0 / sqrt(count.toDouble()) else 0.0
        val terms = states.map { state ->
            SuperpositionTerm(
                state = state,
                coefficient = norm,
                re = norm * cos(state.phi),
                im = norm * sin(state.phi),
            )
        }
        val squared = terms.sumOf { term -> term.re * term.re + term.im * term.im }
        return SuperpositionVector(count = count, norm = norm, terms = terms, normSquared = squared)
    }

    fun payloadStats(states: List<QuantumState>): PayloadStats {
        val count = states.size
        val classicalBits = count * 8
        val codexBits = count * 6
        val qubitBits = states.sumOf { it.z }
        val maxDepth = states.maxOfOrNull { it.z } ?: 0
        val distinctPoints = states.map { "${it.x},${it.y},${it.z}" }.toSet().size
        val distinctDepths = states.map { it.z }.toSet().size
        val vertices = if (maxDepth > 0) (1 shl maxDepth) else 0
        val phaseSpan = if (states.isNotEmpty()) {
            states.maxOf { it.phi } - states.minOf { it.phi }
        } else {
            0.0
        }
        val pure = states.count { it.pure }

        return PayloadStats(
            states = count,
            classicalBits = classicalBits,
            codexBits = codexBits,
            densityGain = if (classicalBits > 0) 1.0 - codexBits.toDouble() / classicalBits.toDouble() else 0.0,
            qubitBits = qubitBits,
            maxDepth = maxDepth,
            distinctPoints = distinctPoints,
            distinctDepths = distinctDepths,
            vertices = vertices,
            phaseSpan = phaseSpan,
            pure = pure,
            superposed = count - pure,
        )
    }

    fun verifyCodex(): CodexVerification {
        val rows = ALPHABET.mapIndexed { k, ch ->
            val state = encodeCharacter(ch)!!
            val spatial = decodeSpatial(state) == ch && indexOfCoords(state.x, state.y) == k
            val pulse = decodePulse(state) == ch
            val address = indexOfAddress(state.address) == k
            CodexVerificationRow(
                k = k,
                char = ch,
                state = state,
                spatial = spatial,
                pulse = pulse,
                address = address,
                ok = spatial && pulse && address,
            )
        }
        val passed = rows.count { it.ok }
        return CodexVerification(
            total = ALPHABET.length,
            passed = passed,
            rows = rows,
            ok = passed == ALPHABET.length,
        )
    }

    fun verifyReference(payload: String = REFERENCE_PAYLOAD): ReferenceVerification {
        val encoded = encodeText(payload).states
        val rows = REFERENCE_ROWS.mapIndexed { index, expected ->
            val actual = encoded.getOrNull(index)
            val matched = actual != null &&
                actual.char == expected.char &&
                actual.x == expected.x &&
                actual.y == expected.y &&
                actual.z == expected.z &&
                actual.pulse == expected.pulse &&
                actual.address == expected.address &&
                abs(actual.phi - expected.phi) < PHASE_TOLERANCE &&
                abs(actual.w - expected.w) < PHASE_TOLERANCE
            ReferenceVerificationRow(index + 1, expected, actual, matched)
        }
        val matched = rows.count { it.matched }
        return ReferenceVerification(
            payload = payload,
            total = rows.size,
            matched = matched,
            rows = rows,
            ok = matched == rows.size && encoded.size == rows.size,
        )
    }

    fun formatPhase(phi: Double): String {
        if (abs(phi) < PHASE_TOLERANCE) return "0"
        val ratio = phi / PI
        for (denominator in 1..12) {
            val numerator = (ratio * denominator).roundToInt()
            if (abs(ratio - numerator.toDouble() / denominator) < PHASE_TOLERANCE) {
                if (denominator == 1) return if (numerator == 1) "π" else "${numerator}π"
                val numStr = if (numerator == 1) "" else numerator.toString()
                return "${numStr}π/$denominator"
            }
        }
        return String.format(Locale.US, "%.4f rad", phi)
    }

    fun formatDegrees(phi: Double): String =
        String.format(Locale.US, "%.1f°", (phi * 180.0) / PI)

    fun formatFixed(value: Double, places: Int = 3): String {
        val raw = String.format(Locale.US, "%.${places}f", value)
        val normalized = if (raw.toDoubleOrNull() == 0.0) String.format(Locale.US, "%.${places}f", 0.0) else raw
        return normalized
    }

    fun formatTermCoefficient(phi: Double): String {
        if (abs(phi) < PHASE_TOLERANCE) return "1"
        if (abs(phi - PI) < PHASE_TOLERANCE) return "-1"
        if (abs(phi - PI / 2.0) < PHASE_TOLERANCE) return "i"
        if (abs(phi - 3.0 * PI / 2.0) < PHASE_TOLERANCE) return "-i"
        return "e^{i${formatPhase(phi)}}"
    }

    fun formatComplex(re: Double, im: Double, places: Int = 3): String =
        "(${formatFixed(re, places)}, ${formatFixed(im, places)}i)"

    fun stateToHypercube(state: QuantumState): Vec4 = Vec4(
        x = (state.x - 3.5) / 2.5,
        y = (state.y - 3.5) / 2.5,
        z = (state.z - 3.0) / 2.0,
        w = state.w,
    )

    fun analyze(source: String): PayloadAnalysis {
        val (src, states, dropped) = encodeText(source)
        val payload = states.mapIndexed { idx, state -> PayloadEntry(index = idx + 1, state = state) }
        val sup = superposition(states)
        val stats = payloadStats(states)
        val verify = verifyCodex()
        val spatialDecoded = payload.map { decodeSpatial(it.state) ?: '·' }.joinToString("")
        val pulseDecoded = payload.map { decodePulse(it.state) ?: '·' }.joinToString("")
        val expected = states.map { it.char }.joinToString("")
        return PayloadAnalysis(
            source = src,
            payload = payload,
            states = states,
            dropped = dropped,
            sup = sup,
            stats = stats,
            verify = verify,
            spatialDecoded = spatialDecoded,
            pulseDecoded = pulseDecoded,
            spatialOk = spatialDecoded == expected,
            pulseOk = pulseDecoded == expected,
        )
    }
}
