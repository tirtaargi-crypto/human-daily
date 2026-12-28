package com.huly.core

import java.time.LocalDate

enum class FitnessLevel(val label: String) { BEGINNER("Pemula"), INTERMEDIATE("Menengah"), ADVANCED("Lanjutan") }

enum class AgeGroup(val label: String) { TEEN("13-17"), ADULT("18-59"), SENIOR("60+") }

/** Something the user wants to spare. JUMP means no jumping at all. */
enum class BodyArea(val label: String) {
    KNEE("Lutut"), WRIST("Pergelangan"), SHOULDER("Bahu"), BACK("Punggung bawah"), JUMP("Tanpa lompat")
}

enum class Pattern(val label: String) {
    WARMUP("Pemanasan"), LEGS("Kaki"), PUSH("Dorong"), PULL("Punggung"), CORE("Inti"),
    CARDIO("Kardio"), BALANCE("Keseimbangan"), COOLDOWN("Pendinginan")
}

data class Exercise(
    val id: String,
    val name: String,
    val pattern: Pattern,
    val level: FitnessLevel,
    /** True when the target is seconds, false when it is repetitions. */
    val timed: Boolean,
    val stresses: Set<BodyArea>,
    val steps: List<String>,
    val caution: String,
)

private fun move(
    id: String, name: String, pattern: Pattern, level: FitnessLevel, timed: Boolean,
    vararg stresses: BodyArea, steps: String, caution: String,
) = Exercise(id, name, pattern, level, timed, stresses.toSet(), steps.split("|"), caution)

private val B = FitnessLevel.BEGINNER
private val I = FitnessLevel.INTERMEDIATE
private val A = FitnessLevel.ADVANCED

