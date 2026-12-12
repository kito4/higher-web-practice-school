package ru.yandex.practicum.model;

import org.junit.jupiter.api.Test;
import ru.yandex.practicum.SecureDatabase;
import ru.yandex.practicum.permissions.EnterAreaPermission;
import ru.yandex.practicum.permissions.Permission;
import ru.yandex.practicum.permissions.WatchDataPermission;
import ru.yandex.practicum.world.SchoolBootstrap;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Роль: имя, человеческое название и набор разрешений. */
class RoleTest {

    @Test
    void roleCollectsPermissions() {
        Role role = new Role(Role.TEACHER, "учитель");
        assertEquals("TEACHER", role.getName());
        assertEquals("учитель", role.getTitle());
        assertEquals("TEACHER", role.toString());
        assertTrue(role.getPermissions().isEmpty());

        role.addPermission(new EnterAreaPermission("enter:school", "вход: Школа", Location.SCHOOL_HALL));
        role.addPermission(new WatchDataPermission("watch:journal", "просмотр: журнал", "journal"));

        assertEquals(List.of("enter:school", "watch:journal"), names(role));
        assertThrows(UnsupportedOperationException.class, () -> role.getPermissions().clear());
        assertEquals(2, role.getPermissions().size(), "очистка копии не задевает роль");
    }

    /** Разрешения роли — её строка матрицы ROLE_ACTIONS; знак «?» из имени права убирается. */
    @Test
    void matrixGivesEachRoleItsRights() {
        Map<String, Role> roles = SchoolBootstrap.createRoles();
        assertEquals(List.of(SecureDatabase.ROLES), new ArrayList<>(roles.keySet()));
        for (String[] row : SecureDatabase.ROLE_ACTIONS) {
            Role role = roles.get(row[0]);
            List<String> expected = new ArrayList<>();
            for (int i = 1; i < row.length; i++) {
                expected.add(row[i].replace("?", ""));
            }
            assertEquals(expected, names(role), row[0]);
        }
        assertEquals(List.of("enter:school", "leave", "enter:room", "enter:class", "enter:cabin",
                "watch:journal", "edit:journal"), names(roles.get(Role.TEACHER)));
        assertEquals("директор", roles.get(Role.CHIEF).getTitle());
        assertEquals("родитель", roles.get(Role.PARENT).getTitle());
    }

    private static List<String> names(Role role) {
        return role.getPermissions().stream().map(Permission::getName).collect(Collectors.toList());
    }
}
