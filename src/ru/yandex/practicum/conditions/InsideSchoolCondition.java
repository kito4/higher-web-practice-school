package ru.yandex.practicum.conditions;

import ru.yandex.practicum.auth.AccessRequest;
import ru.yandex.practicum.auth.Condition;
import ru.yandex.practicum.auth.SchoolEnvironment;

/**
 * Пользователь находится в здании школы: в помещениях можно оказаться,
 * только уже войдя в школу.
 */
public class InsideSchoolCondition extends Condition {

    public InsideSchoolCondition() {
        super("пользователь находится в школе");
    }

    @Override
    public boolean isSatisfied(SchoolEnvironment env, AccessRequest request) {
        return env.isInside(request.getUser().getLogin());
    }
}
