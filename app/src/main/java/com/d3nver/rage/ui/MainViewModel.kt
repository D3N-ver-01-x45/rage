package com.d3nver.rage.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.d3nver.rage.RageApp
import com.d3nver.rage.data.BodyWeight
import com.d3nver.rage.data.DayKcal
import com.d3nver.rage.data.FoodEntry
import com.d3nver.rage.data.LiftSet
import com.d3nver.rage.data.Profile
import com.d3nver.rage.data.RageDatabase
import com.d3nver.rage.data.Soldier
import com.d3nver.rage.data.SplitPlan
import com.d3nver.rage.data.WaterEntry
import com.d3nver.rage.data.Workout
import com.d3nver.rage.domain.Badges
import com.d3nver.rage.domain.BodyScores
import com.d3nver.rage.domain.BodyType
import com.d3nver.rage.domain.Calc
import com.d3nver.rage.domain.Coach
import com.d3nver.rage.domain.MascotStateEngine
import com.d3nver.rage.domain.Reaction
import com.d3nver.rage.domain.ReactionLine
import com.d3nver.rage.domain.Splits
import java.time.LocalDate
import java.time.LocalTime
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
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** One ViewModel for the whole app: it reads the encrypted database and saves what you log. */
class MainViewModel(private val db: RageDatabase) : ViewModel() {

    private fun <T> Flow<T>.state(initial: T): StateFlow<T> =
        stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initial)

    val workouts = db.workouts().all().state(emptyList())
    val lifts = db.lifts().all().state(emptyList())
    val weights = db.bodyWeight().all().state(emptyList())
    val profile = db.profile().get().state(null)
    val recentFoods = db.food().recent().state(emptyList())

    private val _foodDay = MutableStateFlow(LocalDate.now())
    val foodDay = _foodDay.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val foodEntries = _foodDay.flatMapLatest { db.food().forDay(it.toEpochDay()) }.state(emptyList())

    val todayKcal = db.food().kcalForDay(LocalDate.now().toEpochDay()).state(0)

    /** Daily kcal target, or null until the profile and one weigh-in exist. */
    val kcalTarget: StateFlow<Int?> = combine(profile, weights) { p, w ->
        val latest = w.lastOrNull() ?: return@combine null
        p ?: return@combine null
        Calc.dailyTarget(
            sex = Calc.Sex.valueOf(p.sex),
            weightKg = latest.kg,
            heightCm = p.heightCm,
            age = p.age,
            activity = Calc.ActivityLevel.valueOf(p.activity),
            goal = Calc.Goal.valueOf(p.goal),
        )
    }.state(null)

    /** The split you follow, or null. */
    val split = db.splitPlan().followed().map { Splits.find(it) }.state(null)

    /** What the coach has to say today, most important first. null until the database has answered. */
    val advice: StateFlow<List<Coach.Advice>?> = combine(
        db.workouts().all(), db.lifts().all(), db.bodyWeight().all(), db.food().proteinDays(), db.splitPlan().followed(),
    ) { w, l, bw, protein, splitId ->
        Coach.advise(
            Coach.Log(LocalDate.now().toEpochDay(), w, l, protein, bw.lastOrNull()?.kg, Splits.find(splitId)),
        )
    }.flowOn(Dispatchers.Default).state(null)

    val foodDays = db.food().loggedDays().state(0)

    /** null until the database has answered, so a fresh start never looks like "everything just unlocked". */
    val badges: StateFlow<List<Badges.Badge>?> =
        combine(
            db.workouts().all(), db.lifts().all(), db.bodyWeight().all(), db.food().loggedDays(), db.profile().get(),
        ) { w, l, bw, fd, p ->
            Badges.compute(w, l, bw, fd, p?.weeklySessions ?: 4)
        }.state(null)

    private val today = LocalDate.now().toEpochDay()

    /** The starting body you picked. [SoldierPick.loaded] is false until the database has answered. */
    data class SoldierPick(val loaded: Boolean, val soldier: Soldier?)
    val soldierPick = db.soldier().get().map { SoldierPick(true, it) }.state(SoldierPick(false, null))

    val waterToday = db.water().mlForDay(today).state(0)

    private data class Fuel(val kcal: List<DayKcal>, val target: Int?, val water: Int, val tracksWater: Boolean)
    private val fuel = combine(db.food().kcalSince(today - 14), kcalTarget, db.water().mlForDay(today), db.water().everLogged(), ::Fuel)

    /** The soldier's body, worked out from everything you logged. null until there is an answer. */
    val body: StateFlow<BodyScores?> = combine(
        combine(db.workouts().all(), db.lifts().all(), db.bodyWeight().all(), ::Triple), db.soldier().get(), advice, fuel,
    ) { (w, l, bw), pick, tips, f ->
        MascotStateEngine.scores(
            MascotStateEngine.Log(
                today = today, hour = LocalTime.now().hour,
                type = BodyType.of(pick?.bodyType), startDay = pick?.startDay ?: today,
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

    fun pickBody(type: BodyType, heightCm: Double?, weightKg: Double?) = viewModelScope.launch {
        db.soldier().save(Soldier(bodyType = type.name, startDay = today, heightCm = heightCm))
        if (weightKg != null && weightKg != weights.first().lastOrNull()?.kg) db.bodyWeight().insert(BodyWeight(day = today, kg = weightKg))
    }

    /** Logs water and hands back how to undo it. */
    fun addWater(ml: Int, onSaved: (undo: () -> Unit) -> Unit) = viewModelScope.launch {
        val id = db.water().insert(WaterEntry(day = today, ml = ml))
        react(Reaction.HYDRATING)
        onSaved { viewModelScope.launch { db.water().delete(id) } }
    }

    fun setFoodDay(day: LocalDate) {
        _foodDay.value = minOf(day, LocalDate.now())
    }

    fun addWorkout(w: Workout) = viewModelScope.launch { db.workouts().insert(w) }
    fun deleteWorkout(w: Workout) = viewModelScope.launch { db.workouts().delete(w) }

    fun addLift(s: LiftSet) = viewModelScope.launch { db.lifts().insert(s) }
    fun deleteLift(s: LiftSet) = viewModelScope.launch { db.lifts().delete(s) }

    fun addFood(name: String, kcal: Int, proteinG: Int?) = viewModelScope.launch {
        db.food().insert(FoodEntry(day = _foodDay.value.toEpochDay(), name = name.trim(), kcal = kcal, proteinG = proteinG))
        if (_foodDay.value.toEpochDay() != today) return@launch
        val target = kcalTarget.value
        react(if (target != null && db.food().kcalForDay(today).first() > target) Reaction.FULL_BURP else Reaction.EATING)
    }
    fun deleteFood(f: FoodEntry) = viewModelScope.launch { db.food().delete(f) }
    fun restoreFood(f: FoodEntry) = viewModelScope.launch { db.food().insert(f) }

    fun addWeight(w: BodyWeight) = viewModelScope.launch { db.bodyWeight().insert(w) }
    fun deleteWeight(w: BodyWeight) = viewModelScope.launch { db.bodyWeight().delete(w) }

    fun followSplit(id: String?) = viewModelScope.launch {
        if (id == null) db.splitPlan().clear() else db.splitPlan().save(SplitPlan(splitId = id))
    }

    fun saveProfile(p: Profile) = viewModelScope.launch { db.profile().save(p) }

    companion object {
        val Factory = viewModelFactory {
            initializer { MainViewModel((this[APPLICATION_KEY] as RageApp).database) }
        }
    }
}
