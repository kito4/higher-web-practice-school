package ru.yandex.practicum.conditions;

import ru.yandex.practicum.auth.AccessRequest;
import ru.yandex.practicum.auth.Condition;
import ru.yandex.practicum.auth.SchoolEnvironment;
import ru.yandex.practicum.model.Location;

/**
 * Запрошенный класс — тот, в котором учится сам пользователь.
 */
public class OwnClassCondition extends Condition {

    public OwnClassCondition() {
        super("это класс самого ученика");
    }

    @Override
    public boolean isSatisfied(SchoolEnvironment env, AccessRequest request) {
        Location target = request.getArea();
        Character ownClass = request.getUser().getSchoolClass();
        return target != null && target.isClass() && ownClass != null && ownClass.equals(target.classLetter());
    }
}
