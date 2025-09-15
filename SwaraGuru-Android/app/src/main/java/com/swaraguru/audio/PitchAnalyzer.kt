package com.swaraguru.audio
import com.swaraguru.logic.PracticeResult
import com.swaraguru.logic.RagaConfig
import com.swaraguru.logic.LessonPhrase
import kotlin.math.*
class PitchAnalyzer(private val sampleRate: Int) {
    private val calibrationPitches = mutableListOf<Double>()
    private val practiceSwaras = mutableListOf<String>()
    fun resetCalibration() { calibrationPitches.clear() }
    fun feedCalibration(frame: FloatArray) {
        val f0 = estimateF0(frame) ?: return
        if (f0 in 70.0..800.0) calibrationPitches.add(f0)
    }
    fun finishCalibration(): Double {
        if (calibrationPitches.size < 20) return 0.0
        val sorted = calibrationPitches.sorted()
        val trim = (sorted.size * 0.1).toInt().coerceAtMost(10)
        val core = sorted.drop(trim).dropLast(trim)
        return core.average()
    }
    fun beginPractice() { practiceSwaras.clear() }
    fun feedPractice(frame: FloatArray, saHz: Double, raga: RagaConfig) {
        if (saHz <= 0) return
        val f0 = estimateF0(frame) ?: return
        if (f0 !in 70.0..1000.0) return
        val cents = 1200.0 * ln(f0 / saHz) / ln(2.0)
        val sw = snapToSwara(cents, raga)
        practiceSwaras.add(sw)
    }
    fun finishPractice(target: LessonPhrase): PracticeResult {
        val collapsed = mutableListOf<String>()
        var last: String? = null
        for (s in practiceSwaras) { if (s != last) { collapsed.add(s); last = s } }
        val detected = collapsed
        val score = alignScore(detected, target.swaras)
        val hint = buildHint(detected, target.swaras)
        return PracticeResult(score, detected, hint)
    }
    private fun alignScore(pred: List<String>, target: List<String>): Double {
        if (pred.isEmpty()) return 0.0
        val n = pred.size; val m = target.size
        val dp = Array(n + 1) { IntArray(m + 1) { 1_000_000 } }
        dp[0][0] = 0
        for (i in 0..n) for (j in 0..m) {
            if (i < n && j < m) {
                val cost = if (pred[i] == target[j]) 0 else 1
                dp[i + 1][j + 1] = min(dp[i + 1][j + 1], dp[i][j] + cost)
            }
            if (i < n) dp[i + 1][j] = min(dp[i + 1][j], dp[i][j] + 1)
            if (j < m) dp[i][j + 1] = min(dp[i][j + 1], dp[i][j] + 1)
        }
        val dist = dp[n][m].toDouble()
        val maxLen = max(n, m).toDouble().coerceAtLeast(1.0)
        return (1.0 - dist / maxLen).coerceIn(0.0, 1.0)
    }
    private fun buildHint(pred: List<String>, target: List<String>): String {
        if (pred.isEmpty()) return "Couldn’t detect notes. Try a bit louder in a quiet room."
        val mismatches = mutableListOf<String>()
        val minLen = min(pred.size, target.size)
        for (i in 0 until minLen) if (pred[i] != target[i]) mismatches.add("At step ${i+1}, aim for ${target[i]}")
        return mismatches.joinToString("; ")
    }
    private fun snapToSwara(cents: Double, raga: RagaConfig): String {
        var best = raga.allowed[0]; var bestErr = Double.MAX_VALUE
        for (sw in raga.allowed) { val err = kotlin.math.abs(cents - sw.cents); if (err < bestErr) { bestErr = err; best = sw } }
        return best.name
    }
    private fun estimateF0(frame: FloatArray): Double? {
        val n = frame.size; if (n < 512) return null
        val buf = FloatArray(n)
        var mean = 0.0; for (i in 0 until n) mean += frame[i]; mean /= n
        for (i in 0 until n) buf[i] = (frame[i] - mean.toFloat())
        val minF = 80.0; val maxF = 900.0
        val minLag = (sampleRate / maxF).toInt(); val maxLag = (sampleRate / minF).toInt().coerceAtMost(n - 1)
        val ac = FloatArray(maxLag + 1)
        for (lag in 0..maxLag) {
            var sum = 0.0; var i = 0
            while (i + lag < n) { sum += (buf[i] * buf[i + lag]).toDouble(); i++ }
            ac[lag] = sum.toFloat()
        }
        var bestLag = -1; var bestVal = Float.NEGATIVE_INFINITY
        for (lag in minLag..maxLag) { val v = ac[lag]; if (v > bestVal) { bestVal = v; bestLag = lag } }
        if (bestLag <= 0) return null
        return sampleRate.toDouble() / bestLag.toDouble()
    }
}
