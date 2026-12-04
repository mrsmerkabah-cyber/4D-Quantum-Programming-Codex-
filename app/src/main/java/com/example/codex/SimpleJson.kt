package com.example.codex

/**
 * Minimal RFC 8259 JSON parser and serializer in pure Kotlin so the codex
 * translator operates identically in both Android and pure JVM environments.
 */
internal object SimpleJson {

    fun parse(input: String): Any? {
        val parser = Parser(input)
        val value = parser.readValue()
        parser.skipWhitespace()
        if (!parser.eof()) {
            throw IllegalArgumentException("Unexpected trailing character at position ${parser.pos}")
        }
        return value
    }

    fun stringifyArrayOfObjects(rows: List<Map<String, Any?>>): String = buildString {
        append('[')
        rows.forEachIndexed { rowIdx, map ->
            if (rowIdx > 0) append(',')
            append('{')
            var first = true
            for ((k, v) in map) {
                if (!first) append(',')
                first = false
                appendEscapedString(k)
                append(':')
                appendValue(v)
            }
            append('}')
        }
        append(']')
    }

    fun compactPreview(obj: Map<String, Any?>, maxLen: Int = 24): String {
        val raw = buildString {
            append('{')
            var first = true
            for ((k, v) in obj) {
                if (!first) append(',')
                first = false
                appendEscapedString(k)
                append(':')
                appendValue(v)
            }
            append('}')
        }
        return raw.take(maxLen)
    }

    private fun StringBuilder.appendValue(v: Any?) {
        when (v) {
            null -> append("null")
            is Boolean -> append(if (v) "true" else "false")
            is Number -> append(v.toString())
            is String -> appendEscapedString(v)
            is Map<*, *> -> {
                append('{')
                var first = true
                for ((k, mv) in v) {
                    if (!first) append(',')
                    first = false
                    appendEscapedString(k.toString())
                    append(':')
                    appendValue(mv)
                }
                append('}')
            }
            is List<*> -> {
                append('[')
                v.forEachIndexed { idx, item ->
                    if (idx > 0) append(',')
                    appendValue(item)
                }
                append(']')
            }
            else -> appendEscapedString(v.toString())
        }
    }

    private fun StringBuilder.appendEscapedString(s: String) {
        append('"')
        for (ch in s) {
            when (ch) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\b' -> append("\\b")
                '\u000C' -> append("\\f")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> {
                    if (ch.code < 0x20) append("\\u%04x".format(ch.code))
                    else append(ch)
                }
            }
        }
        append('"')
    }

    private class Parser(private val src: String) {
        var pos: Int = 0

        fun eof(): Boolean = pos >= src.length

        fun skipWhitespace() {
            while (pos < src.length && src[pos].isWhitespace()) pos++
        }

        fun readValue(): Any? {
            skipWhitespace()
            if (eof()) throw IllegalArgumentException("Unexpected end of JSON input")
            return when (val ch = src[pos]) {
                '{' -> readObject()
                '[' -> readArray()
                '"' -> readString()
                't' -> readLiteral("true", true)
                'f' -> readLiteral("false", false)
                'n' -> readLiteral("null", null)
                '-', in '0'..'9' -> readNumber()
                else -> throw IllegalArgumentException("Unexpected token '$ch' at position $pos")
            }
        }

        private fun readObject(): Map<String, Any?> {
            pos++ // '{'
            val map = linkedMapOf<String, Any?>()
            skipWhitespace()
            if (!eof() && src[pos] == '}') {
                pos++
                return map
            }
            while (true) {
                skipWhitespace()
                if (eof() || src[pos] != '"') {
                    throw IllegalArgumentException("Expected object key at position $pos")
                }
                val key = readString()
                skipWhitespace()
                if (eof() || src[pos] != ':') {
                    throw IllegalArgumentException("Expected ':' after key '$key' at position $pos")
                }
                pos++
                val value = readValue()
                map[key] = value
                skipWhitespace()
                if (eof()) throw IllegalArgumentException("Unterminated JSON object")
                when (src[pos]) {
                    ',' -> pos++
                    '}' -> {
                        pos++
                        return map
                    }
                    else -> throw IllegalArgumentException("Expected ',' or '}' at position $pos")
                }
            }
        }

        private fun readArray(): List<Any?> {
            pos++ // '['
            val list = mutableListOf<Any?>()
            skipWhitespace()
            if (!eof() && src[pos] == ']') {
                pos++
                return list
            }
            while (true) {
                list.add(readValue())
                skipWhitespace()
                if (eof()) throw IllegalArgumentException("Unterminated JSON array")
                when (src[pos]) {
                    ',' -> pos++
                    ']' -> {
                        pos++
                        return list
                    }
                    else -> throw IllegalArgumentException("Expected ',' or ']' at position $pos")
                }
            }
        }

        private fun readString(): String {
            pos++ // '"'
            val sb = StringBuilder()
            while (pos < src.length) {
                val ch = src[pos++]
                when (ch) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (eof()) throw IllegalArgumentException("Unterminated escape sequence")
                        when (val esc = src[pos++]) {
                            '"', '\\', '/' -> sb.append(esc)
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                if (pos + 4 > src.length) throw IllegalArgumentException("Invalid \\u escape")
                                val hex = src.substring(pos, pos + 4)
                                val code = hex.toIntOrNull(16)
                                    ?: throw IllegalArgumentException("Invalid unicode escape \\u$hex")
                                sb.append(code.toChar())
                                pos += 4
                            }
                            else -> throw IllegalArgumentException("Invalid escape '\\$esc'")
                        }
                    }
                    else -> sb.append(ch)
                }
            }
            throw IllegalArgumentException("Unterminated string literal")
        }

        private fun readLiteral(expected: String, result: Any?): Any? {
            if (!src.startsWith(expected, pos)) {
                throw IllegalArgumentException("Invalid literal at position $pos")
            }
            pos += expected.length
            return result
        }

        private fun readNumber(): Number {
            val start = pos
            if (src[pos] == '-') pos++
            while (pos < src.length && src[pos] in '0'..'9') pos++
            var isFloat = false
            if (pos < src.length && src[pos] == '.') {
                isFloat = true
                pos++
                if (pos >= src.length || src[pos] !in '0'..'9') {
                    throw IllegalArgumentException("Invalid decimal at position $pos")
                }
                while (pos < src.length && src[pos] in '0'..'9') pos++
            }
            if (pos < src.length && (src[pos] == 'e' || src[pos] == 'E')) {
                isFloat = true
                pos++
                if (pos < src.length && (src[pos] == '+' || src[pos] == '-')) pos++
                if (pos >= src.length || src[pos] !in '0'..'9') {
                    throw IllegalArgumentException("Invalid exponent at position $pos")
                }
                while (pos < src.length && src[pos] in '0'..'9') pos++
            }
            val token = src.substring(start, pos)
            return if (isFloat) {
                token.toDoubleOrNull() ?: throw IllegalArgumentException("Invalid number '$token'")
            } else {
                token.toLongOrNull() ?: token.toDoubleOrNull()
                ?: throw IllegalArgumentException("Invalid integer '$token'")
            }
        }
    }
}
