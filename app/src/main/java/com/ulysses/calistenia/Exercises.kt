package com.ulysses.calistenia

import kotlin.math.roundToInt

/**
 * Pose do boneco numa caixa 100x100 (chão em y=90).
 * Pontos: cabeça, pescoço, cotovelo/mão do lado de trás, cotovelo/mão do lado da frente,
 * quadril, joelho/pé de trás, joelho/pé da frente.
 */
class Pose(val p: FloatArray) {
    companion object {
        const val HEAD = 0; const val NECK = 1
        const val EL = 2; const val HL = 3; const val ER = 4; const val HR = 5
        const val HIP = 6; const val KL = 7; const val FL = 8; const val KR = 9; const val FR = 10
    }
}

private fun pose(vararg xy: Number) = Pose(FloatArray(xy.size) { xy[it].toFloat() })

enum class Kind { REPS, TIME }

class Exercise(
    val id: String,
    val name: String,
    val kind: Kind,
    /** repetições (REPS) ou segundos (TIME) no dia 1, nível iniciante */
    val base: Int,
    /** segundos por repetição */
    val tempo: Float,
    /** repetições contadas por ciclo da animação (2 = conta cada lado) */
    val repsPerCycle: Int,
    val front: Boolean,
    val tip: String,
    val poses: List<Pose>
) {
    val cycle: Float get() = tempo * repsPerCycle
}

object Exercises {

    val polichinelo = Exercise(
        "polichinelo", "Polichinelo", Kind.TIME, 25, 1.0f, 1, true,
        "Abra pernas e braços ao mesmo tempo, num ritmo constante. Aterrisse na ponta dos pés.",
        listOf(
            pose(50, 14, 50, 23, 43, 34, 41, 46, 57, 34, 59, 46, 50, 52, 47, 71, 46, 90, 53, 71, 54, 90),
            pose(50, 12, 50, 21, 41, 12, 36, 2, 59, 12, 64, 2, 50, 50, 42, 68, 35, 87, 58, 68, 65, 87)
        )
    )

    val agachamento = Exercise(
        "agachamento", "Agachamento", Kind.REPS, 12, 2.6f, 1, false,
        "Pés na largura dos ombros. Desça como se fosse sentar numa cadeira, joelhos apontando para a frente e calcanhar no chão.",
        listOf(
            pose(50, 14, 50, 23, 61, 24, 73, 24, 62, 25, 74, 25, 50, 52, 50, 71, 50, 90, 51, 71, 51, 90),
            pose(58, 32, 55, 40, 66, 40, 78, 40, 67, 41, 79, 41, 38, 64, 56, 70, 51, 90, 57, 70, 52, 90)
        )
    )

    val abdominal = Exercise(
        "abdominal", "Abdominal", Kind.REPS, 12, 2.2f, 1, false,
        "Deitado, joelhos dobrados. Suba só os ombros usando a barriga, sem puxar o pescoço com as mãos.",
        listOf(
            pose(20, 84, 29, 85, 30, 76, 23, 80, 31, 77, 24, 81, 57, 86, 69, 70, 80, 87, 70, 71, 81, 88),
            pose(29, 65, 35, 72, 38, 64, 31, 62, 39, 65, 32, 63, 57, 86, 69, 70, 80, 87, 70, 71, 81, 88)
        )
    )

    val prancha = Exercise(
        "prancha", "Prancha", Kind.TIME, 20, 3.0f, 1, false,
        "Apoie antebraços e pontas dos pés. Corpo reto da cabeça ao calcanhar, barriga contraída. Respire.",
        listOf(
            pose(20, 66, 28, 71, 28, 86, 40, 87, 29, 86, 41, 87, 54, 74, 72, 80, 90, 86, 73, 80, 91, 86),
            pose(20, 65, 28, 70, 28, 86, 40, 87, 29, 86, 41, 87, 54, 72, 72, 79, 90, 86, 73, 79, 91, 86)
        )
    )

    val escalador = Exercise(
        "escalador", "Escalador", Kind.TIME, 20, 0.45f, 2, false,
        "Em posição de flexão, traga um joelho de cada vez em direção ao peito, rápido, sem levantar o quadril.",
        listOf(
            pose(20, 54, 28, 60, 28, 72, 28, 86, 29, 72, 29, 86, 54, 66, 72, 74, 90, 82, 40, 78, 56, 84),
            pose(20, 54, 28, 60, 28, 72, 28, 86, 29, 72, 29, 86, 54, 66, 40, 78, 56, 84, 72, 74, 90, 82)
        )
    )

    val elevacao = Exercise(
        "elevacao", "Elevação de pernas", Kind.REPS, 8, 3.0f, 1, false,
        "Deitado de barriga para cima, mãos ao lado do corpo. Suba as pernas esticadas e desça devagar sem encostar no chão.",
        listOf(
            pose(18, 85, 27, 86, 39, 88, 50, 88, 40, 88, 51, 88, 55, 86, 74, 84, 93, 81, 74, 85, 93, 82),
            pose(18, 85, 27, 86, 39, 88, 50, 88, 40, 88, 51, 88, 55, 86, 57, 67, 59, 48, 58, 67, 60, 48)
        )
    )

