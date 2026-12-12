package ru.yandex.practicum.conditions;

import ru.yandex.practicum.auth.AccessRequest;
import ru.yandex.practicum.auth.Condition;
import ru.yandex.practicum.auth.SchoolEnvironment;
import ru.yandex.practicum.model.Location;

/**
 * В учебном классе есть свободные места (вместимость — SchoolEnvironment.MAX_CLASS_CAPACITY).
 */
public class ClassNotFullCondition extends Condition {

    public ClassNotFullCondition() {
        super("в классе есть свободные места");
    }

    @Override
    public boolean isSatisfied(SchoolEnvironment env, AccessRequest request) {
        Location target = request.getArea();
        return target != null && target.isClass()
                && env.countIn(target) < SchoolEnvironment.MAX_CLASS_CAPACITY;
    }
}
