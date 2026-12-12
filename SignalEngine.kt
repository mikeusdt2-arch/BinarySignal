package com.example.binarysignal

import java.util.Locale
import kotlin.math.abs

enum class Direction { CALL, PUT, NEUTRAL }

data class Signal(
    val direction: Direction,
    /** ระดับที่ตัวชี้วัดเห็นตรงกัน 0-100 (ไม่ใช่ความน่าจะเป็นที่จะชนะ) */
    val agreement: Int,
    val rsi: Double,
    val emaFast: Double,
    val emaSlow: Double,
    val macdHist: Double,
    val reasons: List<String>,
)

data class Backtest(val trades: Int, val wins: Int) {
    val winRate: Double get() = if (trades == 0) 0.0 else wins * 100.0 / trades
}

object SignalEngine {
    const val MIN_CANDLES = 40

    fun analyze(closes: List<Double>): Signal {
        val rsi = Indicators.rsi(closes)
        val fast = Indicators.ema(closes, 9).last()
        val slow = Indicators.ema(closes, 21).last()
        val hist = Indicators.macdHistogram(closes)

        var score = 0
        val reasons = mutableListOf<String>()

        if (fast > slow) {
            score++
            reasons += "EMA9 อยู่เหนือ EMA21 (แนวโน้มระยะสั้นขึ้น)"
        } else {
            score--
            reasons += "EMA9 อยู่ใต้ EMA21 (แนวโน้มระยะสั้นลง)"
        }

        when {
            rsi < 35 -> {
                score++
                reasons += String.format(Locale.US, "RSI %.1f ต่ำ (oversold) มีโอกาสเด้งขึ้น", rsi)
            }
            rsi > 65 -> {
                score--
                reasons += String.format(Locale.US, "RSI %.1f สูง (overbought) มีโอกาสย่อลง", rsi)
            }
            else -> reasons += String.format(Locale.US, "RSI %.1f อยู่โซนกลาง ไม่ให้สัญญาณ", rsi)
        }

        if (hist > 0) {
            score++
            reasons += "MACD histogram เป็นบวก (โมเมนตัมขึ้น)"
        } else {
            score--
            reasons += "MACD histogram เป็นลบ (โมเมนตัมลง)"
        }

        val direction = when {
            score >= 2 -> Direction.CALL
            score <= -2 -> Direction.PUT
            else -> Direction.NEUTRAL
        }
        return Signal(direction, abs(score) * 100 / 3, rsi, fast, slow, hist, reasons)
    }

    /**
     * ย้อนทดสอบกับข้อมูลจริงที่โหลดมา: ที่แต่ละแท่งที่ปิดแล้ว ให้คำนวณสัญญาณ
     * แล้วดูว่าแท่งถัดไปปิดสูง/ต่ำกว่าตามที่สัญญาณบอกหรือไม่
     */
    fun backtest(closes: List<Double>): Backtest {
        var trades = 0
        var wins = 0
        for (i in MIN_CANDLES until closes.size - 1) {
            val s = analyze(closes.subList(0, i + 1))
            if (s.direction == Direction.NEUTRAL) continue
            val now = closes[i]
            val next = closes[i + 1]
            if (next == now) continue
            trades++
            val win = (s.direction == Direction.CALL && next > now) ||
                (s.direction == Direction.PUT && next < now)
            if (win) wins++
        }
        return Backtest(trades, wins)
    }
}
