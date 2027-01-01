package com.ulysses.calistenia

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.time.LocalDate
import java.util.Locale
import kotlin.math.ceil

class MainActivity : Activity(), TextToSpeech.OnInitListener {

    private enum class Screen { HOME, DAY, WORKOUT, DONE }

    private lateinit var prefs: SharedPreferences
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private val ui = Handler(Looper.getMainLooper())
    private var screen = Screen.HOME

    companion object {
        private val BG = 0xFF0F1115.toInt()
        private val PANEL = 0xFF1C1F27.toInt()
        private val BTN = 0xFF282C37.toInt()
        private val ORANGE = 0xFFFF6A3D.toInt()
        private val GREEN = 0xFF2ECC71.toInt()
        private val BLUE = 0xFF3D7BFF.toInt()
        private val MUTED = 0xFF9AA0AE.toInt()
        private const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
        private const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT
    }

    // ---------------- dados salvos ----------------

    private val intermediate get() = prefs.getBoolean("intermediate", false)

    /** true = exercícios em pé; false = desafio clássico, com exercícios no chão */
    private val standing get() = prefs.getBoolean("standing", true)

    private fun doneDays(): Set<Int> =
        prefs.getStringSet("done", emptySet())!!.mapNotNull { it.toIntOrNull() }.toSet()

    private fun nextDay(): Int = (1..Program.DAYS).firstOrNull { it !in doneDays() } ?: Program.DAYS

    private fun markDone(day: Int) {
        val set = HashSet(prefs.getStringSet("done", emptySet())!!)
        set.add(day.toString())
        val dates = HashSet(prefs.getStringSet("dates", emptySet())!!)
        dates.add(LocalDate.now().toString())
        prefs.edit().putStringSet("done", set).putStringSet("dates", dates).apply()
    }

    private fun streak(): Int {
        val dates = prefs.getStringSet("dates", emptySet())!!
        var d = LocalDate.now()
        if (d.toString() !in dates) d = d.minusDays(1)
        var n = 0
        while (d.toString() in dates) { n++; d = d.minusDays(1) }
        return n
    }

    /** datas em que fez cada treino de futebol (uma por dia) */
    private fun footballDates(f: Football): Set<String> = prefs.getStringSet(f.key, emptySet())!!

    private fun markFootball(f: Football) {
        val dates = HashSet(footballDates(f))
        dates.add(LocalDate.now().toString())
        prefs.edit().putStringSet(f.key, dates).apply()
    }

    private fun trainedToday() = LocalDate.now().toString() in prefs.getStringSet("dates", emptySet())!!

