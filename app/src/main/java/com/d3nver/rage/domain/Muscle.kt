package com.d3nver.rage.domain

/**
 * Every muscle the app has an animation for. The ones with a [parent] are parts of a
 * bigger muscle that isolation work can aim at; their sets count for the parent.
 */
enum class Muscle(val label: String, val parent: Muscle? = null) {
    Chest("Chest"),
    Shoulders("Shoulders"),
    Biceps("Biceps"),
    Triceps("Triceps"),
    Forearms("Forearms"),
    Abs("Abs"),
    Traps("Traps"),
    Lats("Lats"),
    LowerBack("Lower back"),
    Glutes("Glutes"),
    Quads("Quads"),
    Hamstrings("Hamstrings"),
    Calves("Calves"),

    UpperChest("Upper chest", Chest),
    LowerChest("Lower chest", Chest),
    FrontDelts("Front delts", Shoulders),
    SideDelts("Side delts", Shoulders),
    RearDelts("Rear delts", Shoulders),
    TricepsLong("Triceps, long head", Triceps),
    Obliques("Obliques", Abs),
    MidBack("Mid back"),
    Adductors("Inner thighs"),
    SideGlutes("Side glutes", Glutes),
    Shins("Shins"),
    Soleus("Lower calves", Calves),
    Neck("Neck");

    /** The big muscle this one belongs to, or itself. */
    val main: Muscle get() = parent ?: this
}
