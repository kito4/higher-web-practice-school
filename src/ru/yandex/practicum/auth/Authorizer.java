package ru.yandex.practicum.auth;

import ru.yandex.practicum.model.User;
import ru.yandex.practicum.permissions.Permission;

import java.util.List;
import java.util.function.Supplier;

/**
 * Система авторизации: единая точка, где встречаются пользователь,
 * его разрешения (Permission) и условия (Condition).
 * Действие разрешено, если у пользователя есть разрешение, покрывающее запрос,
 * и все условия этого разрешения выполнены в текущем окружении школы.
 */
public class Authorizer {

    private final Supplier<SchoolEnvironment> environment;

    /** @param environment поставщик снимка окружения школы на момент проверки. */
    public Authorizer(Supplier<SchoolEnvironment> environment) {
        this.environment = environment;
    }

    /**
     * Единый метод авторизации из задания: authorize(user, permission, conditions).
     * Пользователь должен обладать этим разрешением; проверяются его собственные условия
     * и дополнительный список conditions — для типового запроса этого разрешения.
     */
    public boolean authorize(User user, Permission permission, List<Condition> conditions) {
        return authorize(user, permission, conditions, permission.asRequest(user));
    }

    /** То же для конкретного запроса доступа. */
    public boolean authorize(User user, Permission permission, List<Condition> conditions,
                             AccessRequest request) {
        if (!holds(user, permission)) {
            return false;
        }
        return permission.denialReason(environment.get(), request, conditions) == null;
    }

    /**
     * Проверяет запрос по всем разрешениям пользователя.
     *
     * @return null, если доступ разрешён; иначе — причина отказа
     * (какое условие не выполнено или что подходящего разрешения нет)
     */
    public String checkAccess(User user, AccessRequest request) {
        SchoolEnvironment env = environment.get();
        boolean covered = false;
        String reason = null;
        for (Permission permission : user.getPermissions()) {
            if (!permission.matches(request)) {
                continue;
            }
            covered = true;
            reason = permission.denialReason(env, request, List.of());
            if (reason == null) {
                return null;
            }
        }
        return covered ? reason : "нет подходящего разрешения";
    }

    /** Первое разрешение пользователя, покрывающее запрос (без учёта условий), или null. */
    public Permission findPermission(User user, AccessRequest request) {
        for (Permission permission : user.getPermissions()) {
            if (permission.matches(request)) {
                return permission;
            }
        }
        return null;
    }

    /** Есть ли у пользователя это разрешение хотя бы в одной роли. */
    private boolean holds(User user, Permission permission) {
        for (Permission owned : user.getPermissions()) {
            if (owned.getName().equals(permission.getName())) {
                return true;
            }
        }
        return false;
    }
}
