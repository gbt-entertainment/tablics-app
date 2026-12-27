package com.example.ui.theme

data class LessonIconItem(
    val id: String,
    val emoji: String,
    val name: String
)

object LessonThemeHelper {

    val availableIcons: List<LessonIconItem> = listOf(
        LessonIconItem("book", "📚", "Книга"),
        LessonIconItem("math", "📐", "Математика"),
        LessonIconItem("physics", "⚡", "Физика"),
        LessonIconItem("chemistry", "🧪", "Химия"),
        LessonIconItem("biology", "🌿", "Биология"),
        LessonIconItem("language", "🌐", "Языки"),
        LessonIconItem("literature", "📖", "Литература"),
        LessonIconItem("history", "🏛️", "История"),
        LessonIconItem("geography", "🌍", "География"),
        LessonIconItem("computer", "💻", "Информатика"),
        LessonIconItem("art", "🎨", "Искусство"),
        LessonIconItem("music", "🎵", "Музыка"),
        LessonIconItem("sports", "⚽", "Физкультура"),
        LessonIconItem("exam", "📝", "Экзамен"),
        LessonIconItem("star", "⭐", "Особое")
    )

    val availableColors: List<String> = listOf(
        "#4F46E5", // Indigo
        "#06B6D4", // Cyan
        "#10B981", // Emerald
        "#F59E0B", // Amber
        "#EF4444", // Red/Rose
        "#8B5CF6", // Purple
        "#EC4899", // Pink
        "#3B82F6", // Royal Blue
        "#F97316", // Orange
        "#14B8A6", // Teal
        "#6366F1", // Violet
        "#84CC16"  // Lime
    )

    fun getIconEmoji(id: String): String {
        return availableIcons.find { it.id == id }?.emoji ?: "📚"
    }

    fun guessThemeForSubject(subject: String): Pair<String, String> {
        val s = subject.lowercase().replace("\u0307", "")
        return when {
            s.contains("матем") || s.contains("алгебр") || s.contains("геометр") ||
                s.contains("math") || s.contains("riyaz") || s.contains("cəbr") || s.contains("həndəs") ->
                Pair("#4F46E5", "math")
            s.contains("физик") || s.contains("physics") || s.contains("fizik") ->
                Pair("#F97316", "physics")
            s.contains("хим") || s.contains("chem") || s.contains("kimya") ->
                Pair("#EC4899", "chemistry")
            s.contains("биолог") || s.contains("природ") || s.contains("bio") ||
                s.contains("biolog") || s.contains("təbiət") ->
                Pair("#84CC16", "biology")
            s.contains("литерат") || s.contains("чтен") || s.contains("книг") ||
                s.contains("lit") || s.contains("ədəbiyyat") || s.contains("oxu") ->
                Pair("#10B981", "literature")
            s.contains("язык") || s.contains("англ") || s.contains("русск") || s.contains("lang") ||
                s.contains("dil") || s.contains("ingilis") || s.contains("azər") ->
                Pair("#06B6D4", "language")
            s.contains("истор") || s.contains("history") || s.contains("tarix") ->
                Pair("#F59E0B", "history")
            s.contains("географ") || s.contains("geography") || s.contains("coğraf") ->
                Pair("#14B8A6", "geography")
            s.contains("информ") || s.contains("компьют") || s.contains("робот") || s.contains("код") ||
                s.contains("info") || s.contains("comp") || s.contains("informat") ->
                Pair("#8B5CF6", "computer")
            s.contains("физкульт") || s.contains("спорт") || s.contains("sport") ||
                s.contains("idman") || s.contains("bədən") ->
                Pair("#EF4444", "sports")
            s.contains("музык") || s.contains("music") || s.contains("musiq") ->
                Pair("#F97316", "music")
            s.contains("изо") || s.contains("рис") || s.contains("art") ||
                s.contains("rəsm") || s.contains("təsvir") ->
                Pair("#EC4899", "art")
            else ->
                Pair("#6366F1", "book")
        }
    }
}
