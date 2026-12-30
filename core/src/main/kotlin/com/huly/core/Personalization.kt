package com.huly.core

enum class AppModule(val label: String, val detail: String) {
    ISLAMIC("Islamic Center", "Quran, salat, doa"),
    FINANCE("Keuangan", "Transaksi, anggaran, tabungan"),
    HEALTH("Kesehatan", "Latihan, air minum, tidur"),
    PRODUCTIVITY("Produktivitas", "Kalender, tugas, pengingat"),
    LEARNING("Belajar", "Catatan, flashcard, fokus"),
    GROWTH("Pengembangan Diri", "Kebiasaan, jurnal"),
}

/** A block on Home. [module] null means it is not tied to one. The order here is the default. */
enum class HomeSection(val label: String, val module: AppModule?) {
    WEEK("Kalender minggu ini", null),
    PRAYER("Salat berikutnya", AppModule.ISLAMIC),
    AGENDA("Tugas hari ini", AppModule.PRODUCTIVITY),
    HABITS("Kebiasaan hari ini", AppModule.GROWTH),
    SHORTCUTS("Pintasan", null),
    FINANCE("Keuangan bulan ini", AppModule.FINANCE),
    HEALTH("Air minum dan latihan", AppModule.HEALTH),
    LEARNING("Fokus dan flashcard", AppModule.LEARNING),
    READING("Lanjutkan bacaan", AppModule.ISLAMIC),
}

enum class Shortcut(val label: String, val module: AppModule) {
    TRANSACTION("Catat transaksi", AppModule.FINANCE),
    TASK("Tambah tugas", AppModule.PRODUCTIVITY),
    NOTE("Tulis catatan", AppModule.LEARNING),
    JOURNAL("Tulis jurnal", AppModule.GROWTH),
    FOCUS("Mulai fokus", AppModule.LEARNING),
    QURAN("Baca Quran", AppModule.ISLAMIC),
    WORKOUT("Latihan", AppModule.HEALTH),
}

const val MAX_SHORTCUTS = 4

data class HomeLayout(
    val order: List<HomeSection> = HomeSection.entries,
    val hidden: Set<HomeSection> = emptySet(),
    val shortcuts: List<Shortcut> =
        listOf(Shortcut.TRANSACTION, Shortcut.TASK, Shortcut.NOTE, Shortcut.JOURNAL),
) {
    /** What Home draws, leaving out hidden blocks and those of hidden modules. */
    fun visible(hiddenModules: Set<AppModule>): List<HomeSection> =
        order.filter { it !in hidden && (it.module == null || it.module !in hiddenModules) }

    fun shownShortcuts(hiddenModules: Set<AppModule>): List<Shortcut> =
        shortcuts.filter { it.module !in hiddenModules }

    /** Moves a block [by] places; a move past either end does nothing. */
    fun move(section: HomeSection, by: Int): HomeLayout {
        val from = order.indexOf(section)
        val to = from + by
        if (from < 0 || to !in order.indices) return this
        return copy(order = order.toMutableList().apply { add(to, removeAt(from)) })
    }

    fun setShown(section: HomeSection, shown: Boolean): HomeLayout =
        copy(hidden = if (shown) hidden - section else hidden + section)

    fun toggle(shortcut: Shortcut): HomeLayout = when {
        shortcut in shortcuts -> copy(shortcuts = shortcuts - shortcut)
        shortcuts.size < MAX_SHORTCUTS -> copy(shortcuts = shortcuts + shortcut)
        else -> this
    }
}

/** Names joined by commas, for storage. */
fun encodeNames(values: Collection<Enum<*>>): String = values.joinToString(",") { it.name }

private inline fun <reified T : Enum<T>> decodeNames(text: String): List<T> {
    val byName = enumValues<T>().associateBy { it.name }
    return text.split(',').mapNotNull { byName[it] }.distinct()
}

fun decodeModules(text: String?): Set<AppModule> = decodeNames<AppModule>(text.orEmpty()).toSet()

/**
 * Rebuilds a layout from stored text. A null part was never stored. Unknown names are dropped, and
 * blocks added by a later version go to the end instead of disappearing.
 */
fun decodeLayout(order: String?, hidden: String?, shortcuts: String?): HomeLayout {
    val defaults = HomeLayout()
    val stored = decodeNames<HomeSection>(order.orEmpty())
    return HomeLayout(
        order = stored + HomeSection.entries.filter { it !in stored },
        hidden = decodeNames<HomeSection>(hidden.orEmpty()).toSet(),
        shortcuts = shortcuts?.let { decodeNames<Shortcut>(it).take(MAX_SHORTCUTS) } ?: defaults.shortcuts,
    )
}