/** Equipment-free movements. A chair, table or wall is the most that is needed. */
val EXERCISES: List<Exercise> = listOf(
    move("march", "Jalan di tempat", Pattern.WARMUP, B, true,
        steps = "Berdiri tegak|Angkat kaki bergantian dengan santai|Ayunkan lengan mengikuti langkah",
        caution = "Mulai pelan, napas tetap teratur."),
    move("arm-circle", "Putaran bahu", Pattern.WARMUP, B, true,
        steps = "Berdiri rileks|Putar bahu ke belakang|Ganti arah di tengah waktu",
        caution = "Jaga gerakan kecil bila bahu terasa kaku."),
    move("hip-circle", "Putaran pinggul", Pattern.WARMUP, B, true,
        steps = "Kaki selebar bahu, tangan di pinggang|Putar pinggul perlahan|Ganti arah di tengah waktu",
        caution = "Lutut sedikit lentur, jangan dikunci."),

    move("sit-stand", "Duduk-berdiri dari kursi", Pattern.LEGS, B, false,
        steps = "Duduk di ujung kursi yang kokoh|Berdiri dengan mendorong lewat tumit|Duduk kembali perlahan",
        caution = "Pastikan kursi tidak bisa bergeser."),
    move("glute-bridge", "Glute bridge", Pattern.LEGS, B, false,
        steps = "Telentang, lutut ditekuk, telapak di lantai|Angkat pinggul sampai lurus dengan paha|Turunkan perlahan",
        caution = "Dorong lewat tumit, jangan melengkungkan pinggang."),
    move("calf-raise", "Jinjit", Pattern.LEGS, B, false,
        steps = "Berdiri dekat dinding untuk pegangan|Angkat tumit setinggi mungkin|Turunkan perlahan",
        caution = "Jangan memantul di posisi bawah."),
    move("squat", "Squat", Pattern.LEGS, I, false, BodyArea.KNEE,
        steps = "Kaki selebar bahu|Dorong pinggul ke belakang lalu tekuk lutut|Berdiri dengan mendorong lewat tumit",
        caution = "Lutut searah jari kaki, punggung tetap netral."),
    move("reverse-lunge", "Lunge mundur", Pattern.LEGS, I, false, BodyArea.KNEE,
        steps = "Berdiri tegak|Langkahkan satu kaki ke belakang dan turun|Dorong kaki depan untuk kembali, ganti sisi",
        caution = "Turun sedalam yang nyaman saja."),
    move("single-bridge", "Glute bridge satu kaki", Pattern.LEGS, A, false, BodyArea.BACK,
        steps = "Posisi glute bridge, satu kaki lurus|Angkat pinggul dengan satu tumit|Turunkan, lalu ganti sisi",
        caution = "Jaga panggul tetap sejajar."),
    move("jump-squat", "Squat lompat", Pattern.LEGS, A, false, BodyArea.KNEE, BodyArea.JUMP,
        steps = "Turun ke posisi squat|Lompat ringan ke atas|Mendarat lembut dan langsung turun",
        caution = "Mendarat dengan lutut lentur. Hentikan bila sendi nyeri."),

    move("palm-press", "Tekan telapak di dada", Pattern.PUSH, B, true,
        steps = "Satukan telapak di depan dada|Tekan kuat-kuat kedua telapak|Tahan sambil tetap bernapas",
        caution = "Jangan menahan napas."),
    move("wall-pushup", "Push-up dinding", Pattern.PUSH, B, false, BodyArea.WRIST,
        steps = "Telapak di dinding setinggi bahu|Tekuk siku, dekatkan dada ke dinding|Dorong kembali",
        caution = "Badan tetap lurus dari kepala ke tumit."),
    move("incline-pushup", "Push-up miring", Pattern.PUSH, I, false, BodyArea.WRIST, BodyArea.SHOULDER,
        steps = "Telapak di tepi meja yang kokoh|Turunkan dada ke tepi meja|Dorong sampai lengan lurus",
        caution = "Pastikan meja tidak bisa bergeser."),
    move("pushup", "Push-up", Pattern.PUSH, A, false, BodyArea.WRIST, BodyArea.SHOULDER,
        steps = "Posisi plank dengan tangan selebar bahu|Turunkan dada dengan siku sekitar 45 derajat|Dorong ke atas",
        caution = "Pinggul jangan turun. Gunakan versi lutut bila bentuk mulai rusak."),

    move("scapula", "Tarik belikat", Pattern.PULL, B, false,
        steps = "Berdiri tegak, siku ditekuk di sisi badan|Tarik siku ke belakang, rapatkan belikat|Lepaskan perlahan",
        caution = "Bahu jangan terangkat ke telinga."),
    move("prone-y", "Angkat lengan Y telungkup", Pattern.PULL, I, false, BodyArea.SHOULDER,
        steps = "Telungkup, lengan membentuk huruf Y|Angkat lengan sedikit dari lantai|Turunkan perlahan",
        caution = "Kepala tetap sejajar punggung."),
    move("superman", "Superman", Pattern.PULL, I, false, BodyArea.BACK,
        steps = "Telungkup, lengan lurus ke depan|Angkat lengan dan kaki sedikit|Tahan sejenak lalu turunkan",
        caution = "Angkat rendah saja, jangan menghentak."),

    move("dead-bug", "Dead bug", Pattern.CORE, B, false,
        steps = "Telentang, lengan ke atas, lutut 90 derajat|Turunkan lengan dan kaki berlawanan|Kembali, ganti sisi",
        caution = "Pinggang tetap menempel lantai."),
    move("bird-dog", "Bird dog", Pattern.CORE, B, false, BodyArea.WRIST,
        steps = "Posisi merangkak|Luruskan lengan dan kaki berlawanan|Kembali, ganti sisi",
        caution = "Panggul jangan berputar."),
    move("plank", "Plank siku", Pattern.CORE, I, true, BodyArea.SHOULDER, BodyArea.BACK,
        steps = "Bertumpu pada siku dan ujung kaki|Kencangkan perut dan bokong|Tahan",
        caution = "Berhenti bila pinggang mulai turun."),
    move("hollow", "Hollow hold", Pattern.CORE, A, true, BodyArea.BACK,
        steps = "Telentang, tekan pinggang ke lantai|Angkat bahu dan kaki sedikit|Tahan",
        caution = "Tekuk lutut bila pinggang terangkat."),

    move("high-knee", "Jalan lutut tinggi", Pattern.CARDIO, B, true,
        steps = "Berdiri tegak|Angkat lutut setinggi pinggul bergantian|Percepat sesuai kemampuan",
        caution = "Masih bisa berbicara berarti tempo sudah pas."),
    move("step-jack", "Step jack", Pattern.CARDIO, B, true,
        steps = "Berdiri rapat|Langkahkan satu kaki ke samping sambil mengangkat lengan|Kembali, ganti sisi",
        caution = "Turunkan lengan sebagian bila bahu lelah."),
    move("jumping-jack", "Jumping jack", Pattern.CARDIO, I, true, BodyArea.KNEE, BodyArea.JUMP,
        steps = "Berdiri rapat|Lompat membuka kaki sambil mengangkat lengan|Lompat kembali",
        caution = "Mendarat di bagian depan telapak."),
    move("climber", "Mountain climber", Pattern.CARDIO, A, true, BodyArea.WRIST, BodyArea.SHOULDER,
        steps = "Posisi plank tangan lurus|Tarik lutut ke dada bergantian|Jaga irama",
        caution = "Bahu tetap di atas pergelangan."),

    move("one-leg", "Berdiri satu kaki", Pattern.BALANCE, B, true,
        steps = "Berdiri di dekat dinding atau kursi|Angkat satu kaki|Ganti sisi di tengah waktu",
        caution = "Pegang penyangga kapan pun perlu."),
    move("heel-toe", "Jalan tumit-jari", Pattern.BALANCE, B, true,
        steps = "Berjalan di garis lurus|Tempelkan tumit ke ujung jari kaki belakang|Lihat ke depan",
        caution = "Berjalanlah di sepanjang dinding."),

    move("hamstring", "Peregangan paha belakang", Pattern.COOLDOWN, B, true,
        steps = "Duduk di tepi kursi, satu kaki lurus|Condongkan badan dari pinggul|Ganti sisi di tengah waktu",
        caution = "Rasakan tarikan ringan, bukan nyeri."),
    move("chest-stretch", "Peregangan dada", Pattern.COOLDOWN, B, true,
        steps = "Kaitkan tangan di belakang punggung|Buka dada perlahan|Tahan sambil bernapas",
        caution = "Jangan memaksakan rentang gerak."),
    move("breathing", "Napas perut", Pattern.COOLDOWN, B, true,
        steps = "Duduk atau telentang nyaman|Tarik napas 4 hitungan, perut mengembang|Hembuskan 6 hitungan",
        caution = "Kembali ke napas biasa bila pusing."),
)