    val bicicleta = Exercise(
        "bicicleta", "Abdominal bicicleta", Kind.REPS, 12, 1.4f, 2, false,
        "Ombros fora do chão, mãos atrás da cabeça. Leve o cotovelo em direção ao joelho oposto, alternando. Cada lado conta 1.",
        listOf(
            pose(25, 70, 31, 77, 37, 68, 28, 66, 41, 68, 30, 67, 55, 85, 46, 68, 64, 72, 73, 80, 91, 77),
            pose(25, 70, 31, 77, 37, 68, 28, 66, 37, 70, 30, 67, 55, 85, 73, 80, 91, 77, 46, 68, 64, 72)
        )
    )

    val flexao = Exercise(
        "flexao", "Flexão", Kind.REPS, 6, 2.8f, 1, false,
        "Mãos um pouco mais abertas que os ombros, corpo reto. Desça o peito perto do chão. Se ficar pesado, apoie os joelhos.",
        listOf(
            pose(20, 52, 28, 58, 28, 72, 28, 86, 29, 72, 29, 86, 54, 66, 71, 74, 89, 82, 72, 74, 90, 82),
            pose(19, 73, 27, 77, 38, 74, 28, 86, 39, 74, 29, 86, 53, 80, 71, 83, 89, 86, 72, 83, 90, 86)
        )
    )

    val ponte = Exercise(
        "ponte", "Ponte de glúteo", Kind.REPS, 12, 2.4f, 1, false,
        "Deitado, joelhos dobrados. Suba o quadril apertando o bumbum, segure 1 segundo e desça devagar.",
        listOf(
            pose(16, 85, 25, 86, 36, 88, 46, 88, 37, 88, 47, 88, 50, 86, 64, 70, 76, 88, 65, 70, 77, 88),
            pose(16, 85, 26, 84, 36, 88, 46, 88, 37, 88, 47, 88, 50, 70, 68, 68, 76, 88, 69, 68, 77, 88)
        )
    )

    val corrida = Exercise(
        "corrida", "Corrida parada", Kind.TIME, 25, 0.4f, 2, false,
        "Corra no lugar subindo bem os joelhos, braços acompanhando. Mantenha o ritmo.",
        listOf(
            pose(50, 13, 50, 22, 44, 32, 47, 42, 57, 31, 62, 24, 50, 51, 51, 70, 50, 89, 67, 54, 62, 71),
            pose(50, 13, 50, 22, 57, 31, 62, 24, 44, 32, 47, 42, 50, 51, 67, 54, 62, 71, 51, 70, 50, 89)
        )
    )

    val all = listOf(polichinelo, agachamento, abdominal, prancha, escalador, elevacao, bicicleta, flexao, ponte, corrida)
}

class WorkSet(val exercise: Exercise, val amount: Int) {
    val seconds: Float
        get() = if (exercise.kind == Kind.TIME) amount.toFloat() else amount * exercise.tempo

    fun label(): String = if (exercise.kind == Kind.TIME) "$amount segundos" else "$amount repetições"
}

class DayPlan(val day: Int, val rest: Boolean, val title: String, val sets: List<WorkSet>, val rounds: Int) {
    /** sequência completa: rodada 1 inteira, depois rodada 2 */
    val sequence: List<WorkSet> get() = (1..rounds).flatMap { sets }

    fun minutes(): Int {
        val seq = sequence
        val total = seq.sumOf { it.seconds.toDouble() } + Program.REST * (seq.size - 1) + Program.PREP
        return (total / 60.0).roundToInt().coerceAtLeast(1)
    }
}

object Program {
    const val DAYS = 30
    const val REST = 20
    const val PREP = 10
    val restDays = setOf(7, 14, 21, 28)

    private val plans = listOf(
        "Abdômen e cardio" to listOf(Exercises.polichinelo, Exercises.abdominal, Exercises.escalador, Exercises.elevacao, Exercises.prancha),
        "Corpo todo" to listOf(Exercises.corrida, Exercises.agachamento, Exercises.flexao, Exercises.bicicleta, Exercises.prancha),
        "Pernas e abdômen" to listOf(Exercises.polichinelo, Exercises.ponte, Exercises.abdominal, Exercises.escalador, Exercises.agachamento)
    )

    fun day(day: Int, intermediate: Boolean): DayPlan {
        if (day in restDays) return DayPlan(day, true, "Descanso", emptyList(), 0)
        val trainingIndex = (1 until day).count { it !in restDays }
        val (title, list) = plans[trainingIndex % plans.size]
        val factor = (1f + 0.7f * (day - 1) / (DAYS - 1)) * (if (intermediate) 1.5f else 1f)
        val sets = list.map { ex ->
            val raw = ex.base * factor
            val amount = if (ex.kind == Kind.TIME) (((raw / 5f).roundToInt() * 5).coerceIn(15, 60)) else raw.roundToInt()
            WorkSet(ex, amount)
        }
        return DayPlan(day, false, if (day == DAYS) "Desafio final! $title" else title, sets, 2)
    }
}
