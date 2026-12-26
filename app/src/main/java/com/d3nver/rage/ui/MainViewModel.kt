package com.d3nver.rage.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.d3nver.rage.RageApp
import com.d3nver.rage.data.BodyWeight
import com.d3nver.rage.data.DayKcal
import com.d3nver.rage.data.DayLog
import com.d3nver.rage.data.FoodEntry
import com.d3nver.rage.data.LiftSet
import com.d3nver.rage.data.Profile
import com.d3nver.rage.data.RageDatabase
import com.d3nver.rage.data.RestDay
import com.d3nver.rage.data.Soldier
import com.d3nver.rage.data.SplitPlan
import com.d3nver.rage.data.WaterEntry
import com.d3nver.rage.data.Workout
import com.d3nver.rage.domain.Badges
import com.d3nver.rage.domain.BodyScores
import com.d3nver.rage.domain.BodyType
import com.d3nver.rage.domain.Calc
import com.d3nver.rage.domain.Coach
import com.d3nver.rage.domain.Contributions
import com.d3nver.rage.domain.Intensity
import com.d3nver.rage.domain.Setup
import com.d3nver.rage.domain.Ladders
import com.d3nver.rage.domain.MascotStateEngine
import com.d3nver.rage.domain.Reaction
import com.d3nver.rage.domain.ReactionLine
import com.d3nver.rage.domain.Splits
import com.d3nver.rage.domain.Streak
import com.d3nver.rage.domain.Training
import com.d3nver.rage.domain.Xp
import java.time.LocalDate
import java.time.LocalTime
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.abs

/** One ViewModel for the whole app: it reads the encrypted database and saves what you log. */
class MainViewModel(private val db: RageDatabase, private val kept: SavedStateHandle = SavedStateHandle()) : ViewModel() {

