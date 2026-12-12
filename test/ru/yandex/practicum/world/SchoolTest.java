package ru.yandex.practicum.world;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.yandex.practicum.SecureDatabase;
import ru.yandex.practicum.auth.SchoolEnvironment;
import ru.yandex.practicum.model.Journal;
import ru.yandex.practicum.model.Location;
import ru.yandex.practicum.model.Role;
import ru.yandex.practicum.model.User;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Школа: кто где находится, режим работы и снимок окружения для системы авторизации. */
class SchoolTest {

    private School school;

    @BeforeEach
    void setUp() {
        school = SchoolBootstrap.createSchool();
    }

    @Test
    void bootstrapRegistersEveryUserWithSecretsRolesAndSchoolAttributes() {
        assertEquals(SecureDatabase.USERS.length, school.getUsers().size());
        for (int i = 0; i < SecureDatabase.USERS.length; i++) {
            User user = school.findUser(SecureDatabase.USERS[i]);
            assertEquals(SecureDatabase.USER_ICONS.get(user.getLogin()), user.getIcon(), user.getLogin());
            assertTrue(user.getCredentials().matches(user.getLogin(), SecureDatabase.PASSWORDS[i]), user.getLogin());
            assertEquals(List.of(SecureDatabase.USER_ROLES[i]),
                    user.getRoles().stream().map(Role::getName).collect(Collectors.toList()), user.getLogin());
        }
        assertNull(school.findUser("heffalump"));

        User roo = school.findUser("roo");
        assertEquals(Character.valueOf('A'), roo.getSchoolClass());
        assertEquals(List.of("kanga"), roo.getGuardians());
        assertTrue(roo.hasRole(Role.STUDENT));

        User kanga = school.findUser("kanga");
        assertEquals(List.of(Character.valueOf('A')), kanga.getChildrenClasses());
        assertTrue(kanga.getGuardians().isEmpty());
        assertNull(school.findUser("piglet").getSchoolClass(), "у учителя нет класса");
        assertTrue(school.findUser("owl").hasRole(Role.CHIEF));
    }

    /** В начале дня охранник уже на посту, остальные — вне школы, кабинет директора пуст. */
    @Test
    void schoolStartsWithGuardOnPost() {
        assertEquals(Location.SCHOOL_HALL, school.locationOf("pooh"));
        assertEquals(List.of("pooh"), school.peopleIn(Location.SCHOOL_HALL));
        for (User user : school.getUsers()) {
            if (!user.getLogin().equals("pooh")) {
                assertNull(school.locationOf(user.getLogin()), user.getLogin());
            }
        }
        assertFalse(school.isDirectorInCabin());
        assertTrue(school.isEntranceOpen());
        assertEquals(10, school.getHour());
        assertTrue(school.getOngoingLessons().isEmpty());
        assertEquals(3, school.getJournal().size(), "журнал с записями");
    }

    /** Человек находится ровно в одной зоне: перемещение убирает его из прежней. */
    @Test
    void placeMovesPersonToExactlyOneZone() {
        assertTrue(school.place("pooh", Location.CLASS_A));
        assertEquals(Location.CLASS_A, school.locationOf("pooh"));
        assertTrue(school.peopleIn(Location.SCHOOL_HALL).isEmpty());

        assertTrue(school.place("pooh", Location.OWL_CABIN));
        assertTrue(school.peopleIn(Location.CLASS_A).isEmpty());
        assertEquals(List.of("pooh"), school.peopleIn(Location.OWL_CABIN));
        assertFalse(school.place("pooh", Location.OWL_CABIN), "уже там");
        assertTrue(school.isPresent(Location.OWL_CABIN, "pooh"));
        assertFalse(school.isPresent(Location.SCHOOL_HALL, "pooh"), "именно в холле его нет");
        assertTrue(school.isInside("pooh"));

        assertTrue(school.remove("pooh"));
        assertFalse(school.isInside("pooh"));
        assertFalse(school.remove("pooh"), "дважды из школы не выходят");
        assertNull(school.locationOf("pooh"));
    }

    @Test
    void directorIsInCabinOnlyWhenChiefSitsThere() {
        assertFalse(school.isDirectorInCabin());
        school.place("owl", Location.SCHOOL_HALL);
        assertFalse(school.isDirectorInCabin());
        school.place("robin", Location.OWL_CABIN);
        assertFalse(school.isDirectorInCabin(), "администратор в кабинете — ещё не директор");
        school.place("owl", Location.OWL_CABIN);
        assertTrue(school.isDirectorInCabin());
        school.place("owl", Location.TEACHERS_ROOM);
        assertFalse(school.isDirectorInCabin());
        school.place("owl", Location.OWL_CABIN);
        school.remove("owl");
        assertFalse(school.isDirectorInCabin());
    }

