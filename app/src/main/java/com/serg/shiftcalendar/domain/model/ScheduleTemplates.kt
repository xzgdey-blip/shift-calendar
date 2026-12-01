package com.serg.shiftcalendar.domain.model

object ScheduleTemplates {
    data class Template(val name: String, val cycleNames: List<String>)

    val all = listOf(
        Template("2 через 2", listOf("День","День","Выходной","Выходной")),
        Template("Сутки-трое", listOf("Ночь","Выходной","Выходной","Выходной")),
        Template("День-ночь-2 вых.", listOf("День","Ночь","Выходной","Выходной")),
        Template("5/2", listOf("День","День","День","День","День","Выходной","Выходной")),
        Template("6/1", listOf("День","День","День","День","День","День","Выходной")),
        Template("3/3", listOf("День","День","День","Выходной","Выходной","Выходной")),
        Template("1/3", listOf("День","Выходной","Выходной","Выходной")),
        Template("Ночь 2/2", listOf("Ночь","Ночь","Выходной","Выходной")),
        Template("Неделя/неделя", listOf("День","День","День","День","День","День","День","Выходной","Выходной","Выходной","Выходной","Выходной","Выходной","Выходной"))
    )

    val defaultShiftTypes = listOf(
        ShiftType(0, "День", 0xFF4CAF50.toInt(), "Д"),
        ShiftType(0, "Ночь", 0xFF2196F3.toInt(), "Н"),
        ShiftType(0, "Вечер", 0xFFFF9800.toInt(), "В"),
        ShiftType(0, "Утро", 0xFFFFEB3B.toInt(), "У"),
        ShiftType(0, "Выходной", 0xFF9E9E9E.toInt(), "Вых"),
        ShiftType(0, "Отпуск", 0xFF00BCD4.toInt(), "О")
    )
}
