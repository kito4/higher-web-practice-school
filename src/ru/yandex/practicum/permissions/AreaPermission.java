package ru.yandex.practicum.permissions;

import ru.yandex.practicum.auth.AccessRequest;
import ru.yandex.practicum.auth.Condition;
import ru.yandex.practicum.model.Location;
import ru.yandex.practicum.model.User;

/**
 * Абстрактный базовый класс разрешений на действия с зонами школы (вход и выход).
 * Зона null означает «любая зона»; наследники могут уточнить выбор зон в covers.
 */
public abstract class AreaPermission extends Permission {

    private final AccessRequest.Action action;
    private final Location area;

    protected AreaPermission(String name, String description, AccessRequest.Action action,
                             Location area, Condition... conditions) {
        super(name, description, conditions);
        this.action = action;
        this.area = area;
    }

    @Override
    public final boolean matches(AccessRequest request) {
        return request.getAction() == action && request.getArea() != null && covers(request.getArea());
    }

    /** Какие зоны покрывает разрешение: заданную, либо любую, если зона не указана. */
    protected boolean covers(Location target) {
        return area == null || area == target;
    }

    @Override
    public AccessRequest asRequest(User user) {
        Location target = area == null ? Location.SCHOOL_HALL : area;
        return action == AccessRequest.Action.ENTER
                ? AccessRequest.enter(user, target)
                : AccessRequest.leave(user, target);
    }
}
