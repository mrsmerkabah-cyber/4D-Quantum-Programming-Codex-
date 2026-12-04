package com.example.codex

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.roundToInt

enum class WireFormat(
    val id: String,
    val label: String,
    val blurb: String,
    val example: String,
) {
    MORSE(
        id = "morse",
        label = "morse",
        blurb = "dot/dash tokens — the pulse layer, human-readable",
        example = "--.- ..- .- -. - ..- --",
    ),
    PULSE(
        id = "pulse",
        label = "pulse",
        blurb = "one binary token per character (dot = 1, dash = 0)",
        example = "0010 110 10 01 0 110 00",
    ),
    ADDRESS(
        id = "address",
        label = "address",
        blurb = "6-bit spatial address per character: 3 bits x−1, 3 bits y−1",
        example = "100010 010011 000000 001010 001011 010011 000010",
    ),
    K_INDEX(
        id = "k",
        label = "index",
        blurb = "decimal codex index k ∈ 0…35",
        example = "16 20 0 13 19 20 12",
    ),
    SPATIAL(
        id = "spatial",
        label = "spatial",
        blurb = "x,y matrix coordinates",
        example = "5,3 3,4 1,1 2,3 2,4 3,4 1,3",
    ),
    VECTOR_4D(
        id = "vector4d",
        label = "4d",
        blurb = "x,y,z,w — w = cos φ, so the pulse layer is carried too",
        example = "5,3,4,0.7071 3,4,3,-0.5 1,1,2,0 2,3,2,0 2,4,1,1 3,4,3,-0.5 1,3,2,1",
    ),
    JSON(
        id = "json",
        label = "json",
        blurb = "full state objects — the richest carrier, layers cross-check",
        example = """[{"char":"Q","x":5,"y":3,"z":4,"w":0.7071}]""",
    ),
    ADDRESS_STREAM(
        id = "address-stream",
        label = "address stream",
        blurb = "one continuous bitstream, split every 6 bits — unambiguous",
        example = "100010010011000000001010001011010011000010",
    ),
    PULSE_STREAM(
        id = "pulse-stream",
        label = "pulse stream",
        blurb = "one continuous pulse run — ambiguous by construction, reports every reading",
        example = "00101101001011011000",
    );

    companion object {
        fun fromId(id: String?): WireFormat? = entries.firstOrNull { it.id == id }
    }
}

data class ParsedCell(
    val token: String,
    val char: Char? = null,
    val k: Int = -1,
    val state: QuantumState? = null,
    val note: String = "",
    val error: String? = null,
    val layerAgreement: Boolean? = null,
    val phi: Double? = null,
    val dots: Int? = null,
    val z: Int? = null,
)

data class FormatGuess(
    val format: WireFormat,
    val reason: String,
)

data class DecodeResult(
    val ok: Boolean,
    val format: WireFormat? = null,
    val formatLabel: String = "?",
    val reason: String = "",
    val alternatives: List<FormatGuess> = emptyList(),
    val text: String = "",
    val cells: List<ParsedCell> = emptyList(),
    val errors: List<String> = emptyList(),
    val warnings: List<String> = emptyList(),
    val layerChecks: Int = 0,
    val layerDisagreements: Int = 0,
    val ambiguity: Long? = null,
    val partial: Boolean = false,
    val error: String? = null,
)

data class WireFormatVerificationRow(
    val format: WireFormat,
    val caseName: String,
    val wirePreview: String,
    val decodedPreview: String,
    val passed: Boolean,
)

data class WireFormatVerification(
    val total: Int,
    val passed: Int,
    val rows: List<WireFormatVerificationRow>,
    val referenceParseCount: Long,
)

object MetatronTranslate {
    const val PARSE_LIMIT = 24
    const val PARSE_COUNT_CAP = 10_000_000L

    private val BINARY_REGEX = Regex("^[01]+$")
    private val SIX_BIT_REGEX = Regex("^[01]{6}$")
    private val MORSE_REGEX = Regex("^[.\\-\\u2212\\u00b7]+$")
    private val NUMERIC_REGEX = Regex("^[+-]?\\d+(\\.\\d+)?$")
    private val BRACKETS_REGEX = Regex("[()\\[\\]{}<>]")
    private val DELIM_REGEX = Regex("[,;|\\t\\r\\n]+")
    private val WHITESPACE_REGEX = Regex("\\s+")

