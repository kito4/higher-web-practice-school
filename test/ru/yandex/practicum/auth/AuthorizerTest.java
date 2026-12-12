package ru.yandex.practicum.auth;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.yandex.practicum.conditions.DirectorPresenceCondition;
import ru.yandex.practicum.conditions.InsideSchoolCondition;
import ru.yandex.practicum.conditions.WorkingHoursCondition;
import ru.yandex.practicum.impl.SecureStateImpl;
import ru.yandex.practicum.model.Location;
import ru.yandex.practicum.model.User;
import ru.yandex.practicum.permissions.DirectorRoomAccessAllowed;
import ru.yandex.practicum.permissions.EnterAnyClassPermission;
import ru.yandex.practicum.permissions.EnterAreaPermission;
import ru.yandex.practicum.permissions.Permission;
import ru.yandex.practicum.world.School;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static ru.yandex.practicum.auth.AccessRequest.edit;
import static ru.yandex.practicum.auth.AccessRequest.enter;
import static ru.yandex.practicum.auth.AccessRequest.leave;
import static ru.yandex.practicum.auth.AccessRequest.watch;

/**
 * Система авторизации: одинаковые запросы разных пользователей получают разный ответ
 * в зависимости от роли и текущего состояния школы.
 */
class AuthorizerTest {

    private static final String NO_PERMISSION = "нет подходящего разрешения";
    private static final String INSIDE = "не выполнено условие «пользователь находится в школе»";
    private static final String DIRECTOR_NEEDED = "не выполнено условие «директор находится в кабинете»";

    private School school;
    private Authorizer authorizer;
    private User pooh;    // GUARD
    private User piglet;  // TEACHER
    private User eeyore;  // TEACHER
    private User kanga;   // PARENT
    private User roo;     // STUDENT, класс A
    private User owl;     // CHIEF
    private User robin;   // ADMIN

    @BeforeEach
    void setUp() {
        SecureStateImpl state = new SecureStateImpl();
        school = state.getSchool();
        authorizer = state.getAuthorizer();
        pooh = school.findUser("pooh");
        piglet = school.findUser("piglet");
        eeyore = school.findUser("eeyore");
        kanga = school.findUser("kanga");
        roo = school.findUser("roo");
        owl = school.findUser("owl");
        robin = school.findUser("robin");
    }

    /** Администратору открыто всё — кроме выхода из школы, в которой его нет. */
    @Test
    void adminIsAllowedToDoEverything() {
        for (Location area : Location.values()) {
            assertNull(authorizer.checkAccess(robin, enter(robin, area)), area.name());
        }
        assertNull(authorizer.checkAccess(robin, watch(robin, "journal")));
        assertNull(authorizer.checkAccess(robin, edit(robin, "journal")));
        assertEquals(INSIDE, authorizer.checkAccess(robin, leave(robin, Location.SCHOOL_HALL)));

        school.place("robin", Location.OWL_CABIN);
        for (Location area : Location.values()) {
            assertNull(authorizer.checkAccess(robin, leave(robin, area)), area.name());
        }
    }

    /** Директор проходит в любое помещение и читает журнал, но править его права не дано. */
    @Test
    void chiefEntersEverywhereButCannotEdit() {
        for (Location area : Location.values()) {
            assertNull(authorizer.checkAccess(owl, enter(owl, area)), area.name());
        }
        assertNull(authorizer.checkAccess(owl, watch(owl, "journal")));
        assertEquals(NO_PERMISSION, authorizer.checkAccess(owl, edit(owl, "journal")));
    }

