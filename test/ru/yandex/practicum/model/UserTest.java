package ru.yandex.practicum.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.yandex.practicum.permissions.Permission;
import ru.yandex.practicum.world.School;
import ru.yandex.practicum.world.SchoolBootstrap;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Пользователь: роли, сбор разрешений из всех ролей и школьные атрибуты. */
class UserTest {

    private School school;

    @BeforeEach
    void setUp() {
        school = SchoolBootstrap.createSchool();
    }

    @Test
    void userHasExactlyTheRolesGiven() {
        User owl = school.findUser("owl");
        assertTrue(owl.hasRole(Role.CHIEF));
        assertFalse(owl.hasRole(Role.TEACHER));
        assertFalse(owl.hasRole("chief"), "имя роли чувствительно к регистру");
        assertEquals(1, owl.getRoles().size());
        assertEquals("owl", owl.getCredentials().getLogin());
        assertTrue(owl.getCredentials().matches("owl", "7&"));
        assertEquals("🦉", owl.getIcon());
    }

    @Test
    void permissionsAreCollectedFromAllRoles() {
        Role teacher = school.findUser("piglet").getRoles().get(0);
        Role parent = school.findUser("kanga").getRoles().get(0);
        User teacherAndParent = new User("kanga", "🦘", new Credentials("kanga", "??"), List.of(teacher, parent));

        assertEquals(teacher.getPermissions().size() + parent.getPermissions().size(),
                teacherAndParent.getPermissions().size());
        List<String> names = names(teacherAndParent);
        assertTrue(names.contains("edit:journal"), "право от роли учителя");
        assertEquals(2, Collections.frequency(names, "enter:cabin"), "право есть у обеих ролей");

        assertEquals(List.of("enter:school", "leave:school"), names(school.findUser("pooh")));
    }

    @Test
    void returnedPermissionListIsNotTheInternalOne() {
        User eeyore = school.findUser("eeyore");
        int count = eeyore.getPermissions().size();
        eeyore.getPermissions().clear();
        assertEquals(count, eeyore.getPermissions().size());
    }

    @Test
    void toStringShowsIconLoginAndRoles() {
        assertEquals("🦉 owl [CHIEF]", school.findUser("owl").toString());
        User twoRoles = new User("kanga", "🦘", new Credentials("kanga", "??"),
                List.of(school.findUser("piglet").getRoles().get(0), school.findUser("kanga").getRoles().get(0)));
        assertEquals("🦘 kanga [TEACHER, PARENT]", twoRoles.toString());
    }

    @Test
    void staffHasNoSchoolAttributes() {
        User piglet = school.findUser("piglet");
        assertNull(piglet.getSchoolClass());
        assertTrue(piglet.getGuardians().isEmpty());
        assertTrue(piglet.getChildrenClasses().isEmpty());
    }

    private static List<String> names(User user) {
        return user.getPermissions().stream().map(Permission::getName).collect(Collectors.toList());
    }
}
