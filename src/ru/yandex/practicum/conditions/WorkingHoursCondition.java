package ru.yandex.practicum.conditions;

import ru.yandex.practicum.auth.AccessRequest;
import ru.yandex.practicum.auth.Condition;
import ru.yandex.practicum.auth.SchoolEnvironment;

/**
 * Сейчас рабочее время школы: с WORK_DAY_START до WORK_DAY_END.
 */
public class WorkingHoursCondition extends Condition {

    public WorkingHoursCondition() {
        super("сейчас рабочее время школы");
    }

    @Override
    public boolean isSatisfied(SchoolEnvironment env, AccessRequest request) {
        return env.isWorkingHours();
    }
}