    /** Охранник только входит в школу и выходит из неё, когда заканчивается смена. */
    @Test
    void guardOnlyEntersAndLeavesTheSchool() {
        assertNull(authorizer.checkAccess(pooh, enter(pooh, Location.SCHOOL_HALL)));
        assertNull(authorizer.checkAccess(pooh, leave(pooh, Location.SCHOOL_HALL)));
        assertEquals(NO_PERMISSION, authorizer.checkAccess(pooh, enter(pooh, Location.OWL_CABIN)));
        assertEquals(NO_PERMISSION, authorizer.checkAccess(pooh, enter(pooh, Location.CLASS_A)));
        assertEquals(NO_PERMISSION, authorizer.checkAccess(pooh, watch(pooh, "journal")));

        school.remove("pooh");
        assertEquals("не выполнено условие «пользователь находится в зоне «Школа»»",
                authorizer.checkAccess(pooh, leave(pooh, Location.SCHOOL_HALL)), "вне школы не из чего выходить");
        assertEquals(NO_PERMISSION, authorizer.checkAccess(pooh, leave(pooh, Location.CLASS_A)),
                "«leave:school» не покрывает другие зоны");
    }

    /** Охрана открывает школу сама: закрытый вход и ночное время ей не помеха. */
    @Test
    void guardEntersRegardlessOfRegime() {
        school.remove("pooh");
        school.setEntranceOpen(false);
        school.setHour(3);
        assertNull(authorizer.checkAccess(pooh, enter(pooh, Location.SCHOOL_HALL)));
        assertEquals("не выполнено условие «вход в школу открыт»",
                authorizer.checkAccess(eeyore, enter(eeyore, Location.SCHOOL_HALL)));
    }

    @Test
    void teacherEntersSchoolOnlyWhenItIsOpenAndWorkingHours() {
        assertNull(authorizer.checkAccess(eeyore, enter(eeyore, Location.SCHOOL_HALL)));
        school.setEntranceOpen(false);
        assertEquals("не выполнено условие «вход в школу открыт»",
                authorizer.checkAccess(eeyore, enter(eeyore, Location.SCHOOL_HALL)));
        school.setEntranceOpen(true);

        school.setHour(SchoolEnvironment.WORK_DAY_START - 1);
        assertEquals("не выполнено условие «сейчас рабочее время школы»",
                authorizer.checkAccess(eeyore, enter(eeyore, Location.SCHOOL_HALL)));
        school.setHour(SchoolEnvironment.WORK_DAY_END);
        assertEquals("не выполнено условие «сейчас рабочее время школы»",
                authorizer.checkAccess(eeyore, enter(eeyore, Location.SCHOOL_HALL)));
        school.setHour(SchoolEnvironment.WORK_DAY_END - 1);
        assertNull(authorizer.checkAccess(eeyore, enter(eeyore, Location.SCHOOL_HALL)));
    }

    /** С улицы нельзя попасть сразу в помещение: сначала нужно войти в школу. */
    @Test
    void innerRoomsAreReachableOnlyFromInsideTheSchool() {
        assertEquals(INSIDE, authorizer.checkAccess(eeyore, enter(eeyore, Location.TEACHERS_ROOM)));
        assertEquals(INSIDE, authorizer.checkAccess(eeyore, enter(eeyore, Location.CLASS_C)));
        assertEquals(INSIDE, authorizer.checkAccess(eeyore, enter(eeyore, Location.OWL_CABIN)));

        school.place("eeyore", Location.SCHOOL_HALL);
        assertNull(authorizer.checkAccess(eeyore, enter(eeyore, Location.TEACHERS_ROOM)));
        assertNull(authorizer.checkAccess(eeyore, enter(eeyore, Location.CLASS_C)));
        // учитель может войти в класс, где уже идёт урок
        school.setLessonOngoing('C', true);
        assertNull(authorizer.checkAccess(eeyore, enter(eeyore, Location.CLASS_C)));
    }

