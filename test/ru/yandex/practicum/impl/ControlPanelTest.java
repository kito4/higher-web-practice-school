package ru.yandex.practicum.impl;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.yandex.practicum.SecureDatabase;
import ru.yandex.practicum.model.Journal;
import ru.yandex.practicum.model.Location;
import ru.yandex.practicum.world.School;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Управляющее меню: меняет состояние школы напрямую и показывает его в отчётах. */
class ControlPanelTest {

    private SecureStateImpl state;
    private School school;
    private ControlPanel panel;

    @BeforeEach
    void setUp() {
        state = new SecureStateImpl();
        school = state.getSchool();
        panel = new ControlPanel(school);
    }

    @Test
    void moveCommandRelocatesAnyUser() {
        assertEquals("пользователь owl перемещён: Кабинет директора", control("1", "owl", "2"));
        assertEquals(Location.OWL_CABIN, school.locationOf("owl"));
        assertTrue(school.isDirectorInCabin());

        assertEquals("пользователь owl перемещён: Класс D", control("1", "owl", "4", "d"));
        assertEquals(Location.CLASS_D, school.locationOf("owl"));
        assertFalse(school.isDirectorInCabin());

        assertEquals("пользователь pooh выведен из школы", control("1", "pooh", "0"));
        assertNull(school.locationOf("pooh"));
        assertTrue(school.peopleIn(Location.SCHOOL_HALL).isEmpty());
    }

    @Test
    void lessonHourAndEntranceCommandsChangeSchoolRegime() {
        assertEquals("в классе A начался урок", control("2", "A"));
        assertTrue(school.isLessonOngoing('A'));
        assertEquals("в классе A закончился урок", control("2", "a"));
        assertFalse(school.isLessonOngoing('A'));

        assertEquals("установлено время 21:00", control("3", "21"));
        assertEquals(21, school.getHour());

        assertEquals("вход в школу закрыт", control("4", "off"));
        assertFalse(school.isEntranceOpen());
        assertEquals("вход в школу открыт", control("4", "ON"));
        assertTrue(school.isEntranceOpen());
    }

    @Test
    void noteCommandAddsJournalEntryOnBehalfOfUser() {
        int before = school.getJournal().size();
        assertEquals("в журнал добавлена запись: [Школа] Линейка перенесена",
                control("5", "owl", "hall", "Линейка", "перенесена"));
        assertEquals("в журнал добавлена запись: [Класс B] Собрание", control("5", "piglet", "B", "Собрание"));
        assertEquals(before + 2, school.getJournal().size());

        List<Journal.Entry> entries = school.getJournal().getAll();
        assertEquals("owl", entries.get(before).getAuthor());
        assertEquals(Location.SCHOOL_HALL, entries.get(before).getScope());
        assertEquals("Линейка перенесена", entries.get(before).getText());
        assertEquals(Location.CLASS_B, entries.get(before + 1).getScope());
    }

    @Test
    void permissionsCommandExplainsUserRules() {
        String teacher = control("6", "eeyore");
        assertTrue(teacher.contains("🐴 eeyore [TEACHER]"), teacher);
        assertTrue(teacher.contains("TEACHER (учитель)"), teacher);
        assertTrue(teacher.contains("enter:cabin — вход: Кабинет директора"), teacher);
        assertTrue(teacher.contains("директор находится в кабинете"), teacher);
        assertTrue(teacher.contains("edit:journal — редактирование: журнал"), teacher);

        String guard = control("6", "pooh");
        assertTrue(guard.contains("enter:school — вход: Школа"), guard);
        assertTrue(guard.contains("leave:school — выход: Школа"), guard);
        assertFalse(guard.contains("enter:cabin"), guard);

        String everyone = control("7");
        for (String login : SecureDatabase.USERS) {
            assertTrue(everyone.contains(login), login);
        }
        assertTrue(everyone.contains("GUARD (охранник)"), everyone);
        assertTrue(everyone.contains("ADMIN (администратор)"), everyone);
        assertTrue(lineOf(everyone, "pooh").endsWith("Школа"), "охранник на посту");
        assertTrue(lineOf(everyone, "owl").endsWith("вне школы"));
    }

    @Test
    void reportsGoToTheActionHistory() {
        control("1", "owl", "2");
        control("3", "18");
        control("4", "off");
        assertEquals(List.of(
                "10:00 управление: пользователь owl перемещён: Кабинет директора",
                "18:00 управление: установлено время 18:00", // отчёт штампуется уже новым временем
                "18:00 управление: вход в школу закрыт"), school.getActionHistory());

        // справочные команды и ошибки в историю не попадают
        control("6", "owl");
        control("7");
        control("9");
        assertEquals(3, school.getActionHistory().size());
    }

