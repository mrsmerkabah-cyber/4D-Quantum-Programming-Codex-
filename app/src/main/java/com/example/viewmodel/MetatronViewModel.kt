package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.codex.CodexMetadata
import com.example.codex.DecodeResult
import com.example.codex.MetatronCodex
import com.example.codex.MetatronTranslate
import com.example.codex.PRESET_PAYLOADS
import com.example.codex.PayloadAnalysis
import com.example.codex.REFERENCE_PAYLOAD
import com.example.codex.ReferenceVerification
import com.example.codex.WireFormat
import com.example.codex.WireFormatVerification
import com.example.network.CodexWatchRepository
import com.example.network.WatchScan
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class MetatronTab {
    CODEX_4D,
    STREAMS_STATS,
    TRANSLATOR,
    WATCH_SPEC,
}

data class MetatronUiState(
    val currentTab: MetatronTab = MetatronTab.CODEX_4D,
    val payloadInput: String = REFERENCE_PAYLOAD,
    val analysis: PayloadAnalysis = MetatronCodex.analyze(REFERENCE_PAYLOAD),
    val selectedIndex: Int = REFERENCE_PAYLOAD.length,
    val statusMessage: String = "codex ready · reference payload $REFERENCE_PAYLOAD reproduces 7/7 rows · ⟨Ψ|Ψ⟩ = 1.000000000",
    val statusIsPositive: Boolean = true,
    val autoRotate: Boolean = true,
    val resetViewNonce: Int = 0,
    val referenceVerification: ReferenceVerification = MetatronCodex.verifyReference(),
    val wireVerification: WireFormatVerification = MetatronTranslate.verifyWireFormats(),
    val translatorInput: String = WireFormat.MORSE.example,
    val translatorFormat: WireFormat? = null, // null == auto-detect
    val decodeResult: DecodeResult? = null,
    val watchScan: WatchScan? = null,
    val watchScanning: Boolean = false,
    val watchProgressSource: String = "",
)

class MetatronViewModel(application: Application) : AndroidViewModel(application) {

    private val watchRepository = CodexWatchRepository(application.applicationContext)

    private val _uiState = MutableStateFlow(
        MetatronUiState(
            watchScan = watchRepository.loadCachedScan(),
            decodeResult = MetatronTranslate.decodePayload(WireFormat.MORSE.example, WireFormat.MORSE),
        )
    )
    val uiState: StateFlow<MetatronUiState> = _uiState.asStateFlow()

    init {
        if (watchRepository.isStale(_uiState.value.watchScan)) {
            scanWatch(force = false)
        }
    }

    fun selectTab(tab: MetatronTab) {
        _uiState.update { it.copy(currentTab = tab) }
    }

    fun updatePayloadInput(text: String) {
        _uiState.update { it.copy(payloadInput = text) }
    }

    fun encodePayload(source: String = _uiState.value.payloadInput) {
        val normalized = source.trim().uppercase()
        val analysis = MetatronCodex.analyze(normalized)
        val count = analysis.payload.size
        val statusMsg: String
        val positive: Boolean
        if (count == 0) {
            statusMsg = "nothing to encode — type letters A–Z or digits 0–9"
            positive = false
        } else {
            statusMsg = "encoded $count states · ${if (analysis.verify.ok) "codex verified 36/36" else "codex check failed"}"
            positive = analysis.verify.ok
        }
        _uiState.update {
            it.copy(
                payloadInput = normalized,
                analysis = analysis,
                selectedIndex = count,
                statusMessage = statusMsg,
                statusIsPositive = positive,
            )
        }
    }

    fun selectNode(index: Int) {
        val count = _uiState.value.analysis.payload.size
        if (index in 1..count) {
            _uiState.update { it.copy(selectedIndex = index) }
        }
    }

    fun selectMatrixCell(k: Int) {
        val matching = _uiState.value.analysis.payload.filter { it.state.k == k }
        if (matching.isNotEmpty()) {
            val current = _uiState.value.selectedIndex
            val next = matching.firstOrNull { it.index > current } ?: matching.first()
            selectNode(next.index)
        } else {
            // Append character to input & encode or preview? Mirror web: inactive cell is non-payload; allow appending on click if desired?
            // Keeping strict web parity: only used cells select in payload.
        }
    }

