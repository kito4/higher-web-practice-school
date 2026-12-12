package ru.yandex.practicum.permissions;

import ru.yandex.practicum.auth.AccessRequest;
import ru.yandex.practicum.auth.Condition;

/**
 * Разрешение на просмотр данных (например, журнала).
 */
public class WatchDataPermission extends DataPermission {

    public WatchDataPermission(String name, String description, String data, Condition... conditions) {
        super(name, description, AccessRequest.Action.WATCH, data, conditions);
    }
}
