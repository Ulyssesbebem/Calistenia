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
    val poses: List<Pose>,
    /** objetos parados no cenário (banco, apoio): linhas x1, y1, x2, y2 */
    val props: List<FloatArray> = emptyList(),
    /** ponta do pé fixa no chão (x, y), para movimentos em que o calcanhar sobe */
    val toe: FloatArray? = null,
    /** de lado, virado para a esquerda ou de barriga para baixo */
    val facesLeft: Boolean = false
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
        ),
        facesLeft = true
    )

    val escalador = Exercise(
        "escalador", "Escalador", Kind.TIME, 20, 0.45f, 2, false,
        "Em posição de flexão, traga um joelho de cada vez em direção ao peito, rápido, sem levantar o quadril.",
        listOf(
            pose(20, 54, 28, 60, 28, 72, 28, 86, 29, 72, 29, 86, 54, 66, 72, 74, 90, 82, 40, 78, 56, 84),
            pose(20, 54, 28, 60, 28, 72, 28, 86, 29, 72, 29, 86, 54, 66, 40, 78, 56, 84, 72, 74, 90, 82)
        ),
        facesLeft = true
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
        ),
        facesLeft = true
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

    // ---------------- em pé, sem salto e sem deitar ----------------

    val joelhoGuarda = Exercise(
        "joelho_guarda", "Joelho alto em guarda", Kind.REPS, 16, 1.6f, 2, false,
        "Punhos fechados na frente do rosto. Suba um joelho até a altura do quadril e leve os cotovelos na direção dele, apertando a barriga e soltando o ar. Desça devagar e troque a perna. Cada perna conta 1.",
        listOf(
            pose(50, 14, 50, 23, 56, 35, 62, 23, 58, 34, 65, 23, 50, 52, 50, 71, 50, 90, 51, 71, 51, 90),
            pose(57, 17, 54, 25, 60, 37, 66, 25, 62, 36, 69, 25, 49, 52, 50, 71, 50, 90, 66, 43, 68, 62),
            pose(50, 14, 50, 23, 56, 35, 62, 23, 58, 34, 65, 23, 50, 52, 50, 71, 50, 90, 51, 71, 51, 90),
            pose(57, 17, 54, 25, 60, 37, 66, 25, 62, 36, 69, 25, 49, 52, 66, 43, 68, 62, 51, 71, 51, 90)
        )
    )

    val socos = Exercise(
        "socos", "Socos alternados", Kind.TIME, 25, 0.7f, 2, false,
        "Um pé na frente do outro, joelhos soltos. Soque para a frente na altura do ombro, um braço de cada vez, e volte a mão para o rosto. Barriga firme, sem travar o cotovelo. Na segunda rodada, troque o pé da frente.",
        listOf(
            pose(51, 15, 50, 24, 63, 25, 76, 25, 57, 35, 63, 24, 48, 53, 41, 71, 36, 89, 58, 69, 58, 89),
            pose(51, 15, 50, 24, 56, 35, 62, 24, 63, 25, 76, 25, 48, 53, 41, 71, 36, 89, 58, 69, 58, 89)
        )
    )

    val cruzadoEmPe = Exercise(
        "cruzado_em_pe", "Abdominal cruzado em pé", Kind.REPS, 16, 1.7f, 2, true,
        "Mãos ao lado da cabeça. Suba um joelho e gire o tronco, levando o cotovelo oposto na direção dele. Não puxe o pescoço. Cada lado conta 1.",
        listOf(
            pose(50, 14, 50, 23, 38, 18, 44, 10, 62, 18, 56, 10, 50, 52, 47, 71, 46, 90, 53, 71, 54, 90),
            pose(46, 19, 48, 27, 42, 39, 39, 26, 60, 21, 53, 13, 50, 52, 47, 71, 46, 90, 38, 46, 44, 64),
            pose(50, 14, 50, 23, 38, 18, 44, 10, 62, 18, 56, 10, 50, 52, 47, 71, 46, 90, 53, 71, 54, 90),
            pose(54, 19, 52, 27, 40, 21, 47, 13, 58, 39, 61, 26, 50, 52, 62, 46, 56, 64, 53, 71, 54, 90)
        )
    )

    val lateralEmPe = Exercise(
        "lateral_em_pe", "Abdominal lateral em pé", Kind.REPS, 16, 1.7f, 2, true,
        "Mãos ao lado da cabeça. Abra o joelho para o lado e incline o tronco, encostando o cotovelo do mesmo lado nele. Aperte a lateral da barriga. Cada lado conta 1.",
        listOf(
            pose(50, 14, 50, 23, 38, 18, 44, 10, 62, 18, 56, 10, 50, 52, 47, 71, 46, 90, 53, 71, 54, 90),
            pose(60, 17, 55, 25, 46, 15, 54, 10, 66, 35, 67, 22, 50, 52, 47, 71, 46, 90, 67, 45, 65, 63),
            pose(50, 14, 50, 23, 38, 18, 44, 10, 62, 18, 56, 10, 50, 52, 47, 71, 46, 90, 53, 71, 54, 90),
            pose(40, 17, 45, 25, 34, 35, 33, 22, 54, 15, 46, 10, 50, 52, 33, 45, 35, 63, 53, 71, 54, 90)
        )
    )

    val puxada = Exercise(
        "puxada", "Puxada com joelho", Kind.REPS, 16, 1.6f, 2, false,
        "Braços esticados para cima. Puxe as mãos para baixo enquanto sobe um joelho, como se quebrasse um cabo de vassoura na coxa. Volte e troque a perna. Cada perna conta 1.",
        listOf(
            pose(50, 14, 50, 23, 56, 12, 61, 2, 57, 12, 62, 2, 50, 52, 50, 71, 50, 90, 51, 71, 51, 90),
            pose(56, 17, 53, 25, 55, 38, 68, 39, 56, 38, 69, 39, 49, 52, 50, 71, 50, 90, 66, 43, 68, 62),
            pose(50, 14, 50, 23, 56, 12, 61, 2, 57, 12, 62, 2, 50, 52, 50, 71, 50, 90, 51, 71, 51, 90),
            pose(56, 17, 53, 25, 55, 38, 68, 39, 56, 38, 69, 39, 49, 52, 66, 43, 68, 62, 51, 71, 51, 90)
        )
    )

    val chute = Exercise(
        "chute", "Chute frontal", Kind.REPS, 10, 2.4f, 2, false,
        "Em guarda, suba o joelho e estique a perna para a frente, sem dar tranco. Chute só até a altura que conseguir com o tronco firme. Se desequilibrar, apoie uma mão na parede. Cada perna conta 1.",
        listOf(
            pose(50, 14, 50, 23, 56, 35, 62, 23, 58, 34, 65, 23, 50, 52, 50, 71, 50, 90, 51, 71, 51, 90),
            pose(50, 14, 49, 23, 55, 35, 61, 23, 57, 34, 64, 23, 49, 52, 50, 71, 50, 90, 66, 43, 68, 62),
            pose(45, 15, 46, 24, 52, 36, 58, 24, 54, 35, 61, 24, 50, 52, 50, 71, 50, 90, 68, 46, 86, 40),
            pose(50, 14, 50, 23, 56, 35, 62, 23, 58, 34, 65, 23, 50, 52, 50, 71, 50, 90, 51, 71, 51, 90),
            pose(50, 14, 49, 23, 55, 35, 61, 23, 57, 34, 64, 23, 49, 52, 66, 43, 68, 62, 51, 71, 51, 90),
            pose(45, 15, 46, 24, 52, 36, 58, 24, 54, 35, 61, 24, 50, 52, 68, 46, 86, 40, 51, 71, 51, 90)
        )
    )

    val passoLateral = Exercise(
        "passo_lateral", "Polichinelo sem salto", Kind.TIME, 25, 1.1f, 2, true,
        "Dê um passo para o lado subindo os braços, volte e troque o lado. Sem pular, num ritmo constante.",
        listOf(
            pose(50, 14, 50, 23, 43, 34, 41, 46, 57, 34, 59, 46, 50, 52, 47, 71, 46, 90, 53, 71, 54, 90),
            pose(51, 15, 51, 24, 42, 14, 37, 3, 60, 14, 65, 3, 51, 53, 48, 72, 46, 90, 59, 71, 67, 89),
            pose(50, 14, 50, 23, 43, 34, 41, 46, 57, 34, 59, 46, 50, 52, 47, 71, 46, 90, 53, 71, 54, 90),
            pose(49, 15, 49, 24, 40, 14, 35, 3, 58, 14, 63, 3, 49, 53, 41, 71, 33, 89, 52, 72, 54, 90)
        )
    )

    val bomDia = Exercise(
        "bom_dia", "Bom dia", Kind.REPS, 12, 2.6f, 1, false,
        "Mãos ao lado da cabeça, joelhos levemente dobrados. Empurre o quadril para trás e incline o tronco com as costas retas, até sentir puxar atrás da coxa. Volte apertando o bumbum. Não arredonde a coluna.",
        listOf(
            pose(50, 14, 50, 23, 59, 17, 48, 11, 60, 18, 49, 12, 50, 52, 50, 71, 50, 90, 51, 71, 51, 90),
            pose(77, 38, 68, 42, 79, 48, 78, 35, 80, 49, 79, 36, 41, 53, 48, 71, 50, 90, 49, 71, 51, 90)
        )
    )

    // ---------------- futebol ----------------

    val nordico = Exercise(
        "nordico", "Nórdico", Kind.REPS, 3, 6.0f, 1, false,
        "Ajoelhe em algo macio, com alguém segurando seus tornozelos ou os pés presos num móvel firme. Desça o tronco para a frente bem devagar, corpo reto do joelho à cabeça. Quando não aguentar mais, apoie as mãos no chão e empurre para voltar.",
        listOf(
            pose(60, 30, 60, 39, 55, 50, 49, 43, 56, 51, 50, 44, 60, 68, 60, 87, 79, 86, 61, 87, 80, 86),
            pose(16, 50, 23, 56, 23, 68, 15, 66, 24, 69, 16, 67, 45, 75, 60, 87, 79, 86, 61, 87, 80, 86)
        ),
        props = listOf(floatArrayOf(74f, 82f, 88f, 82f), floatArrayOf(88f, 82f, 88f, 92f)),
        facesLeft = true
    )

    private const val COPENHAGUE_TIP =
        "Prancha de lado, com a perna de cima apoiada num banco ou sofá. Suba o quadril e segure o corpo reto, apertando a perna de cima contra o banco. No começo apoie o joelho no banco, que é mais leve; depois passe para o pé."
    private val copenhaguePoses = listOf(
        pose(20, 62, 28, 67, 28, 86, 40, 87, 40, 62, 50, 69, 54, 71, 70, 82, 86, 87, 73, 69, 90, 68),
        pose(20, 60, 28, 65, 28, 86, 40, 87, 40, 60, 50, 66, 54, 68, 70, 80, 86, 86, 73, 68, 90, 67)
    )
    private val banco = listOf(
        floatArrayOf(68f, 73f, 95f, 73f), floatArrayOf(71f, 73f, 71f, 92f), floatArrayOf(92f, 73f, 92f, 92f)
    )

    val copenhagueDir = Exercise(
        "copenhague_dir", "Copenhague, perna direita", Kind.TIME, 15, 3.0f, 1, true,
        "Perna direita em cima. $COPENHAGUE_TIP", copenhaguePoses, props = banco
    )
    val copenhagueEsq = Exercise(
        "copenhague_esq", "Copenhague, perna esquerda", Kind.TIME, 15, 3.0f, 1, true,
        "Perna esquerda em cima. $COPENHAGUE_TIP", copenhaguePoses, props = banco
    )

    val afundo = Exercise(
        "afundo", "Afundo alternado", Kind.REPS, 8, 2.8f, 2, false,
        "Dê um passo à frente e desça até o joelho de trás quase tocar o chão, tronco reto. Volte e troque a perna. Cada perna conta 1.",
        listOf(
            pose(50, 14, 50, 23, 49, 37, 49, 50, 51, 37, 51, 50, 50, 52, 50, 71, 50, 90, 51, 71, 51, 90),
            pose(50, 29, 50, 38, 49, 52, 49, 65, 51, 52, 51, 65, 50, 67, 44, 85, 29, 88, 69, 71, 70, 90),
            pose(50, 14, 50, 23, 49, 37, 49, 50, 51, 37, 51, 50, 50, 52, 50, 71, 50, 90, 51, 71, 51, 90),
            pose(50, 29, 50, 38, 49, 52, 49, 65, 51, 52, 51, 65, 50, 67, 69, 71, 70, 90, 44, 85, 29, 88)
        )
    )

    val panturrilha = Exercise(
        "panturrilha", "Panturrilha", Kind.REPS, 15, 2.0f, 1, false,
        "Em pé, perto de uma parede para se equilibrar. Suba na ponta dos pés o máximo que der e desça devagar.",
        listOf(
            pose(47, 13, 47, 22, 46, 36, 46, 49, 48, 36, 48, 49, 47, 50, 47, 69, 46, 88, 47, 69, 46, 88),
            pose(51, 4, 51, 13, 50, 27, 50, 40, 52, 27, 52, 40, 51, 41, 51, 60, 50, 79, 51, 60, 50, 79)
        ),
        toe = floatArrayOf(56f, 90f)
    )

    val trote = Exercise(
        "trote", "Trote leve", Kind.TIME, 120, 0.5f, 2, false,
        "Corra bem leve para esquentar, sem pressa. Não pule esta parte: músculo frio estira fácil.",
        corrida.poses
    )

    private val sprintPoses = listOf(
        pose(61, 15, 57, 24, 65, 34, 72, 25, 47, 32, 44, 43, 47, 51, 42, 69, 27, 82, 64, 57, 60, 75),
        pose(61, 15, 57, 24, 47, 32, 44, 43, 65, 34, 72, 25, 47, 51, 64, 57, 60, 75, 42, 69, 27, 82)
    )

    val progressivo = Exercise(
        "progressivo", "Tiro a 70%", Kind.TIME, 5, 0.32f, 2, false,
        "Corra uns 20 metros acelerando aos poucos, sem dar tudo. Serve para preparar o posterior da coxa.",
        sprintPoses
    )

    val tiro = Exercise(
        "tiro", "Tiro de velocidade", Kind.TIME, 4, 0.25f, 2, false,
        "Arranque com tudo por 10 a 20 metros e freie aos poucos, nunca de uma vez. Volte andando no descanso. Sentiu fisgada, pare o treino.",
        sprintPoses
    )

    val all = listOf(
        polichinelo, agachamento, abdominal, prancha, escalador, elevacao, bicicleta, flexao, ponte, corrida,
        joelhoGuarda, socos, cruzadoEmPe, lateralEmPe, puxada, chute, passoLateral, bomDia,
        nordico, copenhagueDir, copenhagueEsq, afundo, panturrilha, trote, progressivo, tiro
    )
}

