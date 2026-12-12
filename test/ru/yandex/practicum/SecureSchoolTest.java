package ru.yandex.practicum;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.yandex.practicum.impl.SecureStateImpl;

import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Сквозные тесты через интерфейс SecureState: вход в систему, команды меню
 * и то, как правила авторизации отвечают на изменения состояния школы.
 */
class SecureSchoolTest {

    private SecureState state;

    @BeforeEach
    void setUp() {
        state = new SecureStateImpl();
    }

    /** Сценарий из задания: Сова проходит в кабинет директора, Иа-Иа — нет. */
    @Test
    void taskScenarioOwlAndEeyore() {
        // Пользователь Сова авторизуется в системе.
        assertEquals("owl", state.doAction("login", "owl", "7&"));
        // Сова входит в школу, вход разрешён.
        assertTrue(state.doAction("owl", "E", "1").contains("вход разрешён"));
        // Сова входит в кабинет директора, вход разрешён.
        assertTrue(state.doAction("owl", "E", "2").contains("вход разрешён"));
        // Сова выходит из кабинета директора.
        assertTrue(state.doAction("owl", "L").contains("в холл школы"));
        // Пользователь Сова выходит из системы.
        assertTrue(state.doAction("owl", "Q").contains("выход из системы"));

        // Пользователь Иа-Иа авторизуется в системе.
        assertEquals("eeyore", state.doAction("login", "eeyore", "4$"));
        // Иа-Иа входит в школу, вход разрешён.
        assertTrue(state.doAction("eeyore", "E", "1").contains("вход разрешён"));
        // Иа-Иа пытается войти в кабинет директора — вход запрещён.
        String denied = state.doAction("eeyore", "E", "2");
        assertTrue(denied.contains("вход запрещён"), denied);
        assertTrue(denied.contains("директор находится в кабинете"), denied);
        // Иа-Иа остался в холле школы.
        assertTrue(line("Школа").contains("eeyore"));
        assertTrue(line("Кабинет директора").contains("никого"));
    }

    /** Учитель и родитель проходят к директору, только когда он в кабинете; мест хватает одному. */
    @Test
    void visitorsEnterCabinOnlyWithDirector() {
        state.doAction("login", "owl", "7&");
        state.doAction("owl", "E", "1");
        state.doAction("owl", "E", "2");
        state.doAction("owl", "Q");

        state.doAction("login", "eeyore", "4$");
        state.doAction("eeyore", "E", "1");
        assertTrue(state.doAction("eeyore", "E", "2").contains("вход разрешён"));
        state.doAction("eeyore", "Q");

        // В кабинете уже директор и посетитель — второго не пускают.
        state.doAction("login", "kanga", "??");
        state.doAction("kanga", "E", "1");
        String full = state.doAction("kanga", "E", "2");
        assertTrue(full.contains("вход запрещён"), full);
        assertTrue(full.contains("свободное место"), full);
    }

    @Test
    void wrongLoginOrPasswordIsRejected() {
        assertNull(state.doAction("login", "owl", "not-the-password"));
        assertNull(state.doAction("login", "who", "7&"));
        assertEquals("owl", state.doAction("login", "owl", "7&"));
    }

    /** Пока пользователь не вошёл в систему, команды меню не выполняются. */
    @Test
    void menuCommandsRequireLogin() {
        assertTrue(state.doAction("owl", "E", "1").contains("Сначала выполните вход"));
        assertTrue(state.doAction("owl", "J").contains("Сначала выполните вход"));

        state.doAction("login", "eeyore", "4$");
        // и не от имени другого пользователя
        assertTrue(state.doAction("owl", "E", "1").contains("Сначала выполните вход"));
        assertTrue(state.doAction("eeyore", "E", "1").contains("вход разрешён"));
    }

    /** Выход: из помещения — в холл школы, из холла — на улицу. */
    @Test
    void leaveGoesStepByStep() {
        state.doAction("login", "owl", "7&");
        assertTrue(state.doAction("owl", "L").contains("вне школы"));
        state.doAction("owl", "E", "1");
        state.doAction("owl", "E", "2");
        assertTrue(state.doAction("owl", "L").contains("в холл школы"));
        assertTrue(line("Школа").contains("owl"));
        assertTrue(state.doAction("owl", "L").contains("покинул школу"));
        assertFalse(line("Школа").contains("owl"));
        assertTrue(line("Вне школы").contains("owl"));
    }

    /** Ученик ходит только в свой класс и не заходит туда после звонка. */
    @Test
    void studentEntersOwnClassOnly() {
        state.doAction("login", "roo", "5%");
        // В класс нельзя попасть с улицы — сначала нужно войти в школу.
        assertTrue(state.doAction("roo", "E", "4", "A").contains("находится в школе"));
        assertTrue(state.doAction("roo", "E", "1").contains("вход разрешён"));

        String foreign = state.doAction("roo", "E", "4", "B");
        assertTrue(foreign.contains("вход запрещён") && foreign.contains("класс самого ученика"), foreign);
        assertTrue(line("Школа").contains("roo"), "после отказа ученик остался в холле");

        assertTrue(state.doAction("roo", "E", "4", "A").contains("вход разрешён"));
        assertTrue(line("Класс A").contains("roo"));
        assertTrue(state.doAction("roo", "L").contains("в холл школы"));

        state.doAction("control", "2", "A"); // начали урок
        String late = state.doAction("roo", "E", "4", "A");
        assertTrue(late.contains("вход запрещён") && late.contains("урок"), late);
    }

