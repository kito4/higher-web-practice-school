package ru.yandex.practicum.conditions;

import ru.yandex.practicum.auth.AccessRequest;
import ru.yandex.practicum.auth.Condition;
import ru.yandex.practicum.auth.SchoolEnvironment;

/**
 * Где находится директор: в своём кабинете или вне его.
 * Это те самые «данные о нахождении или отсутствии директора в кабинете»,
 * которые ищет в списке условий разрешение DirectorRoomAccessAllowed.
 */
public class DirectorPresenceCondition extends Condition {

    private final boolean requiredInCabin;

    /** @param requiredInCabin true — директор должен быть в кабинете, false — его там быть не должно. */
    public DirectorPresenceCondition(boolean requiredInCabin) {
        super(requiredInCabin ? "директор находится в кабинете" : "директора нет в кабинете");
        this.requiredInCabin = requiredInCabin;
    }

    /** Директор должен быть в кабинете. */
    public static DirectorPresenceCondition inCabin() {
        return new DirectorPresenceCondition(true);
    }

    /** Директора не должно быть в кабинете. */
    public static DirectorPresenceCondition absent() {
        return new DirectorPresenceCondition(false);
    }

    @Override
    public boolean isSatisfied(SchoolEnvironment env, AccessRequest request) {
        return env.isDirectorInCabin() == requiredInCabin;
    }
}
