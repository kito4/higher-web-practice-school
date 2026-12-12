package ru.yandex.practicum.permissions;

import ru.yandex.practicum.SecureDatabase;
import ru.yandex.practicum.auth.AccessRequest;
import ru.yandex.practicum.auth.Condition;
import ru.yandex.practicum.model.User;

/**
 * Абстрактный базовый класс разрешений на действия с данными (просмотр и редактирование).
 * Название данных null означает «любые данные».
 */
public abstract class DataPermission extends Permission {

    private final AccessRequest.Action action;
    private final String data;

    protected DataPermission(String name, String description, AccessRequest.Action action,
                             String data, Condition... conditions) {
        super(name, description, conditions);
        this.action = action;
        this.data = data;
    }

    @Override
    public final boolean matches(AccessRequest request) {
        return request.getAction() == action && (data == null || data.equals(request.getData()));
    }

    @Override
    public AccessRequest asRequest(User user) {
        String target = data == null ? SecureDatabase.DATA[0] : data;
        return action == AccessRequest.Action.WATCH
                ? AccessRequest.watch(user, target)
                : AccessRequest.edit(user, target);
    }
}
