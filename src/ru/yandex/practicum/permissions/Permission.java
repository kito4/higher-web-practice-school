package ru.yandex.practicum.permissions;

import ru.yandex.practicum.auth.AccessCheck;
import ru.yandex.practicum.auth.AccessRequest;
import ru.yandex.practicum.auth.Condition;
import ru.yandex.practicum.auth.SchoolEnvironment;
import ru.yandex.practicum.model.User;

import java.util.ArrayList;
import java.util.List;

/**
 * Разрешение — абстрактный базовый класс иерархии. Отвечает на два вопроса:
 * 1) matches — покрывает ли оно запрос (действие и цель);
 * 2) denialReason — выполнены ли все его условия в окружении школы.
 * Список условий можно расширить при проверке — так работает единый метод
 * authorize(user, permission, conditions).
 */
public abstract class Permission implements AccessCheck {

    private final String name;
    private final String description;
    private final List<Condition> conditions;

    protected Permission(String name, String description, Condition... conditions) {
        this.name = name;
        this.description = description;
        this.conditions = List.of(conditions);
    }

    /** Имя разрешения в терминах матрицы прав, например «enter:cabin». */
    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public List<Condition> getConditions() {
        return conditions;
    }

    /** Покрывает ли разрешение запрос (действие и цель), без учёта условий. */
    public abstract boolean matches(AccessRequest request);

    /** Типовой запрос этого разрешения — для authorize(user, permission, conditions). */
    public abstract AccessRequest asRequest(User user);

    /**
     * Проверяет разрешение вместе с его условиями и дополнительными условиями.
     *
     * @return null, если разрешение покрывает запрос и все условия выполнены;
     * иначе — причина отказа
     */
    public String denialReason(SchoolEnvironment env, AccessRequest request, List<Condition> extraConditions) {
        if (!matches(request)) {
            return "разрешение «" + name + "» не относится к запросу «" + request + "»";
        }
        for (Condition condition : allConditions(extraConditions)) {
            if (!condition.isSatisfied(env, request)) {
                return "не выполнено условие «" + condition.describe() + "»";
            }
        }
        return null;
    }

    /** Шаблонный метод: разрешение выполняется, если denialReason вернул null. */
    @Override
    public final boolean isSatisfied(SchoolEnvironment env, AccessRequest request) {
        return denialReason(env, request, List.of()) == null;
    }

    /** Собственные условия разрешения вместе с дополнительными. */
    protected final List<Condition> allConditions(List<Condition> extraConditions) {
        List<Condition> all = new ArrayList<>(conditions);
        all.addAll(extraConditions);
        return all;
    }

    public String describe() {
        return name + " — " + description;
    }

    @Override
    public String toString() {
        return describe();
    }
}
