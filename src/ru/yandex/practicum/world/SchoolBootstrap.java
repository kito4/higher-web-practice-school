package ru.yandex.practicum.world;

import ru.yandex.practicum.SecureDatabase;
import ru.yandex.practicum.model.Credentials;
import ru.yandex.practicum.model.Location;
import ru.yandex.practicum.model.Role;
import ru.yandex.practicum.model.User;
import ru.yandex.practicum.permissions.PermissionFactory;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Собирает школу по данным SecureDatabase: роли с разрешениями из матрицы ROLE_ACTIONS,
 * пользователей, их секреты и «школьные» атрибуты, начальное состояние и записи журнала.
 */
public final class SchoolBootstrap {

    private SchoolBootstrap() {
    }

    public static School createSchool() {
        School school = new School();
        Map<String, Role> roles = createRoles();
        for (int i = 0; i < SecureDatabase.USERS.length; i++) {
            school.register(createUser(i, roles));
        }
        // Начальное состояние: охранник уже на посту, директор ещё не пришёл в кабинет.
        for (User user : school.getUsers()) {
            if (user.hasRole(Role.GUARD)) {
                school.place(user.getLogin(), Location.SCHOOL_HALL);
            }
        }
        fillJournal(school);
        return school;
    }

    /** Роли и их разрешения — по строкам SecureDatabase.ROLE_ACTIONS. */
    public static Map<String, Role> createRoles() {
        Map<String, Role> roles = new LinkedHashMap<>();
        for (String[] row : SecureDatabase.ROLE_ACTIONS) {
            Role role = new Role(row[0], SecureDatabase.ROLE_TITLES.getOrDefault(row[0], row[0]));
            for (int i = 1; i < row.length; i++) {
                role.addPermission(PermissionFactory.create(row[0], row[i]));
            }
            roles.put(role.getName(), role);
        }
        return roles;
    }

    private static User createUser(int index, Map<String, Role> roles) {
        String login = SecureDatabase.USERS[index];
        List<Role> userRoles = new ArrayList<>();
        for (String roleName : SecureDatabase.USER_ROLES[index]) {
            userRoles.add(roles.get(roleName));
        }
        return new User(login,
                SecureDatabase.USER_ICONS.get(login),
                new Credentials(login, SecureDatabase.PASSWORDS[index]),
                userRoles,
                SecureDatabase.STUDENT_CLASS.get(login),
                guardiansOf(login),
                childrenClassesOf(login));
    }

    /** Родители ученика — те родители, у кого он записан в детях. */
    private static List<String> guardiansOf(String login) {
        List<String> guardians = new ArrayList<>();
        for (Map.Entry<String, List<String>> entry : SecureDatabase.PARENT_CHILDREN.entrySet()) {
            if (entry.getValue().contains(login)) {
                guardians.add(entry.getKey());
            }
        }
        return guardians;
    }

    /** Классы, в которых учатся дети родителя. */
    private static List<Character> childrenClassesOf(String login) {
        List<Character> classes = new ArrayList<>();
        for (String child : SecureDatabase.PARENT_CHILDREN.getOrDefault(login, List.of())) {
            Character schoolClass = SecureDatabase.STUDENT_CLASS.get(child);
            if (schoolClass != null) {
                classes.add(schoolClass);
            }
        }
        return classes;
    }

    private static void fillJournal(School school) {
        school.getJournal().add("owl", Location.SCHOOL_HALL, "Общая линейка в понедельник в 08:30");
        school.getJournal().add("piglet", Location.CLASS_A, "Контрольная по математике в пятницу");
        school.getJournal().add("tigger", Location.CLASS_B, "Экскурсия в Шесть Сосен переносится");
    }
}