    /** Учителя и родителей пускают к директору, только когда он у себя в кабинете. */
    @Test
    void visitorsEnterCabinOnlyWhenDirectorIsThere() {
        school.place("eeyore", Location.SCHOOL_HALL);
        school.place("kanga", Location.SCHOOL_HALL);
        assertEquals(DIRECTOR_NEEDED, authorizer.checkAccess(eeyore, enter(eeyore, Location.OWL_CABIN)));
        assertEquals(DIRECTOR_NEEDED, authorizer.checkAccess(kanga, enter(kanga, Location.OWL_CABIN)));

        school.place("robin", Location.OWL_CABIN); // в кабинете сидит администратор, а не директор
        assertEquals(DIRECTOR_NEEDED, authorizer.checkAccess(eeyore, enter(eeyore, Location.OWL_CABIN)));
        school.remove("robin");

        school.place("owl", Location.OWL_CABIN);
        assertNull(authorizer.checkAccess(eeyore, enter(eeyore, Location.OWL_CABIN)));
        assertNull(authorizer.checkAccess(kanga, enter(kanga, Location.OWL_CABIN)));

        school.place("owl", Location.TEACHERS_ROOM); // директор вышел
        assertEquals(DIRECTOR_NEEDED, authorizer.checkAccess(eeyore, enter(eeyore, Location.OWL_CABIN)));
    }

    @Test
    void cabinHasRoomForOnlyOneVisitor() {
        school.place("owl", Location.OWL_CABIN);
        school.place("eeyore", Location.SCHOOL_HALL);
        school.place("piglet", Location.SCHOOL_HALL);
        assertNull(authorizer.checkAccess(eeyore, enter(eeyore, Location.OWL_CABIN)));

        school.place("eeyore", Location.OWL_CABIN);
        assertEquals("не выполнено условие «в кабинете директора есть свободное место»",
                authorizer.checkAccess(piglet, enter(piglet, Location.OWL_CABIN)));

        school.remove("eeyore");
        assertNull(authorizer.checkAccess(piglet, enter(piglet, Location.OWL_CABIN)));
    }

    @Test
    void classHoldsNoMoreThanFourPeople() {
        school.place("piglet", Location.SCHOOL_HALL);
        for (String login : List.of("tigger", "rabbit", "owl", "pooh")) {
            school.place(login, Location.CLASS_A);
        }
        assertEquals("не выполнено условие «в классе есть свободные места»",
                authorizer.checkAccess(piglet, enter(piglet, Location.CLASS_A)));
        assertNull(authorizer.checkAccess(piglet, enter(piglet, Location.CLASS_B)), "соседний класс свободен");

        school.remove("pooh");
        assertNull(authorizer.checkAccess(piglet, enter(piglet, Location.CLASS_A)));
    }

    /** Ученик заходит только в свой класс и только до звонка. */
    @Test
    void studentEntersOnlyOwnClassAndNotDuringLesson() {
        school.place("roo", Location.SCHOOL_HALL);
        assertNull(authorizer.checkAccess(roo, enter(roo, Location.CLASS_A)));
        assertEquals("не выполнено условие «это класс самого ученика»",
                authorizer.checkAccess(roo, enter(roo, Location.CLASS_B)));

        school.setLessonOngoing('A', true);
        assertEquals("не выполнено условие «урок в классе ещё не начался»",
                authorizer.checkAccess(roo, enter(roo, Location.CLASS_A)));
        assertEquals("не выполнено условие «это класс самого ученика»",
                authorizer.checkAccess(roo, enter(roo, Location.CLASS_B)), "чужой класс остаётся чужим");

        school.setLessonOngoing('A', false);
        assertNull(authorizer.checkAccess(roo, enter(roo, Location.CLASS_A)));
    }

    /** Ученик приходит в школу, когда в ней дежурит охрана или уже есть его родитель. */
    @Test
    void studentComesToSchoolWithGuardOrGuardian() {
        assertNull(authorizer.checkAccess(roo, enter(roo, Location.SCHOOL_HALL)), "охранник на посту");

        school.remove("pooh");
        assertEquals("не выполнено условие «выполнено хотя бы одно из условий: "
                        + "(в школе дежурит охрана; родитель ученика находится в школе)»",
                authorizer.checkAccess(roo, enter(roo, Location.SCHOOL_HALL)));

        school.place("kanga", Location.CLASS_A); // мама уже внутри школы
        assertNull(authorizer.checkAccess(roo, enter(roo, Location.SCHOOL_HALL)), "родитель в школе");

        school.remove("kanga");
        assertNotNull(authorizer.checkAccess(roo, enter(roo, Location.SCHOOL_HALL)));
    }

