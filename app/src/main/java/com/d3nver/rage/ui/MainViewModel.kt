package com.d3nver.rage.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.d3nver.rage.RageApp
import com.d3nver.rage.data.BodyWeight
import com.d3nver.rage.data.FoodEntry
import com.d3nver.rage.data.LiftSet
import com.d3nver.rage.data.Profile
import com.d3nver.rage.data.RageDatabase
import com.d3nver.rage.data.SplitPlan
import com.d3nver.rage.data.Workout
import com.d3nver.rage.domain.Badges
import com.d3nver.rage.domain.Calc
import com.d3nver.rage.domain.Coach
import com.d3nver.rage.domain.Splits
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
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

    fun setFoodDay(day: LocalDate) {
        _foodDay.value = minOf(day, LocalDate.now())
    }

    fun addWorkout(w: Workout) = viewModelScope.launch { db.workouts().insert(w) }
    fun deleteWorkout(w: Workout) = viewModelScope.launch { db.workouts().delete(w) }

    fun addLift(s: LiftSet) = viewModelScope.launch { db.lifts().insert(s) }
    fun deleteLift(s: LiftSet) = viewModelScope.launch { db.lifts().delete(s) }

    fun addFood(name: String, kcal: Int, proteinG: Int?) = viewModelScope.launch {
        db.food().insert(FoodEntry(day = _foodDay.value.toEpochDay(), name = name.trim(), kcal = kcal, proteinG = proteinG))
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