    // (qubits, dots) -> list of characters sharing that signature
    private val SIGNATURES: Map<String, List<Char>> = buildMap<String, MutableList<Char>> {
        for (ch in ALPHABET) {
            val state = MetatronCodex.encodeCharacter(ch)!!
            val key = "${state.qubits}|${state.dots}"
            getOrPut(key) { mutableListOf() }.add(ch)
        }
    }

    fun flatTokens(input: String): List<String> =
        input
            .replace(BRACKETS_REGEX, " ")
            .replace(DELIM_REGEX, " ")
            .split(WHITESPACE_REGEX)
            .filter { it.isNotEmpty() }

    private fun isBinaryToken(token: String): Boolean = BINARY_REGEX.matches(token)
    private fun isMorseToken(token: String): Boolean = MORSE_REGEX.matches(token)
    private fun normaliseMorse(token: String): String =
        token.replace('\u00b7', '.').replace('\u2212', '-')

    private fun isNumericToken(token: String): Boolean = NUMERIC_REGEX.matches(token)

    fun encodePayload(source: String, format: WireFormat): String =
        encodePayload(MetatronCodex.encodeText(source).states, format)

    fun encodePayload(states: List<QuantumState>, format: WireFormat): String =
        when (format) {
            WireFormat.MORSE -> states.joinToString(" ") { it.morse }
            WireFormat.PULSE -> states.joinToString(" ") { it.pulse }
            WireFormat.ADDRESS -> states.joinToString(" ") { it.address }
            WireFormat.K_INDEX -> states.joinToString(" ") { it.k.toString() }
            WireFormat.SPATIAL -> states.joinToString(" ") { "${it.x},${it.y}" }
            WireFormat.VECTOR_4D -> states.joinToString(" ") {
                "${it.x},${it.y},${it.z},${MetatronCodex.formatFixed(it.w, 4)}"
            }
            WireFormat.JSON -> {
                val objects = states.map { s ->
                    linkedMapOf<String, Any?>(
                        "char" to s.char.toString(),
                        "k" to s.k,
                        "x" to s.x,
                        "y" to s.y,
                        "z" to s.z,
                        "w" to MetatronCodex.formatFixed(s.w, 6).toDouble(),
                        "phi" to MetatronCodex.formatFixed(s.phi, 6).toDouble(),
                        "pulse" to s.pulse,
                        "morse" to s.morse,
                        "address" to s.address,
                    )
                }
                SimpleJson.stringifyArrayOfObjects(objects)
            }
            WireFormat.ADDRESS_STREAM -> states.joinToString("") { it.address }
            WireFormat.PULSE_STREAM -> states.joinToString("") { it.pulse }
        }

    private fun cellFromChar(char: Char, token: String, note: String = "", layerAgreement: Boolean? = null): ParsedCell {
        val state = MetatronCodex.encodeCharacter(char)
            ?: return ParsedCell(token = token, error = "'$char' is not in codex alphabet")
        return ParsedCell(
            token = token,
            char = char,
            k = state.k,
            state = state,
            note = note,
            layerAgreement = layerAgreement,
        )
    }

    private fun cellFromSpatial(x: Int, y: Int, token: String): ParsedCell {
        if (x !in 1..6 || y !in 1..6) {
            return ParsedCell(token = token, error = "($x, $y) outside the 6×6 matrix")
        }
        val ch = MetatronCodex.charOfIndex(MetatronCodex.indexOfCoords(x, y))
            ?: return ParsedCell(token = token, error = "($x, $y) outside the 6×6 matrix")
        return cellFromChar(ch, token)
    }

