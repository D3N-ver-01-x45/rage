package com.d3nver.rage.domain

import com.d3nver.rage.data.LiftSet
import com.d3nver.rage.data.ProteinDay
import com.d3nver.rage.data.Workout
import com.d3nver.rage.domain.MascotBrain.Mood
import com.d3nver.rage.domain.Science.Source
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * Turns your log into one piece of advice, the way a sports watch does.
 *
 * Rules for every rule: say only what research supports, show the numbers that set it
 * off, never forbid training, never predict injuries, never diagnose. With too little
 * data the coach stays quiet. The cutoffs are our own sensible picks.
 */
object Coach {

    enum class Orders(val label: String) { GO("Clear to train"), LIGHT("Go light"), REST("Rest day advised") }

    data class Advice(
        val id: String,
        val orders: Orders,
        val mood: Mood,
        val title: String,
        val line: String,
        /** The numbers from your own log that set this off. */
        val why: String,
        val source: Source,
        /** Worth a pop-up. The rest just waits on the Home page. */
        val urgent: Boolean = false,
    ) {
        /** Pop-ups with the same reason show once a day. */
        val reason: String get() = when (id) {
            "new_pr" -> "pr"
            "big_today", "big_after_break" -> "effort"
            else -> "orders"
        }
    }

    data class Log(
        val today: Long,
        val workouts: List<Workout>,
        val lifts: List<LiftSet>,
        val protein: List<ProteinDay> = emptyList(),
        val bodyKg: Double? = null,
        val split: Splits.Split? = null,
    )

    private const val WARNING = "If you ever get severe pain, very dark urine or unusual weakness, see a doctor right away."

    /** Everything that applies today, most important first. Empty only when nothing was ever logged. */
    fun advise(log: Log): List<Advice> {
        val days = Load.byDay(log.workouts, log.lifts)
        if (days.isEmpty()) return emptyList()
        val rested = log.today !in days
        return listOfNotNull(
            bigToday(log, days),
            if (rested) bigYesterday(log, days) else null,
            dip(log),
            if (rested) bigWeek(log, days) else null,
            if (rested) noRest(log, days) else null,
            if (rested) sameMuscle(log) else null,
            if (rested) comeback(log, days) else null,
            newPr(log),
            readyForMore(log),
            plateau(log),
            alwaysFailure(log),
            tooEasy(log),
            tooManySets(log),
            protein(log),
            tooFewSets(log),
            if (rested) allClear(log, days) else done(log, days),
        )
    }

    // ---------- how loaded are you ----------

    private fun bigToday(log: Log, days: Map<Long, Load.DayLoad>): Advice? {
        val d = days[log.today] ?: return null
        if (d.level != Load.Level.ALL_OUT) return null
        val previous = days.keys.filter { it < log.today }.maxOrNull()
        val afterBreak = previous != null && log.today - previous >= 14
        if (afterBreak) {
            return Advice(
                "big_after_break", Orders.LIGHT, Mood.GUARD, "Big first day back",
                "Strong return, soldier. Take the next day or two easy and build up again. $WARNING",
                "First training in ${log.today - previous} days, and ${times(d)}.", Source.RHABDO, urgent = true,
            )
        }
        return Advice(
            "big_today", if (d.learning) Orders.LIGHT else Orders.REST, Mood.MEDAL, "Extraordinary effort",
            "That was one of your heaviest days. Eat, sleep, and keep tomorrow light. You may feel sore for a few days.",
            "Today: ${size(d)}", Source.SORENESS, urgent = true,
        )
    }

    private fun bigYesterday(log: Log, days: Map<Long, Load.DayLoad>): Advice? {
        val d = days[log.today - 1] ?: return null
        if (d.level != Load.Level.ALL_OUT) return null
        // without enough history we can only say it was big, not how big for you
        return Advice(
            "big_yesterday", if (d.learning) Orders.LIGHT else Orders.REST, Mood.REST,
            if (d.learning) "Go easy today, Spartan" else "Rest today, Spartan",
            "Yesterday was an extraordinary effort. Your strength can stay down for a day or two after that. " +
                "Rest, or keep it to an easy mobility session.",
            "Yesterday: ${size(d)}", Source.RECOVERY, urgent = true,
        )
    }

