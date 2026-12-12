package ru.yandex.practicum.auth;

import org.junit.jupiter.api.Test;
import ru.yandex.practicum.model.Credentials;
import ru.yandex.practicum.model.Location;
import ru.yandex.practicum.model.User;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Снимок окружения школы и запрос доступа — то, что читают условия (Condition). */
class SchoolEnvironmentTest {

    private final User user = new User("test", "🙂", new Credentials("test", "secret"), List.of());

    @Test
    void schoolHallMeansTheWholeBuilding() {
        SchoolEnvironment env = new SchoolEnvironment(Map.of(Location.OWL_CABIN, List.of("owl")),
                Set.of(), false, true, 10, List.of());
        assertTrue(env.isInside("owl"));
        assertTrue(env.isPresent(Location.SCHOOL_HALL, "owl"), "кабинет — часть школы");
        assertTrue(env.isPresent(Location.OWL_CABIN, "owl"));
        assertFalse(env.isPresent(Location.TEACHERS_ROOM, "owl"));
        assertFalse(env.isInside("roo"));
        assertFalse(env.isPresent(Location.SCHOOL_HALL, "roo"));
        assertEquals(List.of("owl"), env.peopleIn(Location.OWL_CABIN));
        assertEquals(1, env.countIn(Location.OWL_CABIN));
        assertEquals(List.of(), env.peopleIn(Location.CLASS_A), "зона, о которой не было данных");
        assertEquals(0, env.countIn(Location.CLASS_A));
    }

    /** Снимок — копия: дальнейшие изменения списков школы на него не влияют. */
    @Test
    void snapshotDoesNotShareCollectionsWithTheSchool() {
        List<String> hall = new ArrayList<>(List.of("pooh"));
        Set<Character> lessons = new HashSet<>();
        List<String> guards = new ArrayList<>(List.of("pooh"));
        SchoolEnvironment env = new SchoolEnvironment(Map.of(Location.SCHOOL_HALL, hall), lessons,
                false, true, 10, guards);
        assertTrue(env.isGuardOnDuty());
        assertFalse(env.isLessonOngoing('A'));

        hall.add("roo");
        lessons.add('A');
        guards.clear();

        assertEquals(List.of("pooh"), env.peopleIn(Location.SCHOOL_HALL));
        assertFalse(env.isLessonOngoing('A'));
        assertTrue(env.isGuardOnDuty());
    }

    @Test
    void workingHoursStartAtEightAndEndBeforeTwenty() {
        for (int hour = 0; hour < 24; hour++) {
            boolean expected = hour >= SchoolEnvironment.WORK_DAY_START && hour < SchoolEnvironment.WORK_DAY_END;
            assertEquals(expected, environment(Map.of(), hour).isWorkingHours(), "час " + hour);
        }
        assertTrue(environment(Map.of(), 8).isWorkingHours(), "начало дня включительно");
        assertTrue(environment(Map.of(), 19).isWorkingHours(), "последний рабочий час");
        assertFalse(environment(Map.of(), 20).isWorkingHours(), "в 20:00 день уже закончился");
        assertFalse(environment(Map.of(), 7).isWorkingHours());
    }

    @Test
    void flagsOfTheSchoolAreReadable() {
        SchoolEnvironment env = new SchoolEnvironment(Map.of(), Set.of('B'), true, false, 21, List.of("pooh"));
        assertTrue(env.isDirectorInCabin());
        assertFalse(env.isEntranceOpen());
        assertEquals(21, env.getHour());
        assertTrue(env.isLessonOngoing('B'));
        assertFalse(env.isLessonOngoing('A'));
        assertTrue(env.isGuardOnDuty());
        assertFalse(environment(Map.of(), 21).isGuardOnDuty(), "без охраны в школе");
        assertFalse(environment(Map.of(), 21).isDirectorInCabin());
    }

    @Test
    void accessRequestSaysWhoWhatAndWhere() {
        AccessRequest enter = AccessRequest.enter(user, Location.OWL_CABIN);
        assertSame(user, enter.getUser());
        assertEquals(AccessRequest.Action.ENTER, enter.getAction());
        assertEquals(Location.OWL_CABIN, enter.getArea());
        assertNull(enter.getData());
        assertEquals("вход: Кабинет директора", enter.toString());

        AccessRequest leave = AccessRequest.leave(user, Location.CLASS_A);
        assertEquals(AccessRequest.Action.LEAVE, leave.getAction());
        assertEquals("выход", leave.getAction().getTitle());
        assertEquals("выход: Класс A", leave.toString());

        AccessRequest watch = AccessRequest.watch(user, "journal");
        assertEquals(AccessRequest.Action.WATCH, watch.getAction());
        assertNull(watch.getArea());
        assertEquals("journal", watch.getData());
        assertEquals("просмотр: journal", watch.toString());

        assertEquals(AccessRequest.Action.EDIT, AccessRequest.edit(user, "journal").getAction());
        assertEquals("редактирование", AccessRequest.edit(user, "journal").getAction().getTitle());
    }

    /** Пустая школа на нужный час с открытым входом. */
    private static SchoolEnvironment environment(Map<Location, List<String>> people, int hour) {
        return new SchoolEnvironment(people, Set.of(), false, true, hour, List.of());
    }
}