    fun measureWavefunction() {
        val analysis = _uiState.value.analysis
        if (analysis.payload.isEmpty()) return
        val weights = analysis.sup.terms.map { it.re * it.re + it.im * it.im }
        val total = weights.sum()
        var roll = Random.nextDouble() * total
        var picked = analysis.payload.lastIndex
        for (i in weights.indices) {
            roll -= weights[i]
            if (roll <= 0.0) {
                picked = i
                break
            }
        }
        val entry = analysis.payload[picked]
        val s = entry.state
        _uiState.update {
            it.copy(
                selectedIndex = entry.index,
                statusMessage = "measured · wavefunction collapsed to |ψ${entry.index}⟩ = ${s.char} at (${s.x}, ${s.y}, ${s.z})",
                statusIsPositive = true,
            )
        }
    }

    fun pickRandomPreset() {
        val current = _uiState.value.payloadInput.trim().uppercase()
        val choices = PRESET_PAYLOADS.filter { it != current }
        val chosen = choices.randomOrNull() ?: REFERENCE_PAYLOAD
        encodePayload(chosen)
    }

    fun toggleAutoRotate() {
        _uiState.update { it.copy(autoRotate = !it.autoRotate) }
    }

    fun resetTesseractView() {
        _uiState.update { it.copy(resetViewNonce = it.resetViewNonce + 1) }
    }

    fun buildSharePayloadText(): String {
        val state = _uiState.value
        val analysis = state.analysis
        val src = analysis.states.joinToString("") { it.char.toString() }.ifEmpty { state.payloadInput }
        val addresses = analysis.states.joinToString(" ") { it.address }
        val pulses = analysis.states.joinToString("|") { it.pulse }
        return buildString {
            appendLine("${CodexMetadata.NAME} — Payload: $src")
            appendLine("States: ${analysis.stats.states} | Codex: ${analysis.stats.codexBits} bits | ⟨Ψ|Ψ⟩ = ${MetatronCodex.formatFixed(analysis.sup.normSquared, 6)}")
            if (addresses.isNotEmpty()) appendLine("Address stream: $addresses")
            if (pulses.isNotEmpty()) appendLine("Pulse stream: $pulses")
        }
    }

    // --- Translator actions ---

    fun updateTranslatorInput(text: String) {
        _uiState.update { it.copy(translatorInput = text) }
    }

    fun setTranslatorFormat(format: WireFormat?) {
        _uiState.update { it.copy(translatorFormat = format) }
        decodeTranslator(format)
    }

    fun decodeTranslator(formatOverride: WireFormat? = _uiState.value.translatorFormat): DecodeResult {
        val result = MetatronTranslate.decodePayload(_uiState.value.translatorInput, formatOverride)
        _uiState.update { it.copy(decodeResult = result) }
        return result
    }

    fun decodeAndLoadIntoCodex() {
        val result = decodeTranslator()
        if (result.text.isNotEmpty()) {
            encodePayload(result.text)
            _uiState.update {
                it.copy(
                    translatorInput = result.text,
                    currentTab = MetatronTab.CODEX_4D,
                )
            }
        }
    }

    fun loadTranslatorExample() {
        val morseExample = MetatronTranslate.encodePayload(REFERENCE_PAYLOAD, WireFormat.MORSE)
        _uiState.update {
            it.copy(
                translatorFormat = WireFormat.MORSE,
                translatorInput = morseExample,
            )
        }
        decodeTranslator(WireFormat.MORSE)
    }

    // --- Codex Watch actions ---

    fun scanWatch(force: Boolean = true) {
        if (_uiState.value.watchScanning) return
        if (!force && !watchRepository.isStale(_uiState.value.watchScan)) return

        viewModelScope.launch {
            _uiState.update { it.copy(watchScanning = true, watchProgressSource = "initializing…") }
            val scan = watchRepository.scanPublicSources { sourceLabel ->
                _uiState.update { it.copy(watchProgressSource = sourceLabel) }
            }
            _uiState.update {
                it.copy(
                    watchScan = scan,
                    watchScanning = false,
                    watchProgressSource = "",
                )
            }
        }
    }
}