    @Test
    void wrongCommandsReportErrorsAndLeaveSchoolUnchanged() {
        assertEquals("Неизвестная управляющая команда: 9", control("9"));
        assertEquals("Неизвестная управляющая команда: 0", control("0"));
        assertEquals("Ошибка: пустая команда", panel.execute());
        assertEquals("Ошибка: пустая команда", panel.execute((String[]) null));
        assertEquals("Ошибка: формат команды: 1 <логин> <зона 1–4 или 0> [буква класса]", control("1"));
        assertEquals("Ошибка: нет такого пользователя: heffalump", control("1", "heffalump", "1"));
        assertEquals("Ошибка: нет такой зоны: 7", control("1", "owl", "7"));
        assertEquals("Ошибка: нет такой зоны: -1", control("1", "owl", "-1"));
        assertEquals("Ошибка: нет такой зоны: 4", control("1", "owl", "4"));
        assertEquals("Ошибка: нет такой зоны: 4 E", control("1", "owl", "4", "E"));
        assertEquals("Ошибка: ожидается число, получено два", control("1", "owl", "два"));
        assertEquals("Ошибка: формат команды: 2 <класс A–D>", control("2"));
        assertEquals("Ошибка: нет такого класса: E", control("2", "E"));
        assertEquals("Ошибка: ожидается число, получено вечером", control("3", "вечером"));
        assertEquals("Ошибка: Час должен быть в диапазоне 0–23, получено 25", control("3", "25"));
        assertEquals("Ошибка: формат команды: 4 <on или off>", control("4"));
        assertEquals("Ошибка: ожидается on или off, получено maybe", control("4", "maybe"));
        assertEquals("Ошибка: нет такой зоны: cabinet", control("5", "owl", "cabinet", "текст"));
        assertEquals("Ошибка: формат команды: 5 <логин> <hall или класс A–D> <текст записи>",
                control("5", "owl", "hall"));
        assertEquals("Ошибка: нет такого пользователя: heffalump", control("5", "heffalump", "hall", "текст"));
        assertEquals("Ошибка: формат команды: 6 <логин>", control("6"));
        assertEquals("Ошибка: нет такого пользователя: heffalump", control("6", "heffalump"));

        // ни одна ошибочная команду не изменила школу
        assertNull(school.locationOf("owl"));
        assertEquals(Location.SCHOOL_HALL, school.locationOf("pooh"));
        assertEquals(10, school.getHour());
        assertTrue(school.isEntranceOpen());
        assertTrue(school.getOngoingLessons().isEmpty());
        assertTrue(school.getActionHistory().isEmpty());
    }

    /** Смысл управляющего меню: подготовить ситуацию и увидеть, как на неё реагирует авторизация. */
    @Test
    void controlCommandsOpenAndCloseAccessForUsers() {
        state.doAction("login", "eeyore", "4$");
        state.doAction("eeyore", "E", "1");
        assertTrue(state.doAction("eeyore", "E", "2").contains("вход запрещён"), "директора нет в кабинете");

        control("1", "owl", "2");
        assertTrue(state.doAction("eeyore", "E", "2").contains("вход разрешён"), "директор на месте");
        // состояние школы после управляющей команды показывает перемещение
        assertTrue(state.getAreaList().get(Location.OWL_CABIN.ordinal()).toString().contains("owl"));

        state.doAction("eeyore", "Q");
        state.doAction("login", "roo", "5%");
        assertTrue(state.doAction("roo", "E", "1").contains("вход разрешён"));
        control("2", "A");
        assertTrue(state.doAction("roo", "E", "4", "A").contains("урок"), "после звонка в класс не заходят");
    }

    @Test
    void helpListsEveryControlCommand() {
        List<String> help = ControlPanel.help();
        assertEquals(8, help.size());
        for (int command = 1; command <= 7; command++) {
            assertTrue(help.get(command - 1).startsWith(command + " "), help.get(command - 1));
        }
        assertTrue(help.get(7).startsWith("0 "));
    }

    private String control(String... args) {
        return state.doAction(SecureStateImpl.CONTROL_ACTION, args);
    }

    /** Строка отчёта, в которой упомянут пользователь. */
    private static String lineOf(String report, String login) {
        for (String line : report.split("\n")) {
            if (line.contains(login)) {
                return line.strip();
            }
        }
        return "";
    }
}