    // ---------------- ciclo de vida ----------------

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = getSharedPreferences("app", Context.MODE_PRIVATE)
        window.statusBarColor = BG
        window.navigationBarColor = BG
        tts = TextToSpeech(this, this)
        showHome()
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val r = tts?.setLanguage(Locale("pt", "BR")) ?: -2
            ttsReady = r >= 0
            tts?.setSpeechRate(1.05f)
        }
    }

    override fun onPause() {
        super.onPause()
        if (screen == Screen.WORKOUT && !paused) togglePause()
    }

    override fun onDestroy() {
        super.onDestroy()
        ui.removeCallbacksAndMessages(null)
        tts?.shutdown()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        when (screen) {
            Screen.HOME -> super.onBackPressed()
            Screen.WORKOUT -> confirmExit()
            else -> showHome()
        }
    }

    private fun say(text: String, queue: Boolean = false) {
        if (ttsReady) tts?.speak(text, if (queue) TextToSpeech.QUEUE_ADD else TextToSpeech.QUEUE_FLUSH, null, "v")
    }

    // ---------------- início: calendário ----------------

    private fun showHome() {
        screen = Screen.HOME
        stopWorkout()
        val done = doneDays()
        val next = nextDay()
        val root = column()

        root.addView(TextView(this).apply {
            text = "Desafio 30 dias"
            setTextColor(Color.WHITE); textSize = 28f; typeface = Typeface.DEFAULT_BOLD
        })
        root.addView(TextView(this).apply {
            text = "10 minutos por dia · foco na barriga"
            setTextColor(MUTED); textSize = 15f
        })

        val stats = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        stats.addView(statCard("✅ ${done.size}/30", "dias concluídos"), LinearLayout.LayoutParams(0, WRAP, 1f))
        stats.addView(statCard("🔥 ${streak()}", "dias seguidos"),
            LinearLayout.LayoutParams(0, WRAP, 1f).apply { leftMargin = dp(10) })
        add(root, stats, 16)

        // nível
        val levelRow = row(42,
            toggleButton("Iniciante", !intermediate) { setLevel(false) },
            toggleButton("Intermediário", intermediate) { setLevel(true) }
        )
        add(root, levelRow, 14)

        // tipo de treino
        add(root, row(42,
            toggleButton("Em pé", standing) { setStanding(true) },
            toggleButton("Clássico, com chão", !standing) { setStanding(false) }
        ), 8)

        val allDone = done.size >= Program.DAYS
        val plan = Program.day(next, intermediate, standing)
        val label = when {
            allDone -> "🏆 Desafio completo! Refazer o dia 30"
            plan.rest -> "😴  Dia $next: descanso"
            else -> "▶  Treino do dia $next  (≈${plan.minutes()} min)"
        }
        add(root, bigButton(label, ORANGE) { showDay(next) }, 16)
        if (trainedToday() && !allDone) {
            root.addView(hint("Você já treinou hoje. Se quiser, pode adiantar o próximo dia."))
        }

        root.addView(section("Futebol"))
        for (f in Football.values()) add(root, footballCard(f), 8)
        root.addView(hint("Treinos à parte: não marcam dia no desafio."))

        root.addView(section("Calendário"))
        val grid = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        for (r in 0 until 6) {
            val cells = (1..5).map { c -> dayCell(r * 5 + c, done, next) }
            grid.addView(row(62, *cells.toTypedArray()),
                LinearLayout.LayoutParams(MATCH, WRAP).apply { if (r > 0) topMargin = dp(8) })
        }
        add(root, grid, 8)

        root.addView(section("Dica"))
        root.addView(TextView(this).apply {
            text = "Abdominal sozinho não tira gordura só da barriga. O que funciona é treino todo dia + alimentação mais leve + dormir bem. A barriga é uma das últimas a sair, então não desanima!"
            setTextColor(MUTED); textSize = 14f
            setPadding(0, dp(6), 0, 0)
        })
        add(root, bigButton("Zerar o desafio", BTN) { confirmReset() }, 22)
        setScreen(root)
    }

    private fun setLevel(inter: Boolean) {
        prefs.edit().putBoolean("intermediate", inter).apply()
        showHome()
    }

    private fun setStanding(on: Boolean) {
        prefs.edit().putBoolean("standing", on).apply()
        showHome()
    }

    private fun confirmReset() {
        AlertDialog.Builder(this)
            .setTitle("Zerar o desafio?")
            .setMessage("Os dias marcados vão ser apagados e você volta para o dia 1.")
            .setPositiveButton("Zerar") { _, _ ->
                prefs.edit().remove("done").apply()
                showHome()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun dayCell(day: Int, done: Set<Int>, next: Int): View {
        val isDone = day in done
        val isRest = day in Program.restDays
        val isNext = day == next && !isDone
        val color = when {
            isDone -> GREEN
            isNext -> ORANGE
            else -> PANEL
        }
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = pressable(color)
            isClickable = true
            addView(TextView(context).apply {
                text = "$day"
                setTextColor(if (isDone || isNext) Color.WHITE else MUTED)
                textSize = 17f; typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER
            })
            addView(TextView(context).apply {
                text = when {
                    isDone -> "✓"
                    isRest -> "😴"
                    day == Program.DAYS -> "🏆"
                    else -> ""
                }
                setTextColor(Color.WHITE); textSize = 12f; gravity = Gravity.CENTER
            })
            setOnClickListener {
                it.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                if (isDone || day <= next) showDay(day)
                else toast("Complete o dia $next primeiro 💪")
            }
        }
    }

    // ---------------- futebol ----------------

    private fun footballCard(f: Football): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = pressable(PANEL)
        setPadding(dp(16), dp(14), dp(16), dp(14))
        isClickable = true
        val n = footballDates(f).size
        addView(TextView(context).apply {
            text = (if (f == Football.SHIELD) "🛡  " else "⚡  ") + f.title
            setTextColor(Color.WHITE); textSize = 18f; typeface = Typeface.DEFAULT_BOLD
        })
        addView(TextView(context).apply {
            text = (if (f == Football.SHIELD) "Posterior e virilha" else "Tiros curtos, no campo") +
                " · ≈${f.plan(intermediate).minutes()} min · " + (if (n == 1) "1 treino feito" else "$n treinos feitos")
            setTextColor(MUTED); textSize = 14f
        })
        setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            showPlan(f.plan(intermediate))
        }
    }

    /** Avisos antes de começar: pouco descanso ou tiros sem ter fortalecido. */
    private fun startFootball(p: DayPlan, f: Football) {
        val warnings = mutableListOf<String>()
        val shield = footballDates(Football.SHIELD).size
        if (f == Football.SPEED && shield < Football.SHIELD_BEFORE_SPEED) {
            warnings += "Você fez $shield de ${Football.SHIELD_BEFORE_SPEED} treinos de Blindagem. Dar tiro antes de fortalecer aumenta o risco de estirar de novo."
        }
        val last = footballDates(f).maxOrNull()
        if (last != null && LocalDate.parse(last).plusDays(Football.GAP_DAYS).isAfter(LocalDate.now())) {
            warnings += "Seu último treino de ${f.title} foi há menos de ${Football.GAP_DAYS} dias. O músculo precisa desse descanso."
        }
        if (warnings.isEmpty()) { startWorkout(p); return }
        AlertDialog.Builder(this)
            .setTitle("Melhor esperar um pouco")
            .setMessage(warnings.joinToString("\n\n"))
            .setPositiveButton("Voltar", null)
            .setNegativeButton("Treinar mesmo assim") { _, _ -> startWorkout(p) }
            .show()
    }

    // ---------------- detalhes do dia ----------------

    private fun showDay(day: Int) = showPlan(Program.day(day, intermediate, standing))

    private fun showPlan(plan: DayPlan) {
        screen = Screen.DAY
        val day = plan.day
        val root = column()
        root.addView(topBar(if (plan.football != null) "Futebol" else "Dia $day") { showHome() })

        if (plan.rest) {
            root.addView(TextView(this).apply {
                text = "😴"; textSize = 64f; gravity = Gravity.CENTER
                setPadding(0, dp(30), 0, 0)
            })
            root.addView(TextView(this).apply {
                text = "Dia de descanso"
                setTextColor(Color.WHITE); textSize = 24f; typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER
            })
            root.addView(TextView(this).apply {
                text = "O músculo cresce e o corpo se recupera no descanso. Se quiser se mexer, faça uma caminhada leve de 20 minutos e beba bastante água."
                setTextColor(MUTED); textSize = 16f; gravity = Gravity.CENTER
                setPadding(dp(10), dp(10), dp(10), 0)
            })
            add(root, bigButton(if (day in doneDays()) "✓ Feito" else "Marcar descanso como feito ✓", GREEN) {
                markDone(day)
                toast("Descanso registrado 👍")
                showHome()
            }, 28)
            setScreen(root)
            return
        }

        root.addView(TextView(this).apply {
            text = plan.title
            setTextColor(Color.WHITE); textSize = 22f; typeface = Typeface.DEFAULT_BOLD
            setPadding(0, dp(10), 0, 0)
        })
        root.addView(TextView(this).apply {
            text = if (plan.football == null) "≈ ${plan.minutes()} min · ${plan.rounds} rodadas · ${Program.REST}s de descanso entre exercícios"
                else "≈ ${plan.minutes()} min · " + (if (plan.rounds == 1) "1 rodada" else "${plan.rounds} rodadas")
            setTextColor(MUTED); textSize = 14f
        })
        plan.football?.let {
            root.addView(hint(it.about))
            root.addView(hint("⚠ Dor na coluna, fisgada ou dor forte: pare. Com lesão recente, passe num fisioterapeuta antes de começar."))
        }
        root.addView(hint("Toque num exercício para ver como faz."))

        // séries iguais (os tiros) aparecem numa linha só
        for (s in plan.sets.distinctBy { it.exercise.id }) {
            val times = plan.sets.count { it.exercise.id == s.exercise.id }
            val line = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = pressable(PANEL)
                setPadding(dp(8), dp(8), dp(14), dp(8))
                isClickable = true
                setOnClickListener { showHowTo(s.exercise) }
            }
            line.addView(FigureView(this).apply { exercise = s.exercise },
                LinearLayout.LayoutParams(dp(76), dp(76)))
            val texts = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(12), 0, 0, 0)
            }
            texts.addView(TextView(this).apply {
                text = s.exercise.name; setTextColor(Color.WHITE); textSize = 18f; typeface = Typeface.DEFAULT_BOLD
            })
            texts.addView(TextView(this).apply {
                text = if (times > 1) "$times × ${s.label()} · ${s.rest}s de descanso" else s.label()
                setTextColor(ORANGE); textSize = 15f
            })
            line.addView(texts, LinearLayout.LayoutParams(0, WRAP, 1f))
            line.addView(TextView(this).apply { text = "ⓘ"; setTextColor(MUTED); textSize = 20f })
            add(root, line, 10)
        }

        add(root, bigButton("▶  Começar treino", ORANGE) {
            val f = plan.football
            if (f != null) startFootball(plan, f) else startWorkout(plan)
        }, 22)
        setScreen(root)
    }

    private fun showHowTo(ex: Exercise) {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(10), dp(20), 0)
        }
        box.addView(FigureView(this).apply {
            exercise = ex
        }, LinearLayout.LayoutParams(MATCH, dp(240)))
        box.addView(TextView(this).apply {
            text = ex.tip; textSize = 16f
            setPadding(0, dp(10), 0, 0)
        })
        AlertDialog.Builder(this)
            .setTitle(ex.name)
            .setView(box)
            .setPositiveButton("Entendi", null)
            .show()
        say(ex.tip)
    }

    // ---------------- treino ----------------

    private var plan: DayPlan? = null
    private var seq: List<WorkSet> = emptyList()
    private var step = 0
    private var resting = true
    private var phaseDuration = 0f
    private var phaseElapsed = 0f
    private var lastTick = 0L
    private var paused = false
    private var lastSpoken = -1

    private lateinit var figure: FigureView
    private lateinit var stepLabel: TextView
    private lateinit var nameLabel: TextView
    private lateinit var bigNumber: TextView
    private lateinit var subLabel: TextView
    private lateinit var barFill: View
    private lateinit var barEmpty: View
    private lateinit var pauseBtn: TextView

    private val ticker = object : Runnable {
        override fun run() {
            val now = SystemClock.elapsedRealtime()
            if (!paused) {
                phaseElapsed += (now - lastTick) / 1000f
                update()
            }
            lastTick = now
            if (screen == Screen.WORKOUT) ui.postDelayed(this, 50)
        }
    }

    private fun startWorkout(p: DayPlan) {
        plan = p
        seq = p.sequence
        step = 0
        screen = Screen.WORKOUT
        paused = false
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        buildWorkoutUi()
        beginRest(Program.PREP.toFloat(), first = true)
        lastTick = SystemClock.elapsedRealtime()
        ui.removeCallbacks(ticker)
        ui.post(ticker)
    }

    private fun stopWorkout() {
        ui.removeCallbacks(ticker)
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        tts?.stop()
    }

    private fun buildWorkoutUi() {
        val root = column()
        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        top.addView(button("✕", BTN, 16f) { confirmExit() }, LinearLayout.LayoutParams(dp(44), dp(40)))
        stepLabel = TextView(this).apply {
            setTextColor(MUTED); textSize = 14f; gravity = Gravity.END
        }
        top.addView(stepLabel, LinearLayout.LayoutParams(0, WRAP, 1f))
        root.addView(top)

        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            background = rounded(BTN, 3)
        }
        barFill = View(this).apply { background = rounded(ORANGE, 3) }
        barEmpty = View(this)
        bar.addView(barFill, LinearLayout.LayoutParams(0, MATCH, 0f))
        bar.addView(barEmpty, LinearLayout.LayoutParams(0, MATCH, 1f))
        root.addView(bar, LinearLayout.LayoutParams(MATCH, dp(6)).apply { topMargin = dp(12) })

        figure = FigureView(this)
        root.addView(figure, LinearLayout.LayoutParams(MATCH, dp(300)).apply { topMargin = dp(10) })

        nameLabel = TextView(this).apply {
            setTextColor(Color.WHITE); textSize = 26f; typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER
        }
        root.addView(nameLabel)
        bigNumber = TextView(this).apply {
            setTextColor(ORANGE); textSize = 64f; typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER
        }
        root.addView(bigNumber)
        subLabel = TextView(this).apply {
            setTextColor(MUTED); textSize = 15f; gravity = Gravity.CENTER
            setPadding(dp(10), 0, dp(10), 0)
        }
        root.addView(subLabel)

        pauseBtn = button("⏸ Pausar", BTN, 16f) { togglePause() }
        add(root, row(56,
            pauseBtn,
            button("⏭ Pular", BTN, 16f) { skip() }
        ), 20)
        setScreen(root)
    }

    private fun current(): WorkSet = seq[step]

    private fun beginRest(seconds: Float, first: Boolean = false) {
        resting = true
        phaseDuration = seconds
        phaseElapsed = 0f
        lastSpoken = -1
        val s = current()
        figure.timeSource = null
        figure.exercise = s.exercise
        nameLabel.text = s.exercise.name
        val round = step / (plan?.sets?.size ?: 1) + 1
        val intro = if (first) "Prepare-se. " else "Descanse. Próximo: "
        if (step % (plan?.sets?.size ?: 1) == 0 && !first) {
            say("Rodada $round. ${s.exercise.name}, ${s.label()}.", queue = true)
        } else {
            say("$intro${s.exercise.name}, ${s.label()}.", queue = !first)
        }
        subLabel.text = (if (first) "Prepare-se · " else "Descanso · próximo exercício: ") + s.label()
        bigNumber.setTextColor(BLUE)
        updateLabels()
        update()
    }

    private fun beginWork() {
        resting = false
        val s = current()
        phaseDuration = s.seconds
        phaseElapsed = 0f
        lastSpoken = 0
        figure.timeSource = { phaseElapsed }
        bigNumber.setTextColor(ORANGE)
        subLabel.text = if (s.exercise.kind == Kind.REPS) "Acompanhe o boneco, eu conto pra você" else "Mantenha o ritmo até o tempo acabar"
        say("Vai!")
        updateLabels()
        update()
    }

    private fun updateLabels() {
        val per = plan?.sets?.size ?: 1
        stepLabel.text = "Rodada ${step / per + 1} de ${plan?.rounds ?: 1} · exercício ${step % per + 1} de $per"
        val doneFrac = step.toFloat() / seq.size
        (barFill.layoutParams as LinearLayout.LayoutParams).weight = doneFrac
        (barEmpty.layoutParams as LinearLayout.LayoutParams).weight = 1f - doneFrac
        barFill.requestLayout()
    }

    private fun update() {
        val left = phaseDuration - phaseElapsed
        if (resting) {
            val secs = ceil(left.toDouble()).toInt().coerceAtLeast(0)
            bigNumber.text = "${secs}s"
            if (secs in 1..3 && secs != lastSpoken) { lastSpoken = secs; say("$secs") }
            if (left <= 0f) beginWork()
            return
        }
        val s = current()
        if (s.exercise.kind == Kind.REPS) {
            val reps = (phaseElapsed / s.exercise.tempo).toInt().coerceAtMost(s.amount)
            bigNumber.text = "$reps / ${s.amount}"
            if (reps > lastSpoken) {
                lastSpoken = reps
                say(if (reps == s.amount) "$reps. Muito bem!" else "$reps")
            }
        } else {
            val secs = ceil(left.toDouble()).toInt().coerceAtLeast(0)
            bigNumber.text = "${secs}s"
            val half = (s.amount + 1) / 2
            if (secs != lastSpoken) {
                when {
                    secs == half && s.amount >= 20 -> say("Metade!")
                    secs in 1..3 -> say("$secs")
                }
                lastSpoken = secs
            }
        }
        if (left <= 0f) finishSet()
    }

    private fun finishSet() {
        if (step >= seq.size - 1) {
            finishWorkout()
        } else {
            val rest = current().rest
            step++
            beginRest(rest.toFloat())
        }
    }

    private fun skip() {
        if (resting) beginWork() else finishSet()
    }

    private fun togglePause() {
        paused = !paused
        pauseBtn.text = if (paused) "▶ Continuar" else "⏸ Pausar"
        if (paused) {
            tts?.stop()
            subLabel.text = "Pausado"
        } else {
            subLabel.text = if (resting) "Descanso" else "Vamos lá!"
        }
    }

    private fun confirmExit() {
        val wasPaused = paused
        if (!paused) togglePause()
        AlertDialog.Builder(this)
            .setTitle("Sair do treino?")
            .setMessage("O treino só fica marcado quando você termina.")
            .setPositiveButton("Sair") { _, _ -> showHome() }
            .setNegativeButton("Continuar treino") { _, _ -> if (!wasPaused) togglePause() }
            .setCancelable(false)
            .show()
    }

    private fun finishWorkout() {
        val p = plan ?: return
        val f = p.football
        if (f != null) markFootball(f) else markDone(p.day)
        stopWorkout()
        say("Treino concluído! Parabéns!", queue = true)
        screen = Screen.DONE
        val root = column()
        root.gravity = Gravity.CENTER_HORIZONTAL
        root.addView(TextView(this).apply {
            text = if (p.day == Program.DAYS) "🏆" else "🎉"
            textSize = 72f; gravity = Gravity.CENTER
            setPadding(0, dp(50), 0, 0)
        })
        root.addView(TextView(this).apply {
            text = if (f != null) "${f.title}: treino concluído!" else "Dia ${p.day} concluído!"
            setTextColor(Color.WHITE); textSize = 28f; typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER
        })
        root.addView(TextView(this).apply {
            text = if (f != null) "⚽ Dias com esse treino: ${footballDates(f).size}\nDescanse pelo menos ${Football.GAP_DAYS} dias antes de repetir."
                else "✅ ${doneDays().size} de 30 dias\n🔥 ${streak()} dia(s) seguidos"
            setTextColor(MUTED); textSize = 18f; gravity = Gravity.CENTER
            setPadding(0, dp(12), 0, 0)
        })
        add(root, bigButton(if (f != null) "Voltar ao início" else "Voltar ao calendário", ORANGE) { showHome() }, 36)
        setScreen(root)
    }

    // ---------------- componentes ----------------

    private fun topBar(title: String, onBack: () -> Unit): View = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        addView(button("←", BTN, 18f, onBack), LinearLayout.LayoutParams(dp(44), dp(40)))
        addView(TextView(context).apply {
            text = title; setTextColor(Color.WHITE); textSize = 20f; typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(12), 0, 0, 0)
        }, LinearLayout.LayoutParams(0, WRAP, 1f))
    }

    private fun statCard(big: String, small: String): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = rounded(PANEL)
        setPadding(dp(16), dp(14), dp(16), dp(14))
        addView(TextView(context).apply {
            text = big; setTextColor(Color.WHITE); textSize = 24f; typeface = Typeface.DEFAULT_BOLD
        })
        addView(TextView(context).apply { text = small; setTextColor(MUTED); textSize = 13f })
    }

    private fun toggleButton(label: String, on: Boolean, onClick: () -> Unit): TextView =
        button(label, if (on) BLUE else BTN, 15f, onClick)

    private fun column(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(18), dp(18), dp(18), dp(32))
    }

    private fun setScreen(root: View) {
        setContentView(ScrollView(this).apply {
            setBackgroundColor(BG)
            isFillViewport = true
            addView(root)
        })
    }

    private fun add(root: LinearLayout, v: View, top: Int = 10) {
        root.addView(v, LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(top) })
    }

    private fun section(title: String) = TextView(this).apply {
        text = title.uppercase()
        setTextColor(MUTED)
        textSize = 12f
        letterSpacing = 0.08f
        typeface = Typeface.DEFAULT_BOLD
        setPadding(dp(2), dp(24), 0, 0)
    }

    private fun hint(t: String) = TextView(this).apply {
        text = t
        setTextColor(MUTED)
        textSize = 13f
        setPadding(dp(2), dp(8), 0, 0)
    }

    private fun button(label: String, color: Int, size: Float, onClick: () -> Unit): TextView =
        TextView(this).apply {
            text = label
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            textSize = size
            background = pressable(color)
            isClickable = true
            setOnClickListener {
                it.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                onClick()
            }
        }

    private fun bigButton(label: String, color: Int, onClick: () -> Unit): TextView =
        button(label, color, 17f, onClick).apply {
            typeface = Typeface.DEFAULT_BOLD
            minHeight = dp(56)
            setPadding(dp(14), dp(14), dp(14), dp(14))
        }

    private fun row(height: Int, vararg views: View): LinearLayout {
        val r = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        views.forEachIndexed { i, v ->
            r.addView(v, LinearLayout.LayoutParams(0, dp(height), 1f).apply { if (i > 0) leftMargin = dp(8) })
        }
        return r
    }

    private fun rounded(color: Int, radiusDp: Int = 14) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radiusDp).toFloat()
    }

    private fun pressable(color: Int): StateListDrawable {
        fun mix(x: Int) = x + ((255 - x) * 0.2f).toInt()
        val light = Color.rgb(mix(Color.red(color)), mix(Color.green(color)), mix(Color.blue(color)))
        return StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_pressed), rounded(light))
            addState(intArrayOf(), rounded(color))
        }
    }

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density + 0.5f).toInt()
}