    /** Ученик входит в школу, если в ней дежурит охрана или находится его родитель. */
    @Test
    void studentNeedsGuardOrGuardian() {
        state.doAction("control", "1", "pooh", "0"); // охранник ушёл с поста
        state.doAction("login", "roo", "5%");
        assertTrue(state.doAction("roo", "E", "1").contains("вход запрещён"));

        state.doAction("control", "1", "kanga", "1"); // мама уже в школе
        assertTrue(state.doAction("roo", "E", "1").contains("вход разрешён"));
    }

    /** Родителя без охраны в школу не пускают. */
    @Test
    void parentNeedsGuardOnDuty() {
        state.doAction("control", "1", "pooh", "0");
        state.doAction("login", "kanga", "??");
        String denied = state.doAction("kanga", "E", "1");
        assertTrue(denied.contains("вход запрещён") && denied.contains("охрана"), denied);
    }

    /** Закрытый вход и ночное время останавливают посетителей, но не охрану. */
    @Test
    void closedEntranceAndNightStopVisitors() {
        state.doAction("control", "4", "off");
        state.doAction("login", "eeyore", "4$");
        assertTrue(state.doAction("eeyore", "E", "1").contains("вход в школу открыт"));

        state.doAction("control", "4", "on");
        state.doAction("control", "3", "23");
        assertTrue(state.doAction("eeyore", "E", "1").contains("рабочее время"));
        state.doAction("eeyore", "Q");

        state.doAction("control", "1", "pooh", "0");
        state.doAction("login", "pooh", "1!");
        assertTrue(state.doAction("pooh", "E", "1").contains("вход разрешён"));
    }

    /** Журнал: посетители читают его только в школе и видят лишь свои записи; править его может персонал. */
    @Test
    void journalVisibilityAndEditing() {
        state.doAction("login", "roo", "5%");
        assertTrue(state.doAction("roo", "J").contains("просмотр журнала запрещён"));
        state.doAction("roo", "E", "1");

        String studentView = state.doAction("roo", "J");
        assertTrue(studentView.contains("Общая линейка"), studentView);
        assertTrue(studentView.contains("Контрольная"), studentView);
        assertFalse(studentView.contains("Экскурсия"), studentView);
        assertTrue(state.doAction("roo", "W", "своим мнением").contains("запись в журнал запрещена"));
        state.doAction("roo", "Q");

        state.doAction("login", "piglet", "2@");
        state.doAction("piglet", "E", "1");
        assertTrue(state.doAction("piglet", "W", "Родительское собрание в пятницу").contains("запись добавлена"));
        String teacherView = state.doAction("piglet", "J");
        assertTrue(teacherView.contains("Экскурсия"), teacherView);
        assertTrue(teacherView.contains("Родительское собрание"), teacherView);
    }

    /** Охранник не ходит по помещениям школы, директор — ходит везде. */
    @Test
    void guardStaysInHallChiefGoesEverywhere() {
        state.doAction("login", "pooh", "1!");
        assertTrue(state.doAction("pooh", "E", "3").contains("нет подходящего разрешения"));
        state.doAction("pooh", "Q");

        state.doAction("login", "owl", "7&");
        assertTrue(state.doAction("owl", "E", "3").contains("вход разрешён"));
        assertTrue(state.doAction("owl", "E", "4", "D").contains("вход разрешён"));
        assertTrue(state.doAction("owl", "W", "запись").contains("нет подходящего разрешения"));
    }

    /** История действий собирает и разрешённые, и запрещённые действия. */
    @Test
    void historyCollectsAllowedAndDeniedActions() {
        state.doAction("login", "eeyore", "4$");
        state.doAction("eeyore", "E", "1");
        state.doAction("eeyore", "E", "2");

        String history = state.doAction("eeyore", "H");
        assertTrue(history.contains("вход запрещён"), history);
        assertTrue(history.contains("вход разрешён"), history);
        assertEquals(history, String.join("\n", state.getActionHistory().stream().map(Object::toString)
                .collect(Collectors.toList())));
    }

    /** Состояние школы показывает, кто где находится. */
    @Test
    void stateShowsWhereEveryoneIs() {
        assertTrue(line("Школа").contains("pooh"));
        assertTrue(line("Вне школы").contains("owl"));

        state.doAction("control", "1", "owl", "2");
        assertTrue(line("Кабинет директора").contains("owl"));
        assertFalse(line("Вне школы").contains("owl"));
        assertTrue(String.join("\n", state.getAreaList().stream().map(Object::toString)
                .collect(Collectors.toList())).contains("директор в кабинете"));
    }

    /** Строка состояния нужной зоны, например «Школа: 🐻 pooh». */
    private String line(String areaTitle) {
        for (Object line : state.getAreaList()) {
            if (((String) line).startsWith(areaTitle)) {
                return (String) line;
            }
        }
        return "";
    }
}