class WorkSet(
    val exercise: Exercise,
    val amount: Int,
    /** segundos de descanso depois desta série */
    val rest: Int = Program.REST
) {
    val seconds: Float
        get() = if (exercise.kind == Kind.TIME) amount.toFloat() else amount * exercise.tempo

    fun label(): String = if (exercise.kind == Kind.TIME) "$amount segundos" else "$amount repetições"
}

class DayPlan(
    val day: Int,
    val rest: Boolean,
    val title: String,
    val sets: List<WorkSet>,
    val rounds: Int,
    /** treino avulso de futebol; null = dia do desafio */
    val football: Football? = null
) {
    /** sequência completa: rodada 1 inteira, depois rodada 2 */
    val sequence: List<WorkSet> get() = (1..rounds).flatMap { sets }

    fun minutes(): Int {
        val seq = sequence
        val total = seq.sumOf { it.seconds.toDouble() } + seq.dropLast(1).sumOf { it.rest } + Program.PREP
        return (total / 60.0).roundToInt().coerceAtLeast(1)
    }
}

object Program {
    const val DAYS = 30
    const val REST = 20
    const val PREP = 10
    val restDays = setOf(7, 14, 21, 28)

    /** tudo em pé, sem salto e sem deitar */
    private val standingPlans = listOf(
        "Abdômen em pé" to listOf(Exercises.passoLateral, Exercises.joelhoGuarda, Exercises.cruzadoEmPe, Exercises.socos, Exercises.lateralEmPe),
        "Corpo todo em pé" to listOf(Exercises.puxada, Exercises.agachamento, Exercises.socos, Exercises.chute, Exercises.bomDia),
        "Pernas e abdômen em pé" to listOf(Exercises.passoLateral, Exercises.afundo, Exercises.joelhoGuarda, Exercises.agachamento, Exercises.cruzadoEmPe)
    )