    private fun decodeMorseOrPulse(tokens: List<String>, isMorse: Boolean): List<ParsedCell> =
        tokens.map { token ->
            val morse = if (isMorse) normaliseMorse(token) else MetatronCodex.morseOfPulse(token)
            val ch = MetatronCodex.charOfMorse(morse)
            if (ch == null) {
                ParsedCell(token = token, error = "'$token' is not a codex pulse token")
            } else {
                val note = if (isMorse) "" else "morse $morse"
                cellFromChar(ch, token, note)
            }
        }

    private fun decodeAddress(tokens: List<String>): List<ParsedCell> =
        tokens.map { token ->
            if (!SIX_BIT_REGEX.matches(token)) {
                ParsedCell(token = token, error = "'$token' is not a 6-bit address")
            } else {
                val k = MetatronCodex.indexOfAddress(token)
                val (x, y) = MetatronCodex.coordsOfIndex(k)
                val ch = MetatronCodex.charOfIndex(k)
                if (ch == null) ParsedCell(token = token, error = "'$token' outside codex")
                else cellFromChar(ch, token, "($x, $y)")
            }
        }

    private fun decodeK(tokens: List<String>): List<ParsedCell> =
        tokens.map { token ->
            val k = token.toIntOrNull()
            if (k == null || k !in ALPHABET.indices) {
                ParsedCell(token = token, error = "k=$token is outside 0…${ALPHABET.length - 1}")
            } else {
                val (x, y) = MetatronCodex.coordsOfIndex(k)
                cellFromChar(MetatronCodex.charOfIndex(k)!!, token, "($x, $y)")
            }
        }

    private fun decodeSpatialTokens(tokens: List<String>): List<ParsedCell> {
        if (tokens.size % 2 != 0) {
            return listOf(
                ParsedCell(
                    token = tokens.joinToString(" "),
                    error = "spatial input needs an even number of numbers (x y pairs)",
                )
            )
        }
        return (0 until tokens.size step 2).map { i ->
            val x = tokens[i].toIntOrNull()
            val y = tokens[i + 1].toIntOrNull()
            val pairToken = "${tokens[i]},${tokens[i + 1]}"
            if (x == null || y == null) {
                ParsedCell(token = pairToken, error = "expected integer x, y coordinates")
            } else {
                cellFromSpatial(x, y, pairToken)
            }
        }
    }

    private fun decodeVector4d(tokens: List<String>): List<ParsedCell> {
        if (tokens.size % 4 != 0) {
            return listOf(
                ParsedCell(
                    token = tokens.joinToString(" "),
                    error = "4D input needs groups of four numbers (x, y, z, w)",
                )
            )
        }
        val cells = mutableListOf<ParsedCell>()
        for (i in 0 until tokens.size step 4) {
            val x = tokens[i].toDoubleOrNull()
            val y = tokens[i + 1].toDoubleOrNull()
            val z = tokens[i + 2].toIntOrNull()
            val raw = tokens[i + 3].toDoubleOrNull()
            val token = "${tokens[i]},${tokens[i + 1]},${tokens[i + 2]},${tokens[i + 3]}"
            if (x == null || y == null || z == null || raw == null ||
                x % 1.0 != 0.0 || y % 1.0 != 0.0 || !x.isFinite() || !y.isFinite() || !raw.isFinite()
            ) {
                cells.add(ParsedCell(token = token, error = "malformed 4D vector"))
                continue
            }
            val xi = x.toInt()
            val yi = y.toInt()
            if (xi !in 1..6 || yi !in 1..6) {
                cells.add(ParsedCell(token = token, error = "($xi, $yi) outside the 6×6 matrix"))
                continue
            }
            if (z !in 1..MAX_DEPTH) {
                cells.add(ParsedCell(token = token, error = "z=$z is not a valid pulse length (1…$MAX_DEPTH)"))
                continue
            }
            val asRadians = abs(raw) > 1.0 + 1e-9
            val phi = if (asRadians) raw.coerceIn(0.0, PI) else acos(raw.coerceIn(-1.0, 1.0))
            val dots = ((phi / PI) * z).roundToInt()
            val charSpatial = MetatronCodex.charOfIndex(MetatronCodex.indexOfCoords(xi, yi))!!
            val candidates = SIGNATURES["$z|$dots"].orEmpty()
            val agrees = charSpatial in candidates
            val notes = mutableListOf(
                "spatial → $charSpatial",
                "w → φ≈${MetatronCodex.formatPhase(phi)} ($dots dot${if (dots == 1) "" else "s"} of $z)",
                if (agrees) {
                    "pulse layer agrees (${candidates.joinToString("/")})"
                } else {
                    "pulse layer says ${candidates.joinToString("/").ifEmpty { "nothing" }} — payload may be corrupt"
                },
            )
            if (asRadians) notes.add("w=$raw read as radians")
            val base = cellFromChar(charSpatial, token, notes.joinToString(" · "), layerAgreement = agrees)
            cells.add(base.copy(phi = phi, dots = dots, z = z))
        }
        return cells
    }

