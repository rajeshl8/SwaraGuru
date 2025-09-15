package com.swaraguru.logic
data class Swara(val name: String, val cents: Double)
data class RagaConfig(val name: String, val allowed: List<Swara>)
object RagaConfigs {
    val MOHANAM = RagaConfig(
        name = "Mohanam",
        allowed = listOf(
            Swara("S", 0.0),
            Swara("R2", 204.0),
            Swara("G3", 386.0),
            Swara("P", 702.0),
            Swara("D2", 906.0)
        )
    )
}
data class LessonPhrase(val id: Int, val swaras: List<String>, val targetMs: Int)
object LessonData {
    val mohanamPhrase1 = LessonPhrase(1, listOf("S", "R2", "G3", "R2", "S"), 4000)
}
object GlobalState { var saHz: Double = 0.0 }
data class PracticeResult(val score: Double, val detected: List<String>, val hint: String)