    private val classicPlans = listOf(
        "Abdômen e cardio" to listOf(Exercises.polichinelo, Exercises.abdominal, Exercises.escalador, Exercises.elevacao, Exercises.prancha),
        "Corpo todo" to listOf(Exercises.corrida, Exercises.agachamento, Exercises.flexao, Exercises.bicicleta, Exercises.prancha),
        "Pernas e abdômen" to listOf(Exercises.polichinelo, Exercises.ponte, Exercises.abdominal, Exercises.escalador, Exercises.agachamento)
    )

    fun day(day: Int, intermediate: Boolean, standing: Boolean): DayPlan {
        val plans = if (standing) standingPlans else classicPlans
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

/** Treinos avulsos de futebol. Não contam como dia do desafio. */
enum class Football(val key: String, val title: String, val about: String) {
    SHIELD(
        "futebol_blindagem", "Blindagem",
        "Fortalece posterior, virilha e perna para parar de se machucar. Faça 2 vezes por semana, com pelo menos 2 dias entre um e outro. Você vai precisar de um banco ou sofá e de um apoio para os pés."
    ),
    SPEED(
        "futebol_velocidade", "Velocidade",
        "Tiros curtos para recuperar a arrancada. Faça na quadra ou no campo, com o celular no volume alto, no máximo 2 vezes por semana e nunca na véspera da pelada."
    );

    fun plan(intermediate: Boolean): DayPlan {
        fun pick(beginner: Int, inter: Int) = if (intermediate) inter else beginner
        return when (this) {
            SHIELD -> DayPlan(0, false, title, listOf(
                WorkSet(Exercises.corrida, 30),
                WorkSet(Exercises.ponte, pick(12, 15)),
                WorkSet(Exercises.nordico, pick(3, 5), 40),
                WorkSet(Exercises.copenhagueDir, pick(15, 25)),
                WorkSet(Exercises.copenhagueEsq, pick(15, 25)),
                WorkSet(Exercises.afundo, pick(8, 12)),
                WorkSet(Exercises.panturrilha, pick(15, 20))
            ), 2, this)
            SPEED -> DayPlan(0, false, title,
                listOf(
                    WorkSet(Exercises.trote, 120),
                    WorkSet(Exercises.afundo, 8),
                    WorkSet(Exercises.corrida, 20, 30)
                ) + List(2) { WorkSet(Exercises.progressivo, 5, 60) } +
                    List(pick(6, 8)) { WorkSet(Exercises.tiro, 4, 120) },
                1, this)
        }
    }

    companion object {
        /** treinos de blindagem recomendados antes de começar os tiros (4 semanas) */
        const val SHIELD_BEFORE_SPEED = 8
        /** dias entre dois treinos iguais */
        const val GAP_DAYS = 2L
    }
}