    private fun bigWeek(log: Log, days: Map<Long, Load.DayLoad>): Advice? {
        val week = (log.today - 7 until log.today).sumOf { days[it]?.load ?: 0 }
        val before = (log.today - 35 until log.today - 7).mapNotNull { days[it]?.load }
        if (before.size < Load.DAYS_TO_LEARN || days.keys.min() > log.today - 35) return null
        val normal = before.sum() / 4.0
        if (week <= normal * 1.5) return null
        return Advice(
            "big_week", Orders.LIGHT, Mood.GUARD, "Heavy week, soldier",
            "You are well above your normal week. Make today an easy one so the hard work can pay off.",
            "Last 7 days: ${one(week / normal)}x your normal week.", Source.OVERREACHING, urgent = true,
        )
    }

    private fun noRest(log: Log, days: Map<Long, Load.DayLoad>): Advice? {
        // light days count as rest
        var run = 0
        while ((days[log.today - 1 - run]?.ratio ?: 0.0) >= Load.Level.STEADY.from) run++
        if (run < 6) return null
        return Advice(
            "no_rest", Orders.LIGHT, Mood.REST, "Rest is training too",
            "No easy day for a while. An easy walk or mobility session today still keeps your streak alive.",
            "$run training days in a row without a light one.", Source.OVERREACHING, urgent = true,
        )
    }

    private fun sameMuscle(log: Log): Advice? {
        val hit = log.lifts.filter { it.day == log.today - 1 && it.rir != null && it.rir <= 1 }
            .mapNotNull { Exercises.find(it.lift)?.primary?.main }
            .groupingBy { it }.eachCount().filterValues { it >= 4 }
        val (muscle, sets) = hit.maxByOrNull { it.value } ?: return null
        return Advice(
            "same_muscle", Orders.GO, Mood.POINT, "Give it a day: ${muscle.label.lowercase()}",
            "You took ${muscle.label.lowercase()} to the limit yesterday. Expect fewer reps there today, so train something else first.",
            "$sets ${muscle.label.lowercase()} sets with 0 to 1 reps left, yesterday.", Source.RECOVERY,
        )
    }

    private fun comeback(log: Log, days: Map<Long, Load.DayLoad>): Advice? {
        val last = days.keys.filter { it < log.today }.maxOrNull() ?: return null
        val off = log.today - last
        return when {
            off >= 21 -> Advice(
                "comeback_long", Orders.LIGHT, Mood.POINT, "Welcome back, Spartan",
                "Start about 10 percent lighter and build up. Lost strength comes back quickly.",
                "$off days since your last log.", Source.TIME_OFF, urgent = true,
            )
            off >= 7 -> Advice(
                "comeback", Orders.GO, Mood.FLEX, "Ready for duty",
                "A short break costs very little. Ease in with your first sets and go.",
                "$off days since your last log.", Source.TIME_OFF, urgent = true,
            )
            else -> null
        }
    }

    // ---------- how the lifts are going ----------

    /** Best set of each day for one exercise, oldest first. */
    private data class DayBest(val day: Long, val set: LiftSet, val score: Double)

    private fun weighted(log: Log): Map<String, List<DayBest>> =
        log.lifts.filter { !it.bodyweight && it.day <= log.today }
            .groupBy { Calc.liftKey(it.lift) }
            .mapValues { (_, sets) ->
                sets.groupBy { it.day }
                    .map { (d, s) -> s.maxBy(Calc::potential).let { DayBest(d, it, Calc.potential(it)) } }
                    .sortedBy { it.day }
            }

    private fun dip(log: Log): Advice? = weighted(log).values.firstNotNullOfOrNull { all ->
        val recent = all.filter { it.day > log.today - 35 }
        val lastTwo = recent.takeLast(2)
        val before = recent.dropLast(2).maxOfOrNull { it.score }
        // only sets you call hard count, so a planned light day never sets this off
        if (recent.size < 4 || before == null || lastTwo.last().day < log.today - 7) return@firstNotNullOfOrNull null
        if (lastTwo.any { it.score > before * 0.95 || it.set.rir == null || it.set.rir > 3 }) return@firstNotNullOfOrNull null
        val drop = ((1 - lastTwo.maxOf { it.score } / before) * 100).roundToInt()
        Advice(
            "dip", Orders.LIGHT, Mood.LOW, "${lastTwo.last().set.lift} is dipping",
            "Hard sets, less strength, twice in a row. Try a lighter week, more sleep and more food, then push again.",
            "${lastTwo.last().set.lift} is $drop% under your best of the last 5 weeks, two sessions running.",
            Source.OVERREACHING, urgent = true,
        )
    }

