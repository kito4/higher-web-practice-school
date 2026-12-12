package ru.yandex.practicum.permissions;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.yandex.practicum.SecureDatabase;
import ru.yandex.practicum.auth.AccessCheck;
import ru.yandex.practicum.auth.AccessRequest;
import ru.yandex.practicum.auth.Condition;
import ru.yandex.practicum.auth.SchoolEnvironment;
import ru.yandex.practicum.conditions.DirectorPresenceCondition;
import ru.yandex.practicum.conditions.InsideSchoolCondition;
import ru.yandex.practicum.conditions.WorkingHoursCondition;
import ru.yandex.practicum.model.Location;
import ru.yandex.practicum.model.Role;
import ru.yandex.practicum.model.User;
import ru.yandex.practicum.world.School;
import ru.yandex.practicum.world.SchoolBootstrap;

import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Разрешения: иерархия классов, соответствие запросу, проверка условий
 * и построение по матрице прав SecureDatabase.ROLE_ACTIONS.
 */
class PermissionsTest {

    private School school;
    private User eeyore;   // учитель
    private User piglet;   // учитель

    @BeforeEach
    void setUp() {
        school = SchoolBootstrap.createSchool();
        eeyore = school.findUser("eeyore");
        piglet = school.findUser("piglet");
    }

    /** Каждая строка матрицы прав превращается в разрешение, которое покрывает свой типовой запрос. */
    @Test
    void factoryCreatesPermissionForEveryRuleOfTheMatrix() {
        for (String[] row : SecureDatabase.ROLE_ACTIONS) {
            for (int i = 1; i < row.length; i++) {
                String spec = row[i];
                Permission permission = PermissionFactory.create(row[0], spec);
                assertEquals(spec.replace("?", ""), permission.getName(), spec);
                assertTrue(permission.matches(permission.asRequest(eeyore)), spec);
                assertFalse(permission.describe().isBlank(), spec);
                if (spec.endsWith("?")) {
                    assertFalse(permission.getConditions().isEmpty(), spec + " — право с условием");
                }
            }
        }
    }

    /** Наследование: конкретные разрешения — наследники абстрактных базовых классов и интерфейса. */
    @Test
    void permissionsFormAnInheritanceHierarchy() {
        Permission cabin = PermissionFactory.create(Role.TEACHER, "enter:cabin?");
        assertTrue(cabin instanceof DirectorRoomAccessAllowed);
        assertTrue(cabin instanceof EnterAreaPermission);
        assertTrue(cabin instanceof AreaPermission);
        assertTrue(cabin instanceof Permission);
        assertTrue(cabin instanceof AccessCheck);
        assertEquals("enter:cabin — вход: Кабинет директора", cabin.describe());
        assertEquals(cabin.describe(), cabin.toString());

        assertTrue(PermissionFactory.create(Role.TEACHER, "enter:class") instanceof EnterAnyClassPermission);
        assertFalse(PermissionFactory.create(Role.TEACHER, "enter:room") instanceof DirectorRoomAccessAllowed);
        assertTrue(PermissionFactory.create(Role.GUARD, "leave:school") instanceof LeaveAreaPermission);
        assertTrue(PermissionFactory.create(Role.STUDENT, "watch:journal?") instanceof WatchDataPermission);
        assertTrue(PermissionFactory.create(Role.ADMIN, "edit") instanceof EditDataPermission);
        assertTrue(PermissionFactory.create(Role.CHIEF, "watch") instanceof DataPermission);
    }

    /** Право с тем же именем у разных ролей действует при разных условиях. */
    @Test
    void sameRightDependsOnRoleForItsConditions() {
        assertTrue(PermissionFactory.create(Role.ADMIN, "enter").getConditions().isEmpty());
        assertTrue(PermissionFactory.create(Role.CHIEF, "watch").getConditions().isEmpty());
        assertEquals(List.of(), describes(PermissionFactory.create(Role.GUARD, "enter:school")));
        assertEquals(List.of("вход в школу открыт", "сейчас рабочее время школы"),
                describes(PermissionFactory.create(Role.TEACHER, "enter:school")));
        assertEquals(List.of("вход в школу открыт", "сейчас рабочее время школы", "в школе дежурит охрана"),
                describes(PermissionFactory.create(Role.PARENT, "enter:school")));
        assertEquals(List.of("пользователь находится в школе"),
                describes(PermissionFactory.create(Role.PARENT, "watch:journal?")));
    }