data class HealthProfile(
    val age: AgeGroup = AgeGroup.ADULT,
    val level: FitnessLevel = FitnessLevel.BEGINNER,
    val minutes: Int = 20,
    val limitations: Set<BodyArea> = emptySet(),
)

enum class Effort(val label: String) { EASY("Ringan"), RIGHT("Pas"), HARD("Berat") }

data class WorkoutLog(
    val id: Long,
    val date: LocalDate,
    val minutes: Int,
    val exercises: Int,
    val sets: Int,
    val effort: Effort,
)

data class PlannedExercise(val exercise: Exercise, val sets: Int, val amount: Int, val restSeconds: Int)

data class Workout(val items: List<PlannedExercise>, val advice: String?, val recovery: Boolean) {
    val minutes: Int get() = (items.sumOf { seconds(it) } + 59) / 60
}

private const val SECONDS_PER_REP = 3

private fun seconds(item: PlannedExercise): Int =
    item.sets * ((if (item.exercise.timed) item.amount else item.amount * SECONDS_PER_REP) + item.restSeconds)

private fun blocked(profile: HealthProfile): Set<BodyArea> =
    if (profile.age == AgeGroup.SENIOR) profile.limitations + BodyArea.JUMP else profile.limitations

private fun cap(profile: HealthProfile): FitnessLevel =
    if (profile.age == AgeGroup.ADULT) profile.level else minOf(profile.level, FitnessLevel.INTERMEDIATE)

private fun allowed(exercise: Exercise, profile: HealthProfile): Boolean =
    exercise.level <= cap(profile) && exercise.stresses.none { it in blocked(profile) }

/** Other movements of the same kind that are safe for this profile. */
fun alternatives(exercise: Exercise, profile: HealthProfile): List<Exercise> =
    EXERCISES.filter { it.pattern == exercise.pattern && it.id != exercise.id && allowed(it, profile) }

private fun slots(profile: HealthProfile): List<Pattern> {
    val base = when {
        profile.minutes <= 10 -> listOf(Pattern.LEGS, Pattern.PUSH, Pattern.CORE)
        profile.minutes <= 20 -> listOf(Pattern.LEGS, Pattern.PUSH, Pattern.PULL, Pattern.CORE, Pattern.CARDIO)
        else -> listOf(
            Pattern.LEGS, Pattern.PUSH, Pattern.PULL, Pattern.CORE, Pattern.CARDIO, Pattern.LEGS, Pattern.CORE,
        )
    }
    val main = if (profile.age == AgeGroup.SENIOR) base + Pattern.BALANCE else base
    return listOf(Pattern.WARMUP) + main + Pattern.COOLDOWN
}

