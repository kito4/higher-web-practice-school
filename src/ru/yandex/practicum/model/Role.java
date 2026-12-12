package ru.yandex.practicum.model;

import ru.yandex.practicum.permissions.Permission;

import java.util.ArrayList;
import java.util.List;

/**
 * Роль пользователя (ADMIN, CHIEF, TEACHER, GUARD, STUDENT, PARENT).
 * Роль владеет набором разрешений — его собирает SchoolBootstrap из SecureDatabase.ROLE_ACTIONS.
 */
public class Role {

    // Имена ролей из SecureDatabase.ROLES
    public static final String ADMIN = "ADMIN";
    public static final String CHIEF = "CHIEF";
    public static final String TEACHER = "TEACHER";
    public static final String GUARD = "GUARD";
    public static final String STUDENT = "STUDENT";
    public static final String PARENT = "PARENT";

    private final String name;
    private final String title;
    private final List<Permission> permissions = new ArrayList<>();

    public Role(String name, String title) {
        this.name = name;
        this.title = title;
    }

    public void addPermission(Permission permission) {
        permissions.add(permission);
    }

    public String getName() {
        return name;
    }

    public String getTitle() {
        return title;
    }

    public List<Permission> getPermissions() {
        return List.copyOf(permissions);
    }

    @Override
    public String toString() {
        return name;
    }
}
