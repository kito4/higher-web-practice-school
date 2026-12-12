package ru.yandex.practicum.conditions;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.yandex.practicum.auth.AccessRequest;
import ru.yandex.practicum.auth.SchoolEnvironment;
import ru.yandex.practicum.model.Location;
import ru.yandex.practicum.model.User;
import ru.yandex.practicum.permissions.EnterAreaPermission;
import ru.yandex.practicum.world.School;
import ru.yandex.practicum.world.SchoolBootstrap;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Условия авторизации. Окружение школы готовится напрямую (кто где находится,
 * время, режим входа), поэтому каждое правило проверяется и в случае «выполнено»,
 * и в случае «не выполнено».
 */
class ConditionsTest {

    private User pooh;    // охранник
    private User piglet;  // учитель
    private User kanga;   // родитель ученика roo
    private User roo;     // ученик класса A

    @BeforeEach
    void setUp() {
        School school = SchoolBootstrap.createSchool();
        pooh = school.findUser("pooh");
        piglet = school.findUser("piglet");
        kanga = school.findUser("kanga");
        roo = school.findUser("roo");
    }

    @Test
    void insideSchoolCondition() {
        InsideSchoolCondition condition = new InsideSchoolCondition();
        AccessRequest request = AccessRequest.enter(roo, Location.CLASS_A);
        assertEquals("пользователь находится в школе", condition.describe());
        assertFalse(condition.isSatisfied(day(List.of(), List.of(), List.of()), request));
        assertTrue(condition.isSatisfied(day(List.of("roo"), List.of(), List.of()), request));
        assertTrue(condition.isSatisfied(day(List.of(), List.of("roo"), List.of()), request),
                "внутренние помещения — тоже школа");
        assertFalse(condition.isSatisfied(day(List.of("pooh", "kanga"), List.of(), List.of()), request),
                "чужие люди в школе не помогают");
    }

    @Test
    void presentInAreaConditionChecksTheExactZone() {
        SchoolEnvironment env = day(List.of("pooh", "kanga"), List.of("roo"), List.of());

        PresentInAreaCondition inCabin = new PresentInAreaCondition(Location.OWL_CABIN);
        assertEquals("пользователь находится в зоне «Кабинет директора»", inCabin.describe());
        assertTrue(inCabin.isSatisfied(env, AccessRequest.leave(roo, Location.OWL_CABIN)));
        assertFalse(inCabin.isSatisfied(env, AccessRequest.leave(pooh, Location.OWL_CABIN)));

        // школа — это всё здание: тот, кто в кабинете, тоже находится в школе
        PresentInAreaCondition inSchool = new PresentInAreaCondition(Location.SCHOOL_HALL);
        assertEquals("пользователь находится в зоне «Школа»", inSchool.describe());
        assertTrue(inSchool.isSatisfied(env, AccessRequest.leave(roo, Location.OWL_CABIN)));
        assertTrue(inSchool.isSatisfied(env, AccessRequest.leave(pooh, Location.SCHOOL_HALL)));
        assertFalse(inSchool.isSatisfied(env, AccessRequest.leave(piglet, Location.SCHOOL_HALL)));

        PresentInAreaCondition anywhere = new PresentInAreaCondition(null);
        assertEquals("пользователь находится в школе", anywhere.describe());
        assertTrue(anywhere.isSatisfied(env, AccessRequest.leave(roo, Location.OWL_CABIN)));
        assertFalse(anywhere.isSatisfied(env, AccessRequest.leave(piglet, Location.TEACHERS_ROOM)));
    }

    /** Данные о директоре: «в кабинете» и «нет в кабинете» — взаимно противоположные проверки. */
    @Test
    void directorPresenceCondition() {
        AccessRequest request = AccessRequest.enter(kanga, Location.OWL_CABIN);
        SchoolEnvironment directorIn = environment(List.of(), List.of("owl"), List.of(), true, true, 10, false, List.of());
        SchoolEnvironment directorOut = environment(List.of("owl"), List.of(), List.of(), false, true, 10, false, List.of());

        DirectorPresenceCondition inCabin = DirectorPresenceCondition.inCabin();
        assertEquals("директор находится в кабинете", inCabin.describe());
        assertTrue(inCabin.isSatisfied(directorIn, request));
        assertFalse(inCabin.isSatisfied(directorOut, request));

        DirectorPresenceCondition absent = DirectorPresenceCondition.absent();
        assertEquals("директора нет в кабинете", absent.describe());
        assertTrue(absent.isSatisfied(directorOut, request));
        assertFalse(absent.isSatisfied(directorIn, request));
    }

    @Test
    void cabinNotFullCondition() {
        CabinNotFullCondition condition = new CabinNotFullCondition();
        AccessRequest request = AccessRequest.enter(piglet, Location.OWL_CABIN);
        assertTrue(condition.isSatisfied(day(List.of(), List.of(), List.of()), request));
        assertTrue(condition.isSatisfied(day(List.of(), List.of("owl"), List.of()), request),
                "директор и одно место для посетителя");
        assertFalse(condition.isSatisfied(day(List.of(), List.of("owl", "kanga"), List.of()), request),
                "посетитель уже у директора");
        assertEquals("в кабинете директора есть свободное место", condition.describe());
    }

