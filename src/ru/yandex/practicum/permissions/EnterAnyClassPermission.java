package ru.yandex.practicum.permissions;

import ru.yandex.practicum.auth.AccessRequest;
import ru.yandex.practicum.auth.Condition;
import ru.yandex.practicum.model.Location;
import ru.yandex.practicum.model.User;

/**
 * Разрешение на вход в любой учебный класс (A–D) — «enter:class» из матрицы прав.
 */
public class EnterAnyClassPermission extends EnterAreaPermission {

    public EnterAnyClassPermission(String name, String description, Condition... conditions) {
        super(name, description, null, conditions);
    }

    @Override
    protected boolean covers(Location target) {
        return target.isClass();
    }

    /** Типовой запрос — вход в класс A. */
    @Override
    public AccessRequest asRequest(User user) {
        return AccessRequest.enter(user, Location.CLASS_A);
    }
}
