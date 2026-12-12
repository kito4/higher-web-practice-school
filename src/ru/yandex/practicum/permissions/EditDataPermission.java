package ru.yandex.practicum.permissions;

import ru.yandex.practicum.auth.AccessRequest;
import ru.yandex.practicum.auth.Condition;

/**
 * Разрешение на редактирование данных (например, журнала).
 */
public class EditDataPermission extends DataPermission {

    public EditDataPermission(String name, String description, String data, Condition... conditions) {
        super(name, description, AccessRequest.Action.EDIT, data, conditions);
    }
}