/** Consecutive training days that end yesterday. */
private fun streakBefore(days: Set<LocalDate>, today: LocalDate): Int =
    generateSequence(today.minusDays(1)) { it.minusDays(1) }.takeWhile { it in days }.count()

/**
 * Builds today's session from the profile and what was actually trained before.
 * The same inputs always give the same plan, and it changes as sessions are logged.
 */
fun buildWorkout(profile: HealthProfile, history: List<WorkoutLog>, today: LocalDate): Workout {
    val recent = history.sortedWith(compareByDescending<WorkoutLog> { it.date }.thenByDescending { it.id })
    val days = recent.map { it.date }.toSet()
    val trainedToday = today in days
    val streak = streakBefore(days, today)
    val recovery = trainedToday || streak >= 3
    // Sessions logged today must not reshuffle today's plan.
    val earlier = recent.filter { it.date < today }

    val rest = when {
        profile.age == AgeGroup.SENIOR -> 60
        cap(profile) == FitnessLevel.BEGINNER -> 60
        cap(profile) == FitnessLevel.INTERMEDIATE -> 45
        else -> 30
    }
    val baseSets = if (cap(profile) == FitnessLevel.BEGINNER) 2 else 3
    val sets = if (streak >= 1) baseSets - 1 else baseSets
    val step = when {
        earlier.firstOrNull()?.effort == Effort.HARD -> -1
        earlier.size >= 2 && earlier.take(2).all { it.effort == Effort.EASY } -> 1
        else -> 0
    }
    val reps = when (cap(profile)) {
        FitnessLevel.BEGINNER -> 8
        FitnessLevel.INTERMEDIATE -> 12
        FitnessLevel.ADVANCED -> 15
    } + step * 2
    val hold = when (cap(profile)) {
        FitnessLevel.BEGINNER -> 20
        FitnessLevel.INTERMEDIATE -> 30
        FitnessLevel.ADVANCED -> 40
    } + step * 5

    val wanted = if (recovery) {
        listOf(Pattern.WARMUP, Pattern.BALANCE, Pattern.COOLDOWN, Pattern.COOLDOWN)
    } else {
        slots(profile)
    }
    val used = mutableSetOf<String>()
    val items = wanted.mapNotNull { pattern ->
        val pool = EXERCISES.filter { it.pattern == pattern && it.id !in used && allowed(it, profile) }
        if (pool.isEmpty()) return@mapNotNull null
        // Stay within one level of the hardest option, so advanced users are not given only the easiest.
        val top = pool.maxOf { it.level.ordinal }
        val near = pool.filter { it.level.ordinal >= top - 1 }
        val chosen = near[(earlier.size + used.size) % near.size]
        used += chosen.id
        val gentle = pattern == Pattern.WARMUP || pattern == Pattern.COOLDOWN
        PlannedExercise(
            chosen,
            sets = if (gentle || recovery) 1 else sets.coerceAtLeast(1),
            amount = when {
                gentle -> 40
                chosen.timed -> hold
                else -> reps
            },
            restSeconds = if (gentle) 10 else rest,
        )
    }

    // Trim sets first, then movements, until the plan fits the time the user has.
    val fitted = items.toMutableList()
    val budget = profile.minutes * 60
    while (fitted.sumOf { seconds(it) } > budget) {
        val index = fitted.indexOfLast { it.sets > 1 }
        if (index >= 0) {
            fitted[index] = fitted[index].copy(sets = fitted[index].sets - 1)
        } else {
            val extra = fitted.indexOfLast {
                it.exercise.pattern != Pattern.WARMUP && it.exercise.pattern != Pattern.COOLDOWN
            }
            if (extra < 0) break
            fitted.removeAt(extra)
        }
    }

    val advice = when {
        trainedToday -> "Sudah latihan hari ini. Cukup pemulihan ringan."
        streak >= 3 -> "$streak hari berturut-turut. Beri tubuh waktu pulih."
        streak >= 1 -> "Kemarin sudah latihan, jumlah set dikurangi."
        step < 0 -> "Sesi terakhir terasa berat, target diturunkan."
        step > 0 -> "Dua sesi terakhir ringan, target dinaikkan."
        else -> null
    }
    return Workout(fitted, advice, recovery)
}

/** Time asleep in minutes, both given as minutes after midnight. */
fun sleepMinutes(bed: Int, wake: Int): Int = (wake - bed + 24 * 60) % (24 * 60)
