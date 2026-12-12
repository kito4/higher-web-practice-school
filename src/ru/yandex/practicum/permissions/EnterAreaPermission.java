package ru.yandex.practicum.permissions;

import ru.yandex.practicum.auth.AccessRequest;
import ru.yandex.practicum.auth.Condition;
import ru.yandex.practicum.model.Location;
import ru.yandex.practicum.model.User;

/**
 * Разрешение на вход в зону: конкретную (школа, учительская...) или любую (зона null).
 */
public class EnterAreaPermission extends AreaPermission {

    public EnterAreaPermission(String name, String description, Location area, Condition... conditions) {
        super(name, description, AccessRequest.Action.ENTER, area, conditions);
    }
}