    private fun decodeJson(input: String): List<ParsedCell> {
        val parsed = try {
            SimpleJson.parse(input.trim())
        } catch (e: Exception) {
            return listOf(ParsedCell(token = "(json)", error = "invalid JSON — ${e.message ?: "parse error"}"))
        }

        val items: List<Any?> = when (parsed) {
            is List<*> -> parsed
            is Map<*, *> -> listOf(parsed)
            else -> return listOf(ParsedCell(token = "(json)", error = "expected JSON object or array of state objects"))
        }

        val cells = mutableListOf<ParsedCell>()
        for (rawItem in items) {
            if (rawItem !is Map<*, *>) {
                cells.add(ParsedCell(token = rawItem.toString(), error = "expected state objects"))
                continue
            }
            @Suppress("UNCHECKED_CAST")
            val item = rawItem as Map<String, Any?>
            val readings = linkedMapOf<Char, MutableList<String>>()
            fun add(ch: Char?, layer: String) {
                if (ch == null || ch !in ALPHABET) return
                readings.getOrPut(ch) { mutableListOf() }.add(layer)
            }

            val signatureCandidates = linkedSetOf<Char>()
            var signatureUsed = false

            val charVal = item["char"] as? String
            if (charVal != null && charVal.length == 1) add(charVal[0].uppercaseChar(), "char")

            val kNum = item["k"] as? Number
            if (kNum != null && kNum.toDouble() % 1.0 == 0.0) {
                add(MetatronCodex.charOfIndex(kNum.toInt()), "k")
            }

            val xn = item["x"] as? Number
            val yn = item["y"] as? Number
            if (xn != null && yn != null && xn.toDouble() % 1.0 == 0.0 && yn.toDouble() % 1.0 == 0.0) {
                val xi = xn.toInt()
                val yi = yn.toInt()
                if (xi in 1..6 && yi in 1..6) {
                    add(MetatronCodex.charOfIndex(MetatronCodex.indexOfCoords(xi, yi)), "spatial")
                }
            }

            val pulseStr = item["pulse"] as? String
            if (!pulseStr.isNullOrEmpty() && isBinaryToken(pulseStr)) {
                add(MetatronCodex.charOfMorse(MetatronCodex.morseOfPulse(pulseStr)), "pulse")
            }

            val morseStr = item["morse"] as? String
            if (!morseStr.isNullOrEmpty()) {
                add(MetatronCodex.charOfMorse(normaliseMorse(morseStr)), "morse")
            }

            val addr = item["address"] as? String
            if (addr != null && SIX_BIT_REGEX.matches(addr)) {
                add(MetatronCodex.charOfIndex(MetatronCodex.indexOfAddress(addr)), "address")
            }

            val zNum = item["z"] as? Number
            val phiNum = item["phi"] as? Number
            val wNum = item["w"] as? Number
            if (zNum != null && zNum.toDouble() % 1.0 == 0.0 && (phiNum != null || wNum != null)) {
                val zInt = zNum.toInt()
                val phi = if (phiNum != null && phiNum.toDouble().isFinite()) {
                    phiNum.toDouble()
                } else {
                    acos(wNum!!.toDouble().coerceIn(-1.0, 1.0))
                }
                val dots = ((phi / PI) * zInt).roundToInt()
                SIGNATURES["$zInt|$dots"]?.forEach { signatureCandidates.add(it) }
                signatureUsed = true
            }

            val token = SimpleJson.compactPreview(item, 24)
            if (readings.isEmpty() && signatureCandidates.isEmpty()) {
                cells.add(ParsedCell(token = token, error = "no usable field (char/k/x,y/pulse/morse/address/w)"))
                continue
            }

            val ranked = readings.entries.sortedByDescending { it.value.size }
            if (ranked.isEmpty()) {
                val candidates = signatureCandidates.toList()
                if (candidates.size == 1) {
                    cells.add(cellFromChar(candidates[0], token, "w-signature only (z + φ)", layerAgreement = true))
                } else {
                    cells.add(
                        ParsedCell(
                            token = token,
                            error = "w alone cannot resolve ${candidates.joinToString("/").ifEmpty { "any character" }} — add x,y or k",
                        )
                    )
                }
                continue
            }

            val (ch, layers) = ranked[0]
            val conflicts = ranked.drop(1).map { it.key }
            val signatureOk = !signatureUsed || ch in signatureCandidates
            val notes = mutableListOf(layers.joinToString(" + "))
            if (signatureUsed) {
                notes.add(
                    if (signatureOk) "w-signature confirms"
                    else "w-signature rules it out (${signatureCandidates.joinToString("/")})"
                )
            }
            if (conflicts.isNotEmpty()) {
                notes.add("conflict: also reads as ${conflicts.joinToString(", ")}")
            }
            cells.add(
                cellFromChar(
                    char = ch,
                    token = token,
                    note = notes.joinToString(" · "),
                    layerAgreement = conflicts.isEmpty() && signatureOk,
                )
            )
        }
        return cells
    }

