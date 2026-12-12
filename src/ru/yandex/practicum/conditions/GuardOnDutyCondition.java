package ru.yandex.practicum.conditions;

import ru.yandex.practicum.auth.AccessRequest;
import ru.yandex.practicum.auth.Condition;
import ru.yandex.practicum.auth.SchoolEnvironment;

/**
 * В школе дежурит охрана.
 */
public class GuardOnDutyCondition extends Condition {

    public GuardOnDutyCondition() {
        super("в школе дежурит охрана");
    }

    @Override
    public boolean isSatisfied(SchoolEnvironment env, AccessRequest request) {
        return env.isGuardOnDuty();
    }
}
