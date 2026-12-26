package com.d3nver.rage.domain

/** The studies behind the coach, the day colors and the splits. Shown in the app so you can check them. */
object Science {

    enum class Source(val topic: String, val cite: String, val found: String, val limits: String, val url: String) {
        RIR_GROWTH(
            "RIR and muscle", "Refalo and others, 2024, J Sports Sci",
            "Stopping 1 to 2 reps before failure grew the thighs about as much as going to failure.",
            "18 lifters, 8 weeks.", "https://pubmed.ncbi.nlm.nih.gov/38393985/",
        ),
        RIR_DOSE(
            "RIR and muscle", "Robinson and others, 2024, Sports Med",
            "Muscle growth tends to rise as sets end closer to failure. Strength gains depend on it much less.",
            "Exploratory. RIR was estimated from how the studies were described.", "https://doi.org/10.1007/s40279-024-02069-2",
        ),
        RIR_ACCURACY(
            "Guessing RIR", "Halperin and others, 2022, Sports Med",
            "People usually have about 1 more rep left than they think. Guesses get better close to failure.",
            "Results varied a lot between studies.", "https://doi.org/10.1007/s40279-021-01559-x",
        ),
        RIR_SCALE(
            "RIR and effort", "Zourdos and others, 2016, J Strength Cond Res",
            "Gives lifting an effort scale: 10 means no reps left, 9 means one left, and so on.",
            "Tested on squats.", "https://doi.org/10.1519/JSC.0000000000001049",
        ),
        SESSION_LOAD(
            "Training load", "Foster and others, 2001, J Strength Cond Res",
            "Effort times minutes is a fair way to score how much a session took out of you.",
            "Tested on cycling and basketball. Lifting has less evidence.", "https://pubmed.ncbi.nlm.nih.gov/11708692/",
        ),
        LOAD_RATIO(
            "Training load", "Impellizzeri and others, 2020, Int J Sports Physiol Perform",
            "The popular 'acute to chronic' load ratio is not proven to prevent injuries, so Rage never predicts injuries.",
            "A critique, not an experiment.", "https://doi.org/10.1123/ijspp.2019-0864",
        ),
        RECOVERY(
            "Recovery", "Pareja-Blanco and others, 2020, J Strength Cond Res",
            "After sets to failure, above all high-rep ones, performance could still be down 48 hours later.",
            "10 men.", "https://pubmed.ncbi.nlm.nih.gov/30036284/",
        ),
        SORENESS(
            "Soreness (DOMS)", "Cheung and others, 2003, Sports Med",
            "Sore muscles can lose strength and range for a while, so hard work is best eased back in.",
            "A review of older studies.", "https://pubmed.ncbi.nlm.nih.gov/12617692/",
        ),
        OVERREACHING(
            "Doing too much", "Meeusen and others, 2013, Eur J Sport Sci",
            "A short dip after hard training is normal. A long one is a sign to back off. No single number can diagnose it.",
            "Expert consensus, mostly on endurance athletes.", "https://doi.org/10.1080/17461391.2012.730061",
        ),
        DELOAD(
            "Lighter weeks", "Coleman and others, 2024, PeerJ",
            "A full week off in the middle of a program cost no muscle, but strength gains were a little smaller.",
            "39 lifters. It tested a full stop, not a lighter week.", "https://doi.org/10.7717/peerj.16777",
        ),
        PROGRESSION(
            "Adding weight", "ACSM position stand, 2009, Med Sci Sports Exerc",
            "When you can do 1 to 2 reps more than planned, add 2 to 10 percent.",
            "ACSM published a newer stand in 2026.", "https://doi.org/10.1249/MSS.0b013e3181915670",
        ),
        REPS_OR_LOAD(
            "Adding reps", "Plotkin and others, 2022, PeerJ",
            "Adding reps or adding weight both build muscle.",
            "8 weeks, legs only.", "https://doi.org/10.7717/peerj.14142",
        ),
        VOLUME(
            "Weekly sets", "Pelland and others, 2026, Sports Med",
            "More weekly sets grow more muscle, but each extra set adds less. A set counts half for the helper muscles.",
            "Averages over 67 studies. People differ.", "https://doi.org/10.1007/s40279-025-02344-w",
        ),
        VOLUME_RANGE(
            "Weekly sets", "Baz-Valle and others, 2022, J Hum Kinet",
            "12 to 20 weekly sets per muscle is a good range for trained young men.",
            "Only 6 studies pooled.", "https://doi.org/10.2478/hukin-2022-0017",
        ),
        SPLITS(
            "Which split is best", "Ramos-Campo and others, 2024, J Strength Cond Res",
            "Split and full-body training gave the same muscle and strength when the weekly sets were equal.",
            "14 studies, 392 people.", "https://pubmed.ncbi.nlm.nih.gov/38595233/",
        ),
        BODYWEIGHT(
            "Training without a gym", "Kikuchi and Nakazato, 2017, J Exerc Sci Fit",
            "Push-ups set to the same load as a light bench press grew chest and triceps about as much.",
            "18 men, 8 weeks. Biceps grew only in the bench press group.", "https://pubmed.ncbi.nlm.nih.gov/29541130/",
        ),
        BODYWEIGHT_STEPS(
            "Harder versions", "Kotarsky and others, 2018, J Strength Cond Res",
            "Moving to harder push-up versions raised bench press strength, like bench pressing did.",
            "23 men, 4 weeks. Muscle size did not change in either group.", "https://pubmed.ncbi.nlm.nih.gov/29466268/",
        ),
        TIME_OFF(
            "Time off", "Halonen and others, 2024, Scand J Med Sci Sports",
            "After 10 weeks off, lost strength and size came back quickly.",
            "55 people who were new to lifting.", "https://pubmed.ncbi.nlm.nih.gov/39364857/",
        ),
        PROTEIN(
            "Protein", "Morton and others, 2018, Br J Sports Med",
            "Protein helps lifters build muscle up to about 1.6 g per kg of bodyweight a day.",
            "An average. Some people do well with more.", "https://doi.org/10.1136/bjsports-2017-097608",
        ),
        RHABDO(
            "Warning signs", "CDC and NIOSH, rhabdomyolysis",
            "Severe pain, dark cola-colored urine or unusual weakness after exercise needs a doctor right away.",
            "Rare, but it can start days later.", "https://www.cdc.gov/niosh/rhabdo/signs-symptoms/index.html",
        ),
    }
}