    @Test
    void classNotFullCondition() {
        ClassNotFullCondition condition = new ClassNotFullCondition();
        AccessRequest toClassA = AccessRequest.enter(roo, Location.CLASS_A);
        assertEquals("в классе есть свободные места", condition.describe());
        assertTrue(condition.isSatisfied(day(List.of(), List.of(), List.of()), toClassA));
        assertTrue(condition.isSatisfied(day(List.of(), List.of(), List.of("a", "b", "c")), toClassA),
                "три места заняты, четвёртое свободно");
        assertFalse(condition.isSatisfied(day(List.of(), List.of(), List.of("a", "b", "c", "d")), toClassA));
        // свободные места считаются в запрошенном классе
        assertTrue(condition.isSatisfied(day(List.of(), List.of(), List.of("a", "b", "c", "d")),
                AccessRequest.enter(roo, Location.CLASS_B)));
        // условие относится только к входу в класс
        assertFalse(condition.isSatisfied(day(List.of(), List.of(), List.of()),
                AccessRequest.enter(roo, Location.TEACHERS_ROOM)));
        assertFalse(condition.isSatisfied(day(List.of(), List.of(), List.of()), AccessRequest.watch(roo, "journal")));
    }

    @Test
    void noLessonCondition() {
        NoLessonCondition condition = new NoLessonCondition();
        SchoolEnvironment lessonInA = environment(List.of(), List.of(), List.of(), false, true, 10, true, List.of());
        assertEquals("урок в классе ещё не начался", condition.describe());
        assertTrue(condition.isSatisfied(day(List.of(), List.of(), List.of()), AccessRequest.enter(roo, Location.CLASS_A)));
        assertFalse(condition.isSatisfied(lessonInA, AccessRequest.enter(roo, Location.CLASS_A)));
        assertTrue(condition.isSatisfied(lessonInA, AccessRequest.enter(roo, Location.CLASS_B)), "урок идёт в другом классе");
        assertFalse(condition.isSatisfied(lessonInA, AccessRequest.enter(roo, Location.OWL_CABIN)), "не класс");
        assertFalse(condition.isSatisfied(lessonInA, AccessRequest.watch(roo, "journal")));
    }

    @Test
    void workingHoursCondition() {
        WorkingHoursCondition condition = new WorkingHoursCondition();
        AccessRequest request = AccessRequest.enter(piglet, Location.SCHOOL_HALL);
        assertEquals("сейчас рабочее время школы", condition.describe());
        assertTrue(condition.isSatisfied(at(SchoolEnvironment.WORK_DAY_START), request), "первый рабочий час");
        assertTrue(condition.isSatisfied(at(12), request));
        assertTrue(condition.isSatisfied(at(SchoolEnvironment.WORK_DAY_END - 1), request), "последний рабочий час");
        assertFalse(condition.isSatisfied(at(SchoolEnvironment.WORK_DAY_END), request));
        assertFalse(condition.isSatisfied(at(SchoolEnvironment.WORK_DAY_START - 1), request));
        assertFalse(condition.isSatisfied(at(0), request));
        assertFalse(condition.isSatisfied(at(23), request));
    }

    @Test
    void guardOnDutyAndEntranceOpenConditions() {
        AccessRequest request = AccessRequest.enter(roo, Location.SCHOOL_HALL);
        SchoolEnvironment open = environment(List.of("pooh"), List.of(), List.of(), false, true, 10, false, List.of("pooh"));
        SchoolEnvironment closed = environment(List.of(), List.of(), List.of(), false, false, 10, false, List.of());

        assertEquals("в школе дежурит охрана", new GuardOnDutyCondition().describe());
        assertTrue(new GuardOnDutyCondition().isSatisfied(open, request));
        assertFalse(new GuardOnDutyCondition().isSatisfied(closed, request));

        assertEquals("вход в школу открыт", new EntranceOpenCondition().describe());
        assertTrue(new EntranceOpenCondition().isSatisfied(open, request));
        assertFalse(new EntranceOpenCondition().isSatisfied(closed, request));
    }

    @Test
    void ownClassCondition() {
        OwnClassCondition condition = new OwnClassCondition();
        SchoolEnvironment env = day(List.of(), List.of(), List.of());
        assertEquals("это класс самого ученика", condition.describe());
        assertTrue(condition.isSatisfied(env, AccessRequest.enter(roo, Location.CLASS_A)));
        assertFalse(condition.isSatisfied(env, AccessRequest.enter(roo, Location.CLASS_D)));
        assertFalse(condition.isSatisfied(env, AccessRequest.enter(roo, Location.TEACHERS_ROOM)), "не класс");
        assertFalse(condition.isSatisfied(env, AccessRequest.enter(piglet, Location.CLASS_A)), "у учителя нет своего класса");
    }