    /** Снимок — замороженная копия: система авторизации не видит изменений, сделанных после него. */
    @Test
    void snapshotIsFrozenAtTheMomentOfRequest() {
        SchoolEnvironment before = school.snapshot();
        assertTrue(before.isGuardOnDuty());
        assertEquals(10, before.getHour());
        assertTrue(before.isEntranceOpen());
        assertFalse(before.isLessonOngoing('A'));
        assertFalse(before.isDirectorInCabin());

        school.remove("pooh");
        school.setHour(23);
        school.setEntranceOpen(false);
        school.setLessonOngoing('A', true);
        school.place("owl", Location.OWL_CABIN);

        assertTrue(before.isGuardOnDuty());
        assertEquals(10, before.getHour());
        assertTrue(before.isEntranceOpen());
        assertFalse(before.isLessonOngoing('A'));
        assertFalse(before.isDirectorInCabin());

        SchoolEnvironment after = school.snapshot();
        assertFalse(after.isGuardOnDuty());
        assertEquals(23, after.getHour());
        assertFalse(after.isEntranceOpen());
        assertTrue(after.isLessonOngoing('A'));
        assertTrue(after.isDirectorInCabin());
        assertTrue(after.isInside("owl"));
        assertEquals(List.of("owl"), after.peopleIn(Location.OWL_CABIN));
    }

    @Test
    void hourMustBeInsideTheDay() {
        school.setHour(0);
        assertEquals(0, school.getHour());
        school.setHour(23);
        assertEquals(23, school.getHour());
        assertThrows(IllegalArgumentException.class, () -> school.setHour(24));
        assertThrows(IllegalArgumentException.class, () -> school.setHour(-1));
        assertEquals(23, school.getHour(), "после ошибки время не изменилось");
    }

    @Test
    void lessonsAreToggledPerClass() {
        school.setLessonOngoing('A', true);
        assertTrue(school.isLessonOngoing('A'));
        assertFalse(school.isLessonOngoing('B'));
        school.setLessonOngoing('A', true);
        assertEquals(Set.of('A'), school.getOngoingLessons(), "повторный звонок не дублирует урок");

        school.setLessonOngoing('C', true);
        assertEquals(Set.of('A', 'C'), school.getOngoingLessons());
        school.setLessonOngoing('A', false);
        assertEquals(Set.of('C'), school.getOngoingLessons());
    }

    @Test
    void renderStateShowsPeopleLessonsAndRegime() {
        List<String> lines = school.renderState();
        assertEquals(Location.values().length + 2, lines.size(), "по строке на зону, время и «вне школы»");
        assertEquals("Школа: 🐻 pooh", lines.get(Location.SCHOOL_HALL.ordinal()));
        assertEquals("Кабинет директора: никого", lines.get(Location.OWL_CABIN.ordinal()));
        assertEquals("Класс A: никого", lines.get(Location.CLASS_A.ordinal()));
        String regime = lines.get(lines.size() - 2);
        assertEquals("Время 10:00, вход открыт, директор вне кабинета", regime);
        String outside = lines.get(lines.size() - 1);
        assertTrue(outside.startsWith("Вне школы: "), outside);
        assertTrue(outside.contains("🦉 owl"), outside);
        assertFalse(outside.contains("pooh"), outside);

        school.place("owl", Location.OWL_CABIN);
        school.setLessonOngoing('B', true);
        school.setEntranceOpen(false);
        school.setHour(14);
        lines = school.renderState();
        assertEquals("Кабинет директора: 🦉 owl", lines.get(Location.OWL_CABIN.ordinal()));
        assertEquals("Класс B (идёт урок): никого", lines.get(Location.CLASS_B.ordinal()));
        assertEquals("Время 14:00, вход закрыт, директор в кабинете", lines.get(lines.size() - 2));
        assertFalse(lines.get(lines.size() - 1).contains("owl"), "Сова больше не вне школы");
    }

    @Test
    void journalAndHistoryGrowAndAreNotEditableFromOutside() {
        int seeded = school.getJournal().size();
        school.getJournal().add("roo", Location.CLASS_A, "Спасибо за урок");
        assertEquals(seeded + 1, school.getJournal().size());
        Journal.Entry last = school.getJournal().getAll().get(seeded);
        assertEquals("roo", last.getAuthor());
        assertEquals(Location.CLASS_A, last.getScope());
        assertEquals("Спасибо за урок", last.getText());

        assertTrue(school.getActionHistory().isEmpty());
        school.addActionToHistory("10:00 owl — вход в систему");
        assertEquals(List.of("10:00 owl — вход в систему"), school.getActionHistory());
        assertThrows(UnsupportedOperationException.class, () -> school.getActionHistory().add("подделка"));
        assertEquals(1, school.getActionHistory().size());
    }
}