    @Test
    void parentNeedsOpenEntranceWorkingHoursAndGuard() {
        assertNull(authorizer.checkAccess(kanga, enter(kanga, Location.SCHOOL_HALL)));
        school.setEntranceOpen(false);
        assertEquals("не выполнено условие «вход в школу открыт»",
                authorizer.checkAccess(kanga, enter(kanga, Location.SCHOOL_HALL)));
        school.setEntranceOpen(true);

        school.setHour(22);
        assertEquals("не выполнено условие «сейчас рабочее время школы»",
                authorizer.checkAccess(kanga, enter(kanga, Location.SCHOOL_HALL)));
        school.setHour(10);

        school.remove("pooh");
        assertEquals("не выполнено условие «в школе дежурит охрана»",
                authorizer.checkAccess(kanga, enter(kanga, Location.SCHOOL_HALL)));
    }

    /** Нельзя выйти оттуда, где не находишься; «leave» без цели покрывает любую зону. */
    @Test
    void leavingRequiresBeingThere() {
        assertEquals(INSIDE, authorizer.checkAccess(owl, leave(owl, Location.SCHOOL_HALL)));
        assertEquals(INSIDE, authorizer.checkAccess(eeyore, leave(eeyore, Location.TEACHERS_ROOM)));

        school.place("owl", Location.CLASS_B);
        assertNull(authorizer.checkAccess(owl, leave(owl, Location.CLASS_B)));
        assertNull(authorizer.checkAccess(owl, leave(owl, Location.SCHOOL_HALL)));
    }

    /** Посетители читают журнал только из школы и никогда его не правят; персонал правит. */
    @Test
    void visitorsReadJournalOnlyInsideSchoolAndNeverEditIt() {
        assertEquals(INSIDE, authorizer.checkAccess(roo, watch(roo, "journal")));
        assertEquals(INSIDE, authorizer.checkAccess(kanga, watch(kanga, "journal")));

        school.place("roo", Location.SCHOOL_HALL);
        school.place("kanga", Location.CLASS_A);
        assertNull(authorizer.checkAccess(roo, watch(roo, "journal")));
        assertNull(authorizer.checkAccess(kanga, watch(kanga, "journal")));
        assertEquals(NO_PERMISSION, authorizer.checkAccess(roo, edit(roo, "journal")));
        assertEquals(NO_PERMISSION, authorizer.checkAccess(kanga, edit(kanga, "journal")));

        assertNull(authorizer.checkAccess(piglet, edit(piglet, "journal")), "учитель правит журнал");
        assertNull(authorizer.checkAccess(piglet, watch(piglet, "journal")));
        assertEquals(NO_PERMISSION, authorizer.checkAccess(pooh, watch(pooh, "journal")), "охрана не читает журнал");
    }

    /** findPermission ищет право по действию и цели, не глядя на условия. */
    @Test
    void findPermissionReturnsTheMatchingRule() {
        assertEquals("enter:school", authorizer.findPermission(eeyore, enter(eeyore, Location.SCHOOL_HALL)).getName());
        assertEquals("enter:class", authorizer.findPermission(eeyore, enter(eeyore, Location.CLASS_D)).getName());
        assertEquals("enter:cabin", authorizer.findPermission(eeyore, enter(eeyore, Location.OWL_CABIN)).getName());
        assertEquals("enter:room", authorizer.findPermission(eeyore, enter(eeyore, Location.TEACHERS_ROOM)).getName());
        assertEquals("leave", authorizer.findPermission(eeyore, leave(eeyore, Location.CLASS_D)).getName());
        assertEquals("watch:journal", authorizer.findPermission(eeyore, watch(eeyore, "journal")).getName());
        assertEquals("edit:journal", authorizer.findPermission(eeyore, edit(eeyore, "journal")).getName());
        assertEquals("enter", authorizer.findPermission(owl, enter(owl, Location.CLASS_D)).getName());
        assertEquals("edit", authorizer.findPermission(robin, edit(robin, "anything")).getName());
        assertNull(authorizer.findPermission(owl, edit(owl, "journal")));
        assertNull(authorizer.findPermission(pooh, enter(pooh, Location.OWL_CABIN)));
        assertNull(authorizer.findPermission(roo, edit(roo, "journal")));
    }