    private fun newPr(log: Log): Advice? {
        val prs = Calc.prSetIds(log.lifts.sortedWith(compareBy({ it.day }, { it.id })))
        val pr = log.lifts.lastOrNull { it.day == log.today && it.id in prs } ?: return null
        val first = log.lifts.count { Calc.liftKey(it.lift) == Calc.liftKey(pr.lift) && it.day < log.today } == 0
        return Advice(
            "new_pr", Orders.GO, Mood.PR, if (first) "First mark: ${pr.lift}" else "New ceiling: ${pr.lift}",
            "Don't chase another max right away. Own this weight, add a rep next time, then add weight. Both build muscle.",
            "Best ${pr.lift} so far, logged today.", Source.REPS_OR_LOAD, urgent = true,
        )
    }

    private fun readyForMore(log: Log): Advice? = weighted(log).values.firstNotNullOfOrNull { all ->
        val (a, b) = all.takeLast(2).takeIf { it.size == 2 } ?: return@firstNotNullOfOrNull null
        val easy = listOf(a, b).all { it.set.rir != null && it.set.rir >= 2 }
        // stopping short of the target is not a reason to add weight, whatever was left in the tank
        val short = listOf(a, b).any { it.set.target != null && it.set.reps < it.set.target }
        if (!easy || short || a.set.weightKg != b.set.weightKg || b.set.reps < a.set.reps || b.day < log.today - 14) return@firstNotNullOfOrNull null
        val next = nextWeight(b.set.weightKg)
        Advice(
            "ready_for_more", Orders.GO, Mood.LIFT, "Time to add: ${b.set.lift}",
            if (next != null) "You own ${kg(b.set.weightKg)} kg. Next time try ${kg(next)} kg, or one more rep. That is progressive overload."
            else "You own ${kg(b.set.weightKg)} kg. Next time try one more rep. That is progressive overload.",
            "${kg(b.set.weightKg)} kg with ${a.set.rir} and ${b.set.rir} reps left in your last two sessions.", Source.PROGRESSION,
        )
    }

    /** The next 2.5 kg step that is 2 to 10 percent up, or null if the step would be too big. */
    fun nextWeight(kg: Double): Double? = (ceil(kg * 1.02 / 2.5 - 1e-9) * 2.5).takeIf { it <= kg * 1.10 }

    private fun plateau(log: Log): Advice? = weighted(log).values.firstNotNullOfOrNull { all ->
        val recent = all.filter { it.day > log.today - 42 }
        if (recent.size < 4 || recent.last().day - recent.first().day < 28 || recent.last().day < log.today - 10) return@firstNotNullOfOrNull null
        val half = recent.size / 2
        val old = recent.take(half).maxOf { it.score }
        val new = recent.drop(half).maxOf { it.score }
        if (new !in old * 0.98..old * 1.02) return@firstNotNullOfOrNull null
        Advice(
            "plateau", Orders.GO, Mood.POINT, "${recent.last().set.lift} is holding still",
            "Slow patches are normal. Change one thing: a set more per week, closer to failure, or more food. Give it 3 weeks.",
            "Your best ${recent.last().set.lift} moved less than 2% in ${recent.last().day - recent.first().day} days.", Source.VOLUME,
        )
    }

    // ---------- how you train ----------

    private fun rirs(log: Log) = log.lifts.filter { it.day > log.today - 14 }.mapNotNull { it.rir }

    private fun alwaysFailure(log: Log): Advice? {
        val r = rirs(log)
        val zero = r.count { it == 0 }
        if (r.size < 10 || zero <= r.size * 0.7) return null
        return Advice(
            "always_failure", Orders.GO, Mood.POINT, "Leave one in the tank",
            "You don't need failure every set. Stopping 1 or 2 reps short builds about the same muscle and you recover faster.",
            "$zero of your last ${r.size} rated sets had 0 left.", Source.RIR_GROWTH,
        )
    }

    private fun tooEasy(log: Log): Advice? {
        val r = rirs(log)
        val easy = r.count { it >= 5 }
        if (r.size < 10 || easy <= r.size / 2) return null
        return Advice(
            "too_easy", Orders.GO, Mood.LIFT, "There is more in you",
            "To build muscle, try ending most sets with 0 to 3 reps left. For now you stop far from your limit.",
            "$easy of your last ${r.size} rated sets had 5 or more left.", Source.RIR_DOSE,
        )
    }

