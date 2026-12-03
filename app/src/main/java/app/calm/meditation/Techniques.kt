package app.calm.meditation

const val SCALE_IN = 1f
const val SCALE_OUT = 0.4f

data class Phase(val label: String, val ms: Long, val scale: Float)

data class Technique(
    val name: String,
    val pattern: String,
    val description: String,
    val phases: List<Phase>,
)

val techniques = listOf(
    Technique(
        name = "Квадратное дыхание",
        pattern = "4 – 4 – 4 – 4",
        description = "Успокаивает и помогает сосредоточиться",
        phases = listOf(
            Phase("Вдох", 4000, SCALE_IN),
            Phase("Задержка", 4000, SCALE_IN),
            Phase("Выдох", 4000, SCALE_OUT),
            Phase("Задержка", 4000, SCALE_OUT),
        ),
    ),
    Technique(
        name = "Дыхание 4-7-8",
        pattern = "4 – 7 – 8",
        description = "Помогает уснуть и снять тревогу",
        phases = listOf(
            Phase("Вдох", 4000, SCALE_IN),
            Phase("Задержка", 7000, SCALE_IN),
            Phase("Выдох", 8000, SCALE_OUT),
        ),
    ),
    Technique(
        name = "Резонансное дыхание",
        pattern = "5,5 – 5,5",
        description = "Выравнивает пульс и снижает стресс",
        phases = listOf(
            Phase("Вдох", 5500, SCALE_IN),
            Phase("Выдох", 5500, SCALE_OUT),
        ),
    ),
    Technique(
        name = "Расслабляющее дыхание",
        pattern = "4 – 6",
        description = "Простое, подходит для начала",
        phases = listOf(
            Phase("Вдох", 4000, SCALE_IN),
            Phase("Выдох", 6000, SCALE_OUT),
        ),
    ),
    Technique(
        name = "Физиологический вздох",
        pattern = "2 + 1 – 6",
        description = "Быстро снимает острый стресс",
        phases = listOf(
            Phase("Вдох носом", 2000, 0.8f),
            Phase("Ещё короткий вдох", 1000, SCALE_IN),
            Phase("Долгий выдох", 6000, SCALE_OUT),
        ),
    ),
)