    /** Единый метод из задания: authorize(user, permission, conditions). */
    @Test
    void unifiedAuthorizeChecksPermissionHolderAndConditions() {
        school.place("eeyore", Location.SCHOOL_HALL);
        AccessRequest toCabin = enter(eeyore, Location.OWL_CABIN);
        Permission permission = authorizer.findPermission(eeyore, toCabin);
        assertTrue(permission instanceof DirectorRoomAccessAllowed);

        // директора нет в кабинете — условие самого разрешения не выполнено
        assertFalse(authorizer.authorize(eeyore, permission, List.of()));
        school.place("owl", Location.OWL_CABIN);
        assertTrue(authorizer.authorize(eeyore, permission, List.of()));

        // дополнительное условие из списка проверяется вместе с условиями разрешения
        assertFalse(authorizer.authorize(eeyore, permission, List.of(DirectorPresenceCondition.absent())));
        assertTrue(authorizer.authorize(eeyore, permission, List.of(DirectorPresenceCondition.inCabin())));
        school.setHour(23);
        assertFalse(authorizer.authorize(eeyore, permission, List.of(new WorkingHoursCondition())));
        school.setHour(10);

        // разрешение можно собрать отдельно: данные о директоре придут из списка условий
        Permission assembled = new DirectorRoomAccessAllowed(new InsideSchoolCondition());
        assertFalse(authorizer.authorize(eeyore, assembled, List.of()), "нет данных о директоре");
        assertTrue(authorizer.authorize(eeyore, assembled, List.of(DirectorPresenceCondition.inCabin())));
        school.place("owl", Location.TEACHERS_ROOM);
        assertFalse(authorizer.authorize(eeyore, assembled, List.of(DirectorPresenceCondition.inCabin())));
        assertTrue(authorizer.authorize(eeyore, assembled, List.of(DirectorPresenceCondition.absent())));
        school.place("owl", Location.OWL_CABIN);

        // то же с правом другого типа: ученик входит в класс, если уже в школе
        Permission enterClass = new EnterAnyClassPermission("enter:class", "вход: учебный класс",
                new InsideSchoolCondition());
        assertFalse(authorizer.authorize(roo, enterClass, List.of()));
        school.place("roo", Location.SCHOOL_HALL);
        assertTrue(authorizer.authorize(roo, enterClass, List.of()));
        assertFalse(authorizer.authorize(roo, enterClass, List.of(DirectorPresenceCondition.absent())));

        // пользователь должен обладать этим разрешением — у охранника его нет
        assertFalse(authorizer.authorize(pooh, permission, List.of()));
        assertFalse(authorizer.authorize(pooh, new EnterAreaPermission("enter:room", "вход: Учительская",
                Location.TEACHERS_ROOM), List.of()));
        assertTrue(authorizer.authorize(pooh, new EnterAreaPermission("enter:school", "вход: Школа",
                Location.SCHOOL_HALL), List.of()));

        // то же для явно заданного запроса
        assertFalse(authorizer.authorize(eeyore, permission, List.of(), enter(eeyore, Location.TEACHERS_ROOM)));
        assertTrue(authorizer.authorize(eeyore, permission, List.of(), toCabin));
    }
}