    @Test
    void guardianInSchoolCondition() {
        GuardianInSchoolCondition condition = new GuardianInSchoolCondition();
        AccessRequest request = AccessRequest.enter(roo, Location.SCHOOL_HALL);
        assertEquals("родитель ученика находится в школе", condition.describe());
        assertFalse(condition.isSatisfied(day(List.of(), List.of(), List.of()), request));
        assertFalse(condition.isSatisfied(day(List.of("pooh", "piglet"), List.of(), List.of()), request),
                "посторонние не в счёт");
        assertTrue(condition.isSatisfied(day(List.of("kanga"), List.of(), List.of()), request));
        assertTrue(condition.isSatisfied(day(List.of(), List.of("kanga"), List.of()), request),
                "родитель может быть в любом помещении школы");
        assertFalse(condition.isSatisfied(day(List.of("kanga"), List.of(), List.of()),
                AccessRequest.enter(piglet, Location.SCHOOL_HALL)), "у учителя нет родителей");
    }

    /** Составное условие «ИЛИ»: внутри могут быть и условия, и целые разрешения. */
    @Test
    void anyOfConditionNeedsOnlyOneVariant() {
        AccessRequest request = AccessRequest.enter(roo, Location.SCHOOL_HALL);
        SchoolEnvironment neither = environment(List.of(), List.of(), List.of(), false, false, 10, false, List.of());
        SchoolEnvironment guarded = environment(List.of("pooh"), List.of(), List.of(), false, false, 10, false, List.of("pooh"));

        AnyOfCondition guardOrOpen = new AnyOfCondition(new GuardOnDutyCondition(), new EntranceOpenCondition());
        assertEquals("выполнено хотя бы одно из условий: (в школе дежурит охрана; вход в школу открыт)", guardOrOpen.describe());
        assertFalse(guardOrOpen.isSatisfied(neither, request), "нет ни охраны, ни открытого входа");
        assertTrue(guardOrOpen.isSatisfied(guarded, request), "дежурит охрана");
        assertTrue(guardOrOpen.isSatisfied(day(List.of(), List.of(), List.of()), request), "открыт вход");

        // вариантами могут быть и целые разрешения — у них общий интерфейс AccessCheck
        SchoolEnvironment env = day(List.of(), List.of(), List.of());
        AnyOfCondition hallOrRoom = new AnyOfCondition(
                new EnterAreaPermission("enter:school", "вход: Школа", Location.SCHOOL_HALL),
                new EnterAreaPermission("enter:room", "вход: Учительская", Location.TEACHERS_ROOM));
        assertTrue(hallOrRoom.isSatisfied(env, AccessRequest.enter(roo, Location.SCHOOL_HALL)));
        assertTrue(hallOrRoom.isSatisfied(env, AccessRequest.enter(roo, Location.TEACHERS_ROOM)));
        assertFalse(hallOrRoom.isSatisfied(env, AccessRequest.enter(roo, Location.OWL_CABIN)));

        // разрешение внутри «ИЛИ» выполняется целиком — вместе со своими условиями
        AnyOfCondition openHallOrRoom = new AnyOfCondition(
                new EnterAreaPermission("enter:school", "вход: Школа", Location.SCHOOL_HALL, new EntranceOpenCondition()),
                new EnterAreaPermission("enter:room", "вход: Учительская", Location.TEACHERS_ROOM, new InsideSchoolCondition()));
        assertFalse(openHallOrRoom.isSatisfied(neither, AccessRequest.enter(roo, Location.SCHOOL_HALL)));
        assertTrue(openHallOrRoom.isSatisfied(day(List.of(), List.of(), List.of()), AccessRequest.enter(roo, Location.SCHOOL_HALL)));
    }

    // ===== Вспомогательные методы =====

    /** Обычный школьный день: вход открыт, 10:00, уроков нет, охраны нет. */
    private static SchoolEnvironment day(List<String> hall, List<String> cabin, List<String> classA) {
        return environment(hall, cabin, classA, false, true, 10, false, List.of());
    }

    /** Окружение на нужный час: пустая школа с открытым входом. */
    private static SchoolEnvironment at(int hour) {
        return environment(List.of(), List.of(), List.of(), false, true, hour, false, List.of());
    }

    /** Кто в холле, в кабинете директора и в классе A, а также остальные параметры школы. */
    private static SchoolEnvironment environment(List<String> hall, List<String> cabin, List<String> classA,
                                                 boolean directorInCabin, boolean entranceOpen, int hour,
                                                 boolean lessonInA, List<String> guards) {
        Map<Location, List<String>> people = new EnumMap<>(Location.class);
        for (Location area : Location.values()) {
            people.put(area, List.of());
        }
        people.put(Location.SCHOOL_HALL, hall);
        people.put(Location.OWL_CABIN, cabin);
        people.put(Location.CLASS_A, classA);
        return new SchoolEnvironment(people, lessonInA ? Set.of('A') : Set.of(), directorInCabin,
                entranceOpen, hour, guards);
    }
}