    fun countParses(bits: String): Long {
        val n = bits.length
        val dp = LongArray(n + 1)
        dp[n] = 1L
        for (i in n - 1 downTo 0) {
            var acc = 0L
            for (len in 1..MAX_DEPTH) {
                if (i + len > n) break
                val sub = bits.substring(i, i + len)
                if (MetatronCodex.charOfMorse(MetatronCodex.morseOfPulse(sub)) != null) {
                    acc += dp[i + len]
                    if (acc >= PARSE_COUNT_CAP) {
                        acc = PARSE_COUNT_CAP
                        break
                    }
                }
            }
            dp[i] = acc
        }
        return dp[0]
    }

    fun enumerateParses(bits: String, limit: Int = PARSE_LIMIT): List<List<String>> {
        val n = bits.length
        val memo = HashMap<Int, List<List<String>>>()
        fun from(i: Int): List<List<String>> {
            if (i == n) return listOf(emptyList())
            memo[i]?.let { return it }
            val out = mutableListOf<List<String>>()
            for (len in 1..MAX_DEPTH) {
                if (i + len > n) break
                val piece = bits.substring(i, i + len)
                if (MetatronCodex.charOfMorse(MetatronCodex.morseOfPulse(piece)) == null) continue
                for (rest in from(i + len)) {
                    out.add(listOf(piece) + rest)
                    if (out.size >= limit) break
                }
                if (out.size >= limit) break
            }
            memo[i] = out
            return out
        }
        return from(0)
    }

    private data class StreamDecode(
        val cells: List<ParsedCell>,
        val warnings: List<String>,
        val ambiguity: Long,
    )

    private fun decodePulseStream(input: String): StreamDecode {
        val bits = input.filter { it == '0' || it == '1' }
        if (bits.isEmpty()) {
            return StreamDecode(listOf(ParsedCell(token = input, error = "no bits found")), emptyList(), 0)
        }
        val total = countParses(bits)
        val readings = enumerateParses(bits)
        val canonical = readings.firstOrNull().orEmpty()
        val cells = canonical.map { token ->
            val morse = MetatronCodex.morseOfPulse(token)
            val ch = MetatronCodex.charOfMorse(morse)!!
            cellFromChar(ch, token, "morse $morse")
        }
        val notes = mutableListOf<String>()
        if (total > 1) {
            val variants = readings.drop(1).take(3).map { reading ->
                reading.mapNotNull { MetatronCodex.charOfMorse(MetatronCodex.morseOfPulse(it)) }.joinToString("")
            }
            val countStr = if (total >= PARSE_COUNT_CAP) "more than %,d".format(PARSE_COUNT_CAP) else total.toString()
            val suffix = if (variants.isNotEmpty()) "; others: ${variants.joinToString(", ")}" else ""
            notes.add("ambiguous stream: $countStr reading(s) possible — showing the shortest-token parse$suffix")
        }
        return StreamDecode(cells = cells, warnings = notes, ambiguity = total)
    }

