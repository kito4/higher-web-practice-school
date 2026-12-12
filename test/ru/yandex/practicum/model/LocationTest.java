package ru.yandex.practicum.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** Зоны школы и их соответствие номерам из меню пользователя. */
class LocationTest {

    @Test
    void menuNumbersMapToZones() {
        assertEquals(Location.SCHOOL_HALL, Location.forMenu(1, null));
        assertEquals(Location.OWL_CABIN, Location.forMenu(2, null));
        assertEquals(Location.TEACHERS_ROOM, Location.forMenu(3, null));
        assertEquals(Location.CLASS_A, Location.forMenu(4, "A"));
        assertEquals(Location.CLASS_D, Location.forMenu(4, "d"), "буква класса нечувствительна к регистру");
        assertNull(Location.forMenu(4, null), "номер 4 требует букву класса");
        assertNull(Location.forMenu(4, "E"));
        assertNull(Location.forMenu(0, null));
        assertNull(Location.forMenu(5, "A"));
        assertNull(Location.forMenu(-1, null));
    }

    /** Меню нумерует зоны в порядке объявления: 1 — школа, 2 — кабинет директора, 3 — учительская. */
    @Test
    void firstThreeMenuNumbersFollowDeclarationOrder() {
        assertEquals(Location.SCHOOL_HALL, Location.values()[0]);
        assertEquals(Location.OWL_CABIN, Location.values()[1]);
        assertEquals(Location.TEACHERS_ROOM, Location.values()[2]);
        assertEquals(7, Location.values().length);
    }

    @Test
    void hallIsTheWholeSchoolAndRoomsAreInner() {
        for (Location area : Location.values()) {
            assertEquals(area != Location.SCHOOL_HALL, area.isInner(), area.name());
        }
        assertEquals("Школа", Location.SCHOOL_HALL.getTitle());
        assertEquals("Кабинет директора", Location.OWL_CABIN.getTitle());
        assertEquals("Учительская", Location.TEACHERS_ROOM.getTitle());
        assertEquals("Класс C", Location.CLASS_C.getTitle());
    }

    @Test
    void onlyClassesHaveALetter() {
        for (Location area : Location.values()) {
            assertEquals(area.name().startsWith("CLASS_"), area.isClass(), area.name());
        }
        assertEquals(Character.valueOf('B'), Location.CLASS_B.classLetter());
        assertNull(Location.OWL_CABIN.classLetter());
        assertNull(Location.SCHOOL_HALL.classLetter());
        assertEquals(Location.CLASS_C, Location.byClassLetter("C"));
        assertEquals(Location.CLASS_A, Location.byClassLetter("a"));
        assertNull(Location.byClassLetter("E"));
        assertNull(Location.byClassLetter(null));
    }
}