    private fun <T> Flow<T>.state(initial: T): StateFlow<T> =
        stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initial)

    private val _today = MutableStateFlow(LocalDate.now().toEpochDay())
    /** Moves on when you open the app on a new day, even if it was never closed. */
    val today = _today.asStateFlow()

    /** What [kept] remembers about today only. Yesterday's is worth nothing. */
    private val sameDay = kept.get<Long>("day") == _today.value

    val workouts = db.workouts().all().state(emptyList())
    val lifts = db.lifts().all().state(emptyList())
    val weights = db.bodyWeight().all().state(emptyList())
    val profile = db.profile().get().state(null)
    val recentFoods = db.food().recent().state(emptyList())

    private val _foodDay = MutableStateFlow(LocalDate.ofEpochDay(kept.get<Long>("foodDay")?.takeIf { sameDay } ?: _today.value))
    val foodDay = _foodDay.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val foodEntries = _foodDay.flatMapLatest { db.food().forDay(it.toEpochDay()) }.state(emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val todayKcal = _today.flatMapLatest { db.food().kcalForDay(it) }.state(0)

    /** Calories a day: at rest, burned in all, and what to eat for your goal. */
    data class Energy(val resting: Int, val burned: Int, val target: Int)

    /** null until the profile and one weigh-in exist. */
    val energy: StateFlow<Energy?> = combine(db.profile().get(), db.bodyWeight().all()) { p, w ->
        val kg = w.lastOrNull()?.kg ?: return@combine null
        p ?: return@combine null
        val sex = Calc.Sex.valueOf(p.sex)
        val activity = Calc.ActivityLevel.valueOf(p.activity)
        Energy(
            resting = Calc.bmr(sex, kg, p.heightCm, p.age).roundToInt(),
            burned = Calc.tdee(sex, kg, p.heightCm, p.age, activity).roundToInt(),
            target = Calc.dailyTarget(sex, kg, p.heightCm, p.age, activity, Calc.Goal.valueOf(p.goal)),
        )
    }.state(null)

    val kcalTarget: StateFlow<Int?> = energy.map { it?.target }.state(null)

    /** The split you follow, or null. */
    val split = db.splitPlan().followed().map { Splits.find(it?.splitId) }.state(null)

    /** What the coach has to say today, most important first. null until the database has answered. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val advice: StateFlow<List<Coach.Advice>?> = _today.flatMapLatest { today ->
        combine(
            db.workouts().all(), db.lifts().all(), db.bodyWeight().all(), db.food().proteinDays(), db.splitPlan().followed(),
        ) { w, l, bw, protein, plan ->
            Coach.advise(Coach.Log(today, w, l, protein, bw.lastOrNull()?.kg, Splits.find(plan?.splitId)))
        }
    }.flowOn(Dispatchers.Default).state(null)

    val foodDays = db.food().loggedDays().state(0)

    /** null until the database has answered, so a fresh start never looks like "everything just unlocked". */
    val badges: StateFlow<List<Badges.Badge>?> =
        combine(
            combine(db.workouts().all(), db.lifts().all(), db.bodyWeight().all(), ::Triple),
            db.food().loggedDays(), db.profile().get(), db.restDays().all(),
        ) { (w, l, bw), fd, p, rests ->
            Badges.compute(w, l, bw, fd, p?.weeklySessions ?: 4, rests.map { it.day }.toSet())
        }.state(null)

    /** The starting body you picked. [SoldierPick.loaded] is false until the database has answered. */
    data class SoldierPick(val loaded: Boolean, val soldier: Soldier?)
    val soldierPick = db.soldier().get().map { SoldierPick(true, it) }.state(SoldierPick(false, null))

    @OptIn(ExperimentalCoroutinesApi::class)
    val waterToday = _today.flatMapLatest { db.water().mlForDay(it) }.state(0)

    private data class Fuel(val kcal: List<DayKcal>, val target: Int?, val water: Int, val tracksWater: Boolean)
    @OptIn(ExperimentalCoroutinesApi::class)
    private val fuel = combine(_today.flatMapLatest { db.food().kcalSince(it - 14) }, kcalTarget, waterToday, db.water().everLogged(), ::Fuel)

    /** The soldier's body, worked out from everything you logged. null until there is an answer. */
    val body: StateFlow<BodyScores?> = combine(
        combine(db.workouts().all(), db.lifts().all(), db.bodyWeight().all(), ::Triple), db.soldier().get(), advice, fuel,
    ) { (w, l, bw), pick, tips, f ->
        MascotStateEngine.scores(
            MascotStateEngine.Log(
                today = _today.value, hour = LocalTime.now().hour,
                type = BodyType.of(pick?.bodyType), startDay = pick?.startDay ?: _today.value,
                heightCm = pick?.heightCm, weightKg = bw.lastOrNull()?.kg,
                lifts = l, workouts = w, kcal = f.kcal, kcalTarget = f.target,
                waterMl = f.water, tracksWater = f.tracksWater,
                restAdvised = tips?.firstOrNull()?.orders == Coach.Orders.REST,
            ),
        )
    }.flowOn(Dispatchers.Default).state(null)

    private val line = ReactionLine()
    private var playing: Job? = null
    private val _reaction = MutableStateFlow<Reaction?>(null)
    /** The one-shot animation playing now, or null while the soldier idles. */
    val reaction = _reaction.asStateFlow()

    fun react(r: Reaction) {
        if (!line.offer(r)) return
        playing?.cancel()
        playing = viewModelScope.launch {
            var now: Reaction? = r
            while (now != null) {
                _reaction.value = now
                delay(now.millis)
                now = line.finish()
            }
            _reaction.value = null
        }
    }

    /** Logs water and hands back how to undo it. */
    fun addWater(ml: Int, onSaved: (undo: () -> Unit) -> Unit) = viewModelScope.launch {
        val id = db.water().insert(WaterEntry(day = _today.value, ml = ml))
        react(Reaction.HYDRATING)
        onSaved { viewModelScope.launch { db.water().delete(id) } }
    }

    fun setFoodDay(day: LocalDate) {
        _foodDay.value = minOf(day, LocalDate.now())
    }

    fun addWorkout(w: Workout) = viewModelScope.launch { db.workouts().insert(w) }
    /** A run, a class or a day without sets: one tap, nothing to fill in. */
    fun logActivity(type: String, name: String, onSaved: (undo: () -> Unit) -> Unit) = viewModelScope.launch {
        val day = _today.value
        val w = Workout(day = day, type = type, minutes = Contributions.QUICK_MINUTES, intensity = Intensity.MODERATE.level, notes = name)
        val id = db.workouts().save(w)
        db.restDays().delete(day, Streak.Rest.BAD_DAY.name)
        onSaved { deleteWorkout(w.copy(id = id)) }
    }
    fun deleteWorkout(w: Workout) = viewModelScope.launch { db.workouts().delete(w) }

    // ---------- the daily log ----------

    val rests = db.restDays().all().state(emptyList())
    private val extras = MutableStateFlow<List<String>>(kept.get<ArrayList<String>>("extras")?.takeIf { sameDay }.orEmpty())
    /** The name of the day of your split you train instead, or null. */
    private val swapped = MutableStateFlow(kept.get<String>("swapped")?.takeIf { sameDay })

    /** The day being trained: today, or yesterday when you are still going after midnight. */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val dayLog: Flow<Pair<Long, DayLog?>> = combine(_today, db.dayLog().open(), ::Pair)
        .flatMapLatest { (today, open) -> if (open != null) flowOf(open.day to open) else db.dayLog().on(today).map { today to it } }

    /** Today's list with every set on it. null until the database has answered. */
    val training: StateFlow<Training.Today?> = combine(
        dayLog, db.splitPlan().followed(), db.lifts().all(), extras, swapped,
    ) { (day, log), plan, lifts, extras, swapped ->
        val split = Splits.find(plan?.splitId)
        val planned = split?.days?.firstOrNull { it.name == log?.name } ?: split?.days?.firstOrNull { it.name == swapped } ?: split?.on(day)
        Training.today(day, planned?.let { Ladders.climb(it, lifts, day) }, extras, lifts, log)
    }.flowOn(Dispatchers.Default).state(null)

    fun addExercise(name: String) { extras.value = (extras.value + name).distinctBy(Calc::liftKey) }

    /** Train another day of your split today. */
    fun swapDay(day: Splits.Day?) { swapped.value = day?.name }

    /**
     * Call whenever the app comes to the front: moves to the new day, closes a day you walked
     * away from, and gives the rest days of your split their shields.
     */
    fun refresh() = viewModelScope.launch {
        val today = LocalDate.now().toEpochDay()
        if (_today.value != today) {
            _today.value = today
            _foodDay.value = LocalDate.ofEpochDay(today)
            extras.value = emptyList()
            swapped.value = null
        }
        db.dayLog().open().first()?.let { log ->
            val last = db.lifts().all().first().filter { it.day == log.day }.mapNotNull { it.loggedAt }.maxOrNull() ?: log.startedAt
            if (Training.isIdle(last, System.currentTimeMillis())) {
                close(log, last)
                if (_step.value != Step.BadDay) _step.value = null
            }
        }
        shield(today)
    }

    private suspend fun shield(today: Long) {
        val plan = db.splitPlan().followed().first() ?: return
        val missing = Streak.missingShields(Splits.find(plan.splitId), plan.since, db.restDays().all().first(), today)
        if (missing.isNotEmpty()) db.restDays().save(missing)
    }

    /** The full-screen training pages. Kept here so leaving the app between sets doesn't lose your place. */
    sealed interface Step {
        data class LogSet(val move: Training.Move) : Step
        data class SetSaved(val saved: Saved, val restUntil: Long) : Step
        data object DayDone : Step
        data object BadDay : Step
    }

    private val _step = MutableStateFlow<Step?>(Place.step(kept.get<ArrayList<String>>("step")))
    val step: StateFlow<Step?> = _step.asStateFlow()
    fun show(step: Step?) { _step.value = step }

    /** What to show after a set is saved. */
    data class Saved(val set: LiftSet, val result: Training.Result, val xp: Int, val level: Xp.Level, val levelUp: Boolean, val unlocked: String?)

    /** Saves a set of today's list. The first one opens the day. */
    fun saveSet(move: Training.Move, setIndex: Int, reps: Int, weightKg: Double, rir: Int?) = viewModelScope.launch {
        val now = System.currentTimeMillis()
        val day = openDay(training.value?.name ?: Training.FREE_DAY, now)
        val before = db.lifts().all().first()
        val sessions = db.workouts().all().first()
        val set = LiftSet(
            day = day, lift = move.name, weightKg = weightKg, reps = reps, rir = rir, target = move.reps, loggedAt = now,
            bodyweight = move.exercise?.bodyweight ?: (weightKg == 0.0),
        )
        db.lifts().insert(set)
        val result = Training.result(set, Training.lastTime(before, move.name, setIndex, day), before)
        val old = Xp.byDay(sessions, before).values.sum()
        val new = Xp.byDay(sessions, before + set).values.sum()
        val level = Xp.level(new)
        val saved = Saved(set, result, new - old, level, level.level > Xp.level(old).level, Training.unlocked(move, before.filter { it.day == day }, reps))
        _step.value = Step.SetSaved(saved, System.currentTimeMillis() + REST_MILLIS)
    }

    private suspend fun openDay(name: String, now: Long): Long {
        val today = LocalDate.now().toEpochDay()
        val log = db.dayLog().open().first() ?: db.dayLog().on(today).first()
        val day = log?.day ?: today
        when {
            log == null -> db.dayLog().save(DayLog(today, name, startedAt = now))
            // back for more after finishing: the break in between doesn't count as training
            log.finishedAt != null -> db.dayLog().save(log.copy(startedAt = log.startedAt + now - log.finishedAt, finishedAt = null))
        }
        db.restDays().delete(day, Streak.Rest.BAD_DAY.name)
        return day
    }

    /** Ends the day and writes it down as one session. */
    fun finishDay() = viewModelScope.launch {
        db.dayLog().open().first()?.let { close(it, System.currentTimeMillis()) }
        _step.value = Step.DayDone
    }

    private suspend fun close(log: DayLog, end: Long) {
        val sets = db.lifts().all().first().filter { it.day == log.day }
        if (sets.isEmpty()) return db.dayLog().delete(log.day)
        val session = Workout(
            id = log.workoutId ?: 0, day = log.day, type = "Strength", minutes = Training.minutes(log.startedAt, end),
            intensity = Training.intensity(sets).level, notes = log.name,
        )
        val id = db.workouts().save(session)
        db.dayLog().save(log.copy(finishedAt = end, workoutId = log.workoutId ?: id))
        extras.value = emptyList()
    }

    /** Puts a shield on today. Once a week; the page checks that first. */
    fun takeBadDay() = viewModelScope.launch {
        db.restDays().save(listOf(RestDay(_today.value, Streak.Rest.BAD_DAY.name)))
    }

    /** A set typed in by hand. On today it opens the day like any other set. */
    fun addLift(s: LiftSet) = viewModelScope.launch {
        if (s.day != LocalDate.now().toEpochDay()) { db.lifts().insert(s); return@launch }
        val now = System.currentTimeMillis()
        val day = openDay(training.value?.name ?: Training.FREE_DAY, now)
        db.lifts().insert(s.copy(day = day, loggedAt = now))
    }

    fun restoreLift(s: LiftSet) = viewModelScope.launch { db.lifts().insert(s) }

    /** Taking the last set off a day also takes the day itself off, so no work stays no mark. */
    fun deleteLift(s: LiftSet) = viewModelScope.launch {
        db.lifts().delete(s)
        if (db.lifts().all().first().any { it.day == s.day }) return@launch
        val log = db.dayLog().on(s.day).first() ?: return@launch
        db.workouts().all().first().firstOrNull { it.id == log.workoutId }?.let { db.workouts().delete(it) }
        db.dayLog().delete(s.day)
    }

    fun addFood(name: String, kcal: Int, proteinG: Int?) = viewModelScope.launch {
        db.food().insert(FoodEntry(day = _foodDay.value.toEpochDay(), name = name.trim(), kcal = kcal, proteinG = proteinG))
        if (_foodDay.value.toEpochDay() != _today.value) return@launch
        val target = kcalTarget.value
        react(if (target != null && db.food().kcalForDay(_today.value).first() > target) Reaction.FULL_BURP else Reaction.EATING)
    }
    fun deleteFood(f: FoodEntry) = viewModelScope.launch { db.food().delete(f) }
    fun restoreFood(f: FoodEntry) = viewModelScope.launch { db.food().insert(f) }

    fun addWeight(w: BodyWeight) = viewModelScope.launch { db.bodyWeight().insert(w) }
    fun deleteWeight(w: BodyWeight) = viewModelScope.launch { db.bodyWeight().delete(w) }

    fun followSplit(id: String?) = viewModelScope.launch {
        shield(_today.value - 1) // the old split's rest days keep the shields they earned
        if (id == null) db.splitPlan().clear() else db.splitPlan().save(SplitPlan(splitId = id, since = _today.value))
        swapped.value = null
        shield(_today.value)
    }

    // ---------- first setup ----------

    /** Where you are in the setup questions. Kept here so leaving the app doesn't lose your answers. */
    data class SetupState(val page: Setup.Page, val answers: Setup.Answers, val again: Boolean, val following: String?)

    private val _setup = MutableStateFlow<SetupState?>(Place.setup(kept.get<ArrayList<String>>("setup")))
    val setup: StateFlow<SetupState?> = _setup.asStateFlow()
    fun setSetup(state: SetupState?) { _setup.value = state }

    /** True when nothing was ever saved, so the app should introduce itself. */
    suspend fun isNew(): Boolean =
        db.profile().get().first() == null && db.soldier().get().first() == null && db.bodyWeight().all().first().isEmpty() &&
            db.lifts().all().first().isEmpty() && db.workouts().all().first().isEmpty()

    fun startSetup() { _setup.value = SetupState(Setup.Page.WELCOME, Setup.Answers(), again = false, following = null) }

    /** The same questions again, with your current answers filled in. */
    fun editDetails() = viewModelScope.launch {
        val p = db.profile().get().first()
        val split = Splits.find(db.splitPlan().followed().first()?.splitId)
        with(Setup) {
            _setup.value = SetupState(
                Setup.Page.ABOUT,
                Setup.Answers(
                    sex = p?.let { Calc.Sex.valueOf(it.sex) }, age = p?.age?.toString().orEmpty(), cm = p?.heightCm?.short().orEmpty(),
                    weight = db.bodyWeight().all().first().lastOrNull()?.kg?.short().orEmpty(),
                    activity = p?.let { Calc.ActivityLevel.valueOf(it.activity) }, goal = p?.let { Calc.Goal.valueOf(it.goal) },
                    place = split?.let { if (!it.noGym) Setup.Place.GYM else if (it.id == "home") Setup.Place.HOME else Setup.Place.BAR },
                    days = p?.weeklySessions?.coerceIn(2, 6), body = BodyType.of(db.soldier().get().first()?.bodyType), usePlan = split == null,
                ),
                again = true, following = split?.id,
            )
        }
    }

    fun finishSetup() = viewModelScope.launch {
        val s = _setup.value ?: return@launch
        val a = s.answers
        val height = a.heightCm ?: return@launch
        val kg = a.weightKg ?: return@launch
        db.profile().save(
            Profile(
                sex = a.sex!!.name, age = a.ageN!!, heightCm = height, activity = a.activity!!.name, goal = a.goal!!.name, weeklySessions = a.days!!,
            ),
        )
        // an unchanged weight isn't a new weigh-in; the form shows one decimal
        val last = db.bodyWeight().all().first().lastOrNull()?.kg
        if (last == null || abs(last - kg) >= 0.06) db.bodyWeight().insert(BodyWeight(day = _today.value, kg = kg))
        val soldier = db.soldier().get().first()
        db.soldier().save(
            if (soldier?.bodyType == a.body.name) soldier.copy(heightCm = height) else Soldier(bodyType = a.body.name, startDay = _today.value, heightCm = height),
        )
        val plan = Setup.plan(a.place!!, a.days).id
        if (a.usePlan && plan != s.following) followSplit(plan)
        _setup.value = null
    }

    // last in the class, once everything above exists: write down where you are whenever it changes
    init {
        fun <T> Flow<T>.keep(name: String, text: (T) -> Any?) = viewModelScope.launch { collect { kept[name] = text(it) } }
        _today.keep("day") { it }
        _foodDay.keep("foodDay") { it.toEpochDay() }
        extras.keep("extras") { ArrayList(it) }
        swapped.keep("swapped") { it }
        _step.keep("step") { Place.of(it) }
        _setup.keep("setup") { Place.of(it) }
    }

    companion object {
        /** The rest between sets on the timer. Our own pick, and you can skip it. */
        const val REST_MILLIS = 90_000L

        val Factory = viewModelFactory {
            initializer { MainViewModel((this[APPLICATION_KEY] as RageApp).database, createSavedStateHandle()) }
        }
    }
}
