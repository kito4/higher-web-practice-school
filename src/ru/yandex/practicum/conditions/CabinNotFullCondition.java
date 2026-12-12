package ru.yandex.practicum.conditions;

import ru.yandex.practicum.auth.AccessRequest;
import ru.yandex.practicum.auth.Condition;
import ru.yandex.practicum.auth.SchoolEnvironment;
import ru.yandex.practicum.model.Location;

/**
 * В кабинете директора есть свободное место (не больше одного посетителя одновременно).
 */
public class CabinNotFullCondition extends Condition {

    public CabinNotFullCondition() {
        super("в кабинете директора есть свободное место");
    }

    @Override
    public boolean isSatisfied(SchoolEnvironment env, AccessRequest request) {
        return env.countIn(Location.OWL_CABIN) < SchoolEnvironment.CABIN_CAPACITY;
    }
}