    private val bigMuscles = listOf(
        Muscle.Chest, Muscle.Lats, Muscle.MidBack, Muscle.Shoulders, Muscle.Biceps,
        Muscle.Triceps, Muscle.Quads, Muscle.Hamstrings, Muscle.Glutes,
    )

    private fun tooManySets(log: Log): Advice? {
        val (muscle, sets) = Load.volume(log.lifts, log.today - 6..log.today).filterKeys { it in bigMuscles }
            .maxByOrNull { it.value } ?: return null
        if (sets <= 20) return null
        return Advice(
            "many_sets", Orders.GO, Mood.GUARD, "Plenty of ${muscle.label.lowercase()} work",
            "Past about 20 sets a week, extra ones add less and less. Fine if you recover well. If not, drop a few.",
            "${one(sets)} ${muscle.label.lowercase()} sets in 7 days.", Source.VOLUME_RANGE,
        )
    }

    private fun tooFewSets(log: Log): Advice? {
        val weeks = (0..2).map { w -> Load.volume(log.lifts, log.today - 7 * w - 6..log.today - 7 * w) }
        val low = bigMuscles.filter { m -> weeks.all { (it[m] ?: 0.0) in 2.0..<10.0 } }.minByOrNull { m -> weeks.sumOf { it[m] ?: 0.0 } } ?: return null
        val avg = weeks.sumOf { it[low] ?: 0.0 } / 3
        return Advice(
            "few_sets", Orders.GO, Mood.LIFT, "Room to grow: ${low.label.lowercase()}",
            "Adding 2 or 3 sets a week for ${low.label.lowercase()} will likely build more muscle, if you feel recovered.",
            "About ${one(avg)} ${low.label.lowercase()} sets a week for 3 weeks.", Source.VOLUME,
        )
    }

    private fun protein(log: Log): Advice? {
        val kg = log.bodyKg ?: return null
        // today is not over yet, and a day with missing numbers would look too low
        val days = log.protein.filter { it.complete && it.day in log.today - 7 until log.today }
        if (days.size < 5) return null
        val perKg = days.map { it.grams }.average() / kg
        if (perKg >= 1.6) return null
        return Advice(
            "protein", Orders.GO, Mood.EAT, "Feed the machine",
            "Muscle needs protein. Aim for about ${(kg * 1.6).roundToInt()} g a day.",
            "You averaged ${one(perKg)} g per kg on ${days.size} logged days. The target is 1.6.", Source.PROTEIN,
        )
    }

    // ---------- nothing special ----------

    private fun allClear(log: Log, days: Map<Long, Load.DayLoad>): Advice {
        val day = log.split?.on(log.today)
        return when {
            log.split != null && day == null -> Advice(
                "split_rest", Orders.LIGHT, Mood.REST, "Rest day on your plan",
                "${log.split.name} has no training today. Your streak is safe, so recover.",
                "Your plan for today: rest.", Source.SPLITS,
            )
            day != null -> Advice(
                "split_day", Orders.GO, Mood.FLEX, "Today: ${day.name}",
                "Nothing in your log says slow down. End most sets with 0 to 3 reps left.",
                "${log.split.name}, ${day.exercises.size} exercises.", Source.RIR_DOSE,
            )
            else -> Advice(
                "clear", Orders.GO, Mood.FLEX, "Your call, soldier",
                "Nothing in your log says slow down. End most sets with 0 to 3 reps left.",
                days[log.today - 1]?.let { "Yesterday: ${size(it)}" } ?: "Yesterday was a rest day.", Source.RIR_DOSE,
            )
        }
    }

    private fun done(log: Log, days: Map<Long, Load.DayLoad>): Advice? {
        val d = days[log.today] ?: return null
        return Advice(
            "done", Orders.GO, Mood.FLEX, "Work logged",
            if (d.level.level <= 2) "A lighter day. Those count too, and they let the hard ones work."
            else "Good session. Food and sleep do the rest.",
            "Today: ${size(d)}",
            Source.SESSION_LOAD,
        )
    }

    private fun one(v: Double) = String.format(Locale.US, "%.1f", v)
    private fun kg(v: Double) = if (v == Math.rint(v)) v.toLong().toString() else v.toString()
    private fun size(d: Load.DayLoad) = "${d.minutes} min at effort ${one(d.effort)} of 10, " +
        if (d.learning) "still learning your usual day." else "${times(d)}."
    private fun times(d: Load.DayLoad) = "${one(d.ratio)}x your usual day"
}