    private fun decodeAddressStream(input: String): List<ParsedCell> {
        val bits = input.filter { it == '0' || it == '1' }
        if (bits.isEmpty()) return listOf(ParsedCell(token = input, error = "no bits found"))
        if (bits.length % 6 != 0) {
            return listOf(
                ParsedCell(
                    token = input,
                    error = "${bits.length} bits is not a whole number of 6-bit addresses",
                )
            )
        }
        val tokens = bits.chunked(6)
        return decodeAddress(tokens)
    }

    fun autoDetect(input: String): List<FormatGuess> {
        val text = input.trim()
        if (text.isEmpty()) return emptyList()
        val guesses = mutableListOf<FormatGuess>()

        if (text.startsWith("[") || text.startsWith("{")) {
            try {
                SimpleJson.parse(text)
                guesses.add(FormatGuess(WireFormat.JSON, "parses as JSON state objects"))
                return guesses
            } catch (e: Exception) {
                guesses.add(FormatGuess(WireFormat.JSON, "looks like JSON but fails to parse — ${e.message}"))
            }
        }

        val tokens = flatTokens(text)
        if (tokens.isEmpty()) return guesses

        if (tokens.all(::isMorseToken)) {
            guesses.add(FormatGuess(WireFormat.MORSE, "every token is dots and dashes"))
            return guesses
        }

        if (tokens.all(::isBinaryToken)) {
            val single = tokens.size == 1
            val allSix = tokens.all { it.length == 6 }
            val allPulse = tokens.all { it.length <= MAX_DEPTH && MetatronCodex.charOfMorse(MetatronCodex.morseOfPulse(it)) != null }
            val joined = tokens.joinToString("")
            if (!single && allSix) {
                guesses.add(FormatGuess(WireFormat.ADDRESS, "tokens of exactly 6 bits (a 6-bit token is too long to be a pulse)"))
            }
            if (!single && allPulse) {
                guesses.add(FormatGuess(WireFormat.PULSE, "every token is a codex pulse of $MAX_DEPTH bits or fewer"))
            }
            if (single) {
                if (joined.length % 6 == 0) {
                    guesses.add(FormatGuess(WireFormat.ADDRESS_STREAM, "one binary run, a whole number of 6-bit addresses"))
                }
                guesses.add(FormatGuess(WireFormat.PULSE_STREAM, "one binary run — Morse is not prefix-free, so this is read as a pulse stream"))
            }
            return guesses
        }

        if (tokens.all(::isNumericToken)) {
            val numbers = tokens.mapNotNull { it.toDoubleOrNull() }
            if (numbers.size == tokens.size) {
                val allInt = numbers.all { it % 1.0 == 0.0 }
                val within = { min: Double, max: Double -> numbers.all { it in min..max } }
                val groupFours = tokens.size >= 4 && tokens.size % 4 == 0 &&
                    numbers.filterIndexed { index, _ -> index % 4 == 3 }.all { it in -1.0001..1.0001 }
                if (groupFours) {
                    guesses.add(FormatGuess(WireFormat.VECTOR_4D, "groups of four numbers whose 4th value is a cosine/phase"))
                }
                if (tokens.size % 2 == 0 && within(1.0, 6.0)) {
                    guesses.add(FormatGuess(WireFormat.SPATIAL, "an even count of numbers in 1…6 — x,y pairs"))
                }
                if (allInt && within(0.0, (ALPHABET.length - 1).toDouble())) {
                    guesses.add(FormatGuess(WireFormat.K_INDEX, "indices inside 0…${ALPHABET.length - 1}"))
                }
                if (guesses.isEmpty()) {
                    guesses.add(FormatGuess(WireFormat.VECTOR_4D, "groups of four numbers (fallback reading)"))
                }
                return guesses
            }
        }

        return guesses
    }

