package com.coc.lootsiren.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class LootLogEntry(
    val timestamp: String,
    val gold: Int,
    val elixir: Int,
    val dark: Int
)

object LootHistoryStore {
    private val _basesScanned = MutableStateFlow(0)
    val basesScanned: StateFlow<Int> = _basesScanned.asStateFlow()

    private val _logs = MutableStateFlow<List<LootLogEntry>>(emptyList())
    val logs: StateFlow<List<LootLogEntry>> = _logs.asStateFlow()

    private var lastSignature = ""

    fun recordScan(gold: Int, elixir: Int) {
        if (gold <= 0 && elixir <= 0) return
        val sig = "$gold-$elixir"
        if (sig != lastSignature) {
            lastSignature = sig
            _basesScanned.value += 1
        }
    }

    fun addJackpot(gold: Int, elixir: Int, dark: Int) {
        val time = SimpleDateFormat("hh:mm:ss a", Locale.US).format(Date())
        val entry = LootLogEntry(time, gold, elixir, dark)
        _logs.value = listOf(entry) + _logs.value.take(49)
    }

    fun resetSession() {
        _basesScanned.value = 0
        _logs.value = emptyList()
        lastSignature = ""
    }
}
