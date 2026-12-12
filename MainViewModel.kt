package com.example.binarysignal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class UiState(
    val symbol: String = "BTCUSDT",
    val interval: String = "1m",
    val loading: Boolean = false,
    val error: String? = null,
    val price: Double? = null,
    val signal: Signal? = null,
    val backtest: Backtest? = null,
    val updatedAt: String? = null,
)

class MainViewModel : ViewModel() {
    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()
    private var job: Job? = null

    init {
        startLoop()
    }

    fun select(symbol: String? = null, interval: String? = null) {
        _state.update {
            it.copy(
                symbol = symbol ?: it.symbol,
                interval = interval ?: it.interval,
                signal = null,
                backtest = null,
            )
        }
        startLoop()
    }

    fun refresh() = startLoop()

    private fun startLoop() {
        job?.cancel()
        job = viewModelScope.launch {
            while (true) {
                load()
                delay(30_000)
            }
        }
    }

    private suspend fun load() {
        val s = _state.value
        _state.update { it.copy(loading = true, error = null) }
        try {
            val candles = MarketApi.klines(s.symbol, s.interval)
            // แท่งสุดท้ายยังไม่ปิด จึงใช้เป็นราคาล่าสุดเท่านั้น ไม่เอามาคำนวณสัญญาณ
            val closed = candles.dropLast(1).map { it.close }
            val time = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
            if (closed.size < SignalEngine.MIN_CANDLES + 2) {
                _state.update { it.copy(loading = false, error = "ข้อมูลไม่พอสำหรับคำนวณ") }
                return
            }
            val signal = SignalEngine.analyze(closed)
            val backtest = SignalEngine.backtest(closed)
            _state.update {
                it.copy(
                    loading = false,
                    price = candles.last().close,
                    signal = signal,
                    backtest = backtest,
                    updatedAt = time,
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _state.update { it.copy(loading = false, error = "โหลดข้อมูลไม่สำเร็จ: ${e.message}") }
        }
    }
}