    /** Разрешение из задания само изучает список условий и ищет в нём данные о директоре. */
    @Test
    void directorRoomAccessAllowedStudiesTheConditionList() {
        AccessRequest toCabin = AccessRequest.enter(eeyore, Location.OWL_CABIN);
        DirectorRoomAccessAllowed bare = new DirectorRoomAccessAllowed();

        school.place("owl", Location.OWL_CABIN);
        SchoolEnvironment directorIn = school.snapshot();
        assertEquals("нет данных о том, где находится директор", bare.denialReason(directorIn, toCabin, List.of()),
                "без данных о директоре разрешение не действует");
        assertNull(bare.denialReason(directorIn, toCabin, List.of(DirectorPresenceCondition.inCabin())));
        assertEquals("не выполнено условие «директора нет в кабинете»",
                bare.denialReason(directorIn, toCabin, List.of(DirectorPresenceCondition.absent())));

        school.place("owl", Location.SCHOOL_HALL);
        SchoolEnvironment directorOut = school.snapshot();
        assertNull(bare.denialReason(directorOut, toCabin, List.of(DirectorPresenceCondition.absent())));
        assertEquals("не выполнено условие «директор находится в кабинете»",
                bare.denialReason(directorOut, toCabin, List.of(DirectorPresenceCondition.inCabin())));

        // разрешение относится только ко входу в кабинет директора
        assertEquals("разрешение «enter:cabin» не относится к запросу «вход: Учительская»",
                bare.denialReason(directorIn, AccessRequest.enter(eeyore, Location.TEACHERS_ROOM),
                        List.of(DirectorPresenceCondition.inCabin())));
        assertEquals("разрешение «enter:cabin» не относится к запросу «выход: Кабинет директора»",
                bare.denialReason(directorIn, AccessRequest.leave(eeyore, Location.OWL_CABIN),
                        List.of(DirectorPresenceCondition.inCabin())));

        // разрешение из матрицы уже содержит данные о директоре и остальные условия кабинета
        Permission fromMatrix = PermissionFactory.create(Role.TEACHER, "enter:cabin?");
        assertTrue(fromMatrix instanceof DirectorRoomAccessAllowed);
        assertEquals(List.of("пользователь находится в школе", "директор находится в кабинете",
                "в кабинете директора есть свободное место"), describes(fromMatrix));
        assertEquals("не выполнено условие «пользователь находится в школе»",
                fromMatrix.denialReason(directorIn, toCabin, List.of()), "с улицы в кабинет не пройти");
        // снимок берётся заново: учитель вошёл в школу, директор вернулся в кабинет
        school.place("owl", Location.OWL_CABIN);
        school.place("eeyore", Location.SCHOOL_HALL);
        assertNull(fromMatrix.denialReason(school.snapshot(), toCabin, List.of()));
    }

    @Test
    void permissionsCoverOnlyTheirOwnActionAndTarget() {
        Permission enterSchool = new EnterAreaPermission("enter:school", "вход: Школа", Location.SCHOOL_HALL);
        assertTrue(enterSchool.matches(AccessRequest.enter(eeyore, Location.SCHOOL_HALL)));
        assertFalse(enterSchool.matches(AccessRequest.enter(eeyore, Location.OWL_CABIN)));
        assertFalse(enterSchool.matches(AccessRequest.leave(eeyore, Location.SCHOOL_HALL)));
        assertFalse(enterSchool.matches(AccessRequest.watch(eeyore, "journal")));

        Permission enterAny = new EnterAreaPermission("enter", "вход: любая цель", null);
        for (Location area : Location.values()) {
            assertTrue(enterAny.matches(AccessRequest.enter(eeyore, area)), area.name());
        }
        assertFalse(enterAny.matches(AccessRequest.leave(eeyore, Location.SCHOOL_HALL)));
        assertEquals(Location.SCHOOL_HALL, enterAny.asRequest(eeyore).getArea());

        Permission leaveAny = new LeaveAreaPermission("leave", "выход: любая цель", null);
        assertTrue(leaveAny.matches(AccessRequest.leave(eeyore, Location.CLASS_C)));
        assertFalse(leaveAny.matches(AccessRequest.enter(eeyore, Location.CLASS_C)));

        Permission leaveSchool = new LeaveAreaPermission("leave:school", "выход: Школа", Location.SCHOOL_HALL);
        assertTrue(leaveSchool.matches(AccessRequest.leave(eeyore, Location.SCHOOL_HALL)));
        assertFalse(leaveSchool.matches(AccessRequest.leave(eeyore, Location.TEACHERS_ROOM)));
        assertEquals(AccessRequest.Action.LEAVE, leaveSchool.asRequest(eeyore).getAction());
        assertEquals(Location.SCHOOL_HALL, leaveSchool.asRequest(eeyore).getArea());

        // «enter:class» покрывает только учебные классы
        Permission enterClass = new EnterAnyClassPermission("enter:class", "вход: учебный класс");
        for (Location area : Location.values()) {
            assertEquals(area.isClass(), enterClass.matches(AccessRequest.enter(eeyore, area)), area.name());
        }
        assertTrue(enterClass.asRequest(eeyore).getArea().isClass());

        Permission watchJournal = new WatchDataPermission("watch:journal", "просмотр: журнал", "journal");
        assertTrue(watchJournal.matches(AccessRequest.watch(eeyore, "journal")));
        assertFalse(watchJournal.matches(AccessRequest.watch(eeyore, "grades")));
        assertFalse(watchJournal.matches(AccessRequest.edit(eeyore, "journal")));

        Permission editAny = new EditDataPermission("edit", "редактирование: любая цель", null);
        assertTrue(editAny.matches(AccessRequest.edit(eeyore, "journal")));
        assertTrue(editAny.matches(AccessRequest.edit(eeyore, "grades")));
        assertFalse(editAny.matches(AccessRequest.watch(eeyore, "journal")));
        assertEquals("journal", editAny.asRequest(eeyore).getData());
    }

