package ru.yandex.practicum.model;

import ru.yandex.practicum.permissions.Permission;

import java.util.ArrayList;
import java.util.List;

/**
 * Пользователь системы: логин, иконка, секреты (Credentials) и роли.
 * Разрешения пользователь получает из своих ролей.
 * Дополнительно хранит «школьные» атрибуты для правил доступа:
 * класс ученика, его родители и классы детей родителя.
 */
public class User {

    private final String login;
    private final String icon;
    private final Credentials credentials;
    private final List<Role> roles;
    private final Character schoolClass;        // класс, в котором учится ученик
    private final List<String> guardians;       // родители ученика
    private final List<Character> childrenClasses; // классы, в которых учатся дети родителя

    public User(String login, String icon, Credentials credentials, List<Role> roles) {
        this(login, icon, credentials, roles, null, List.of(), List.of());
    }

    public User(String login, String icon, Credentials credentials, List<Role> roles,
                Character schoolClass, List<String> guardians, List<Character> childrenClasses) {
        this.login = login;
        this.icon = icon;
        this.credentials = credentials;
        this.roles = List.copyOf(roles);
        this.schoolClass = schoolClass;
        this.guardians = List.copyOf(guardians);
        this.childrenClasses = List.copyOf(childrenClasses);
    }

    public boolean hasRole(String roleName) {
        for (Role role : roles) {
            if (role.getName().equals(roleName)) {
                return true;
            }
        }
        return false;
    }

    /** Все разрешения пользователя — из всех его ролей. */
    public List<Permission> getPermissions() {
        List<Permission> all = new ArrayList<>();
        for (Role role : roles) {
            all.addAll(role.getPermissions());
        }
        return all;
    }

    public String getLogin() {
        return login;
    }

    public String getIcon() {
        return icon;
    }

    public Credentials getCredentials() {
        return credentials;
    }

    public List<Role> getRoles() {
        return roles;
    }

    public Character getSchoolClass() {
        return schoolClass;
    }

    public List<String> getGuardians() {
        return guardians;
    }

    public List<Character> getChildrenClasses() {
        return childrenClasses;
    }

    @Override
    public String toString() {
        StringBuilder builder = new StringBuilder(icon).append(" ").append(login).append(" [");
        for (int i = 0; i < roles.size(); i++) {
            if (i > 0) {
                builder.append(", ");
            }
            builder.append(roles.get(i).getName());
        }
        return builder.append("]").toString();
    }
}
