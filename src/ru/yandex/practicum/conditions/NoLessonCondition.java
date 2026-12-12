package ru.yandex.practicum.conditions;

import ru.yandex.practicum.auth.AccessRequest;
import ru.yandex.practicum.auth.Condition;
import ru.yandex.practicum.auth.SchoolEnvironment;
import ru.yandex.practicum.model.Location;

/**
 * Урок в классе ещё не начался: кто опоздал, в класс не заходит.
 */
public class NoLessonCondition extends Condition {

    public NoLessonCondition() {
        super("урок в классе ещё не начался");
    }

    @Override
    public boolean isSatisfied(SchoolEnvironment env, AccessRequest request) {
        Location target = request.getArea();
        return target != null && target.isClass() && !env.isLessonOngoing(target.classLetter());
    }
}
