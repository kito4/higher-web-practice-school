package ru.yandex.practicum.conditions;

import ru.yandex.practicum.auth.AccessRequest;
import ru.yandex.practicum.auth.Condition;
import ru.yandex.practicum.auth.SchoolEnvironment;

/**
 * Рядом с учеником находится кто-то из его родителей — он уже в школе.
 */
public class GuardianInSchoolCondition extends Condition {

    public GuardianInSchoolCondition() {
        super("родитель ученика находится в школе");
    }

    @Override
    public boolean isSatisfied(SchoolEnvironment env, AccessRequest request) {
        for (String guardian : request.getUser().getGuardians()) {
            if (env.isInside(guardian)) {
                return true;
            }
        }
        return false;
    }
}
