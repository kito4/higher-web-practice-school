package ru.yandex.practicum.permissions;

import ru.yandex.practicum.auth.AccessRequest;
import ru.yandex.practicum.auth.Condition;
import ru.yandex.practicum.model.Location;

/**
 * Разрешение на выход из зоны: конкретной («leave:school») или любой (зона null).
 */
public class LeaveAreaPermission extends AreaPermission {

    public LeaveAreaPermission(String name, String description, Location area, Condition... conditions) {
        super(name, description, AccessRequest.Action.LEAVE, area, conditions);
    }
}
