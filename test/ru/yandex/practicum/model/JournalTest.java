package ru.yandex.practicum.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.yandex.practicum.world.School;
import ru.yandex.practicum.world.SchoolBootstrap;

import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Журнал — охраняемые данные школы: записи и то, кто какие из них видит. */
class JournalTest {

    private School school;
    private Journal journal;

    @BeforeEach
    void setUp() {
        school = SchoolBootstrap.createSchool();
        journal = new Journal();
        journal.add("owl", Location.SCHOOL_HALL, "Линейка в понедельник");
        journal.add("piglet", Location.CLASS_A, "Контрольная в пятницу");
        journal.add("tigger", Location.CLASS_B, "Экскурсия перенесена");
    }

    @Test
    void entriesRememberAuthorScopeAndText() {
        assertEquals(3, journal.size());
        Journal.Entry entry = journal.getAll().get(1);
        assertEquals("piglet", entry.getAuthor());
        assertEquals(Location.CLASS_A, entry.getScope());
        assertEquals("Контрольная в пятницу", entry.getText());
        assertEquals("[Класс A] Контрольная в пятницу — piglet", entry.toString());
        assertEquals("[Школа] Линейка в понедельник — owl", journal.getAll().get(0).toString());
    }

    /** Ученик класса A видит общие записи и записи своего класса. */
    @Test
    void studentSeesCommonEntriesAndEntriesOfOwnClass() {
        assertEquals(List.of("Линейка в понедельник", "Контрольная в пятницу"),
                texts(journal.visibleTo(school.findUser("roo"))));
    }

    /** Родитель видит общие записи и записи классов, где учатся его дети. */
    @Test
    void parentSeesCommonEntriesAndEntriesOfChildrenClasses() {
        assertEquals(List.of("Линейка в понедельник", "Контрольная в пятницу"),
                texts(journal.visibleTo(school.findUser("kanga"))));
    }

    @Test
    void staffSeesTheWholeJournal() {
        List<String> all = List.of("Линейка в понедельник", "Контрольная в пятницу", "Экскурсия перенесена");
        for (String login : List.of("pooh", "piglet", "owl", "robin")) {
            assertEquals(all, texts(journal.visibleTo(school.findUser(login))), login);
        }
    }

    /** Список, полученный из журнала, не меняется при добавлении новых записей. */
    @Test
    void takenListDoesNotChangeWithTheJournal() {
        List<Journal.Entry> taken = journal.getAll();
        journal.add("roo", Location.CLASS_B, "Новая запись");
        assertEquals(3, taken.size());
        assertEquals(4, journal.size());
        assertEquals(4, journal.getAll().size());
    }

    private static List<String> texts(List<Journal.Entry> entries) {
        return entries.stream().map(Journal.Entry::getText).collect(Collectors.toList());
    }
}