    fun decodePayload(input: String, format: WireFormat? = null): DecodeResult {
        if (input.isBlank()) {
            return DecodeResult(ok = false, error = "nothing to decode")
        }

        var chosen = format
        var alternatives = emptyList<FormatGuess>()
        var reason = ""

        if (chosen == null) {
            val guesses = autoDetect(input)
            if (guesses.isEmpty()) {
                return DecodeResult(
                    ok = false,
                    error = "no wire format recognised — expecting morse, pulse bits, 6-bit addresses, k indices, x,y pairs, x,y,z,w vectors, a bitstream or JSON",
                )
            }
            chosen = guesses[0].format
            reason = guesses[0].reason
            alternatives = guesses.drop(1)
        }

        val cells: List<ParsedCell>
        val warnings: List<String>
        val ambiguity: Long?

        if (chosen == WireFormat.PULSE_STREAM) {
            val stream = decodePulseStream(input)
            cells = stream.cells
            warnings = stream.warnings
            ambiguity = stream.ambiguity
        } else {
            warnings = emptyList()
            ambiguity = null
            cells = when (chosen) {
                WireFormat.MORSE -> decodeMorseOrPulse(flatTokens(input), isMorse = true)
                WireFormat.PULSE -> decodeMorseOrPulse(flatTokens(input), isMorse = false)
                WireFormat.ADDRESS -> decodeAddress(flatTokens(input))
                WireFormat.K_INDEX -> decodeK(flatTokens(input))
                WireFormat.SPATIAL -> decodeSpatialTokens(flatTokens(input))
                WireFormat.VECTOR_4D -> decodeVector4d(flatTokens(input))
                WireFormat.JSON -> decodeJson(input)
                WireFormat.ADDRESS_STREAM -> decodeAddressStream(input)
                WireFormat.PULSE_STREAM -> emptyList()
            }
        }

        val errors = cells.filter { it.error != null }
        val good = cells.filter { it.error == null && it.char != null }
        val checked = cells.filter { it.layerAgreement != null }
        val disagreed = checked.filter { it.layerAgreement == false }

        return DecodeResult(
            ok = good.isNotEmpty() && errors.isEmpty(),
            format = chosen,
            formatLabel = chosen.label,
            reason = reason,
            alternatives = alternatives,
            text = good.mapNotNull { it.char }.joinToString(""),
            cells = cells,
            errors = errors.map { "${it.token}: ${it.error}" },
            warnings = warnings,
            layerChecks = checked.size,
            layerDisagreements = disagreed.size,
            ambiguity = ambiguity,
            partial = good.isNotEmpty() && errors.isNotEmpty(),
        )
    }

    fun verifyWireFormats(): WireFormatVerification {
        val cases = listOf(
            "all 36 states" to ALPHABET,
            "reference $REFERENCE_PAYLOAD" to REFERENCE_PAYLOAD,
        )
        val rows = mutableListOf<WireFormatVerificationRow>()
        for (format in WireFormat.entries) {
            for ((name, text) in cases) {
                val states = MetatronCodex.encodeText(text).states
                val wire = encodePayload(states, format)
                val back = decodePayload(wire, format)
                val passed = if (format == WireFormat.PULSE_STREAM) {
                    back.ok && back.text.isNotEmpty()
                } else {
                    back.ok && back.text == text
                }
                rows.add(
                    WireFormatVerificationRow(
                        format = format,
                        caseName = name,
                        wirePreview = wire.take(40),
                        decodedPreview = back.text.take(40),
                        passed = passed,
                    )
                )
            }
        }
        val parseCount = countParses(
            encodePayload(MetatronCodex.encodeText(REFERENCE_PAYLOAD).states, WireFormat.PULSE_STREAM)
        )
        return WireFormatVerification(
            total = rows.size,
            passed = rows.count { it.passed },
            rows = rows,
            referenceParseCount = parseCount,
        )
    }
}