    /** Причина отказа — первое невыполненное условие: сначала собственные, затем дополнительные. */
    @Test
    void denialReasonReportsTheFirstFailedCondition() {
        Permission enterRoom = new EnterAreaPermission("enter:room", "вход: Учительская", Location.TEACHERS_ROOM,
                new WorkingHoursCondition());
        AccessRequest request = AccessRequest.enter(piglet, Location.TEACHERS_ROOM);
        List<Condition> extra = List.of(new InsideSchoolCondition());

        school.setHour(23);
        assertEquals("не выполнено условие «сейчас рабочее время школы»",
                enterRoom.denialReason(school.snapshot(), request, extra), "первым падает собственное условие");
        assertFalse(enterRoom.isSatisfied(school.snapshot(), request));

        school.setHour(10);
        assertEquals("не выполнено условие «пользователь находится в школе»",
                enterRoom.denialReason(school.snapshot(), request, extra), "затем — дополнительное");
        assertTrue(enterRoom.isSatisfied(school.snapshot(), request), "без дополнительного условия — разрешено");

        school.place("piglet", Location.SCHOOL_HALL);
        assertNull(enterRoom.denialReason(school.snapshot(), request, extra));
        assertEquals("сейчас рабочее время школы", enterRoom.getConditions().get(0).describe());

        assertEquals("разрешение «enter:room» не относится к запросу «вход: Кабинет директора»",
                enterRoom.denialReason(school.snapshot(), AccessRequest.enter(piglet, Location.OWL_CABIN), extra));
    }

    /** Книга правил: для каждого «роль + действие:цель» — список условий. */
    @Test
    void rulesBookDescribesConditionsForEveryRight() {
        assertTrue(AccessRules.conditionsFor(Role.ADMIN, "enter", null).isEmpty());
        assertTrue(AccessRules.conditionsFor(Role.CHIEF, "enter", null).isEmpty());

        assertEquals(List.of("вход в школу открыт", "сейчас рабочее время школы"),
                describes(Role.TEACHER, "enter", "school"));
        assertEquals(List.of("вход в школу открыт", "сейчас рабочее время школы", "в школе дежурит охрана"),
                describes(Role.PARENT, "enter", "school"));
        List<Condition> studentEntrance = AccessRules.conditionsFor(Role.STUDENT, "enter", "school");
        assertEquals(List.of("вход в школу открыт", "сейчас рабочее время школы",
                        "выполнено хотя бы одно из условий: (в школе дежурит охрана; родитель ученика находится в школе)"),
                studentEntrance.stream().map(Condition::describe).collect(Collectors.toList()));

        assertEquals(List.of("пользователь находится в школе"), describes(Role.TEACHER, "enter", "room"));
        assertEquals(List.of("пользователь находится в школе", "директор находится в кабинете",
                "в кабинете директора есть свободное место"), describes(Role.TEACHER, "enter", "cabin"));
        assertEquals(describes(Role.TEACHER, "enter", "cabin"), describes(Role.PARENT, "enter", "cabin"));
        assertEquals(List.of("пользователь находится в школе", "в классе есть свободные места"),
                describes(Role.TEACHER, "enter", "class"));
        assertEquals(List.of("пользователь находится в школе", "в классе есть свободные места",
                        "это класс самого ученика", "урок в классе ещё не начался"),
                describes(Role.STUDENT, "enter", "class"));

        assertEquals(List.of("пользователь находится в школе"), describes(Role.TEACHER, "leave", null));
        assertEquals(List.of("пользователь находится в зоне «Школа»"), describes(Role.GUARD, "leave", "school"));
        assertEquals(List.of("пользователь находится в школе"), describes(Role.STUDENT, "watch", "journal"));
        assertTrue(AccessRules.conditionsFor(Role.TEACHER, "watch", "journal").isEmpty());
        assertTrue(AccessRules.conditionsFor(Role.ADMIN, "edit", null).isEmpty());
    }

    @Test
    void unknownRulesAreRejected() {
        IllegalArgumentException action = assertThrows(IllegalArgumentException.class,
                () -> PermissionFactory.create(Role.TEACHER, "fly"));
        assertEquals("Неизвестное действие: fly", action.getMessage());
        IllegalArgumentException area = assertThrows(IllegalArgumentException.class,
                () -> PermissionFactory.create(Role.TEACHER, "enter:moon"));
        assertEquals("Неизвестная зона: moon", area.getMessage());
        assertThrows(IllegalArgumentException.class, () -> PermissionFactory.create(Role.TEACHER, ""));
        assertThrows(IllegalArgumentException.class, () -> AccessRules.conditionsFor(Role.GUARD, "leave", "class"));
    }

    private static List<String> describes(Permission permission) {
        return permission.getConditions().stream().map(Condition::describe).collect(Collectors.toList());
    }

    private static List<String> describes(String role, String action, String target) {
        return AccessRules.conditionsFor(role, action, target).stream()
                .map(Condition::describe).collect(Collectors.toList());
    }
}
