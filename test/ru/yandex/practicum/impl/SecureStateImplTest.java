package ru.yandex.practicum.impl;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.yandex.practicum.model.Location;
import ru.yandex.practicum.world.School;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Реализация SecureState: контракт скелета и поведение, не связанное с самими правилами. */
class SecureStateImplTest {

    private SecureStateImpl state;

    @BeforeEach
    void setUp() {
        state = new SecureStateImpl();
    }

    @Test
    void loginNeedsBothLoginAndPassword() {
        assertEquals("Пустая команда", state.doAction("login"));
        assertNull(state.doAction("login", "owl"));
        assertNull(state.currentUser());
        assertTrue(state.getActionHistory().isEmpty(), "неполный ввод в историю не попадает");

        assertNull(state.doAction("login", "owl", "wrong"));
        assertNull(state.doAction("login", "who", "7&"));
        assertNull(state.currentUser());
        assertEquals("10:00 вход в систему отклонён: неверный логин или пароль",
                state.getActionHistory().get(0));
        assertEquals(2, state.getActionHistory().size());
    }

    @Test
    void failedLoginDoesNotReplaceTheCurrentSession() {
        state.doAction("login", "owl", "7&");
        assertNull(state.doAction("login", "eeyore", "wrong"));
        assertEquals("owl", state.currentUser());
        assertTrue(state.doAction("owl", "E", "1").contains("вход разрешён"));
    }

    @Test
    void unknownOrIncompleteCommandsAreReported() {
        assertEquals("Пустая команда", state.doAction("eeyore"));
        state.doAction("login", "owl", "7&");
        assertEquals("Неизвестная команда: Z", state.doAction("owl", "Z"));
        assertTrue(state.doAction("owl", "E").contains("Ошибка: укажите зону"));
        assertTrue(state.doAction("owl", "E", "abc").contains("Ошибка: укажите зону"));
        assertTrue(state.doAction("owl", "E", "4").contains("Ошибка: укажите зону"));
        assertTrue(state.doAction("owl", "E", "4", "E").contains("Ошибка: укажите зону"));
        assertTrue(state.doAction("owl", "W").contains("текст записи не может быть пустым"));
        assertNull(state.doAction("owl", "X"), "X завершает программу");
        assertEquals(1, state.getActionHistory().size(), "ошибки ввода в историю не попадают");
    }

    @Test
    void commandsAreCaseInsensitive() {
        state.doAction("login", "owl", "7&");
        assertTrue(state.doAction("owl", "e", "2").contains("вход разрешён"));
        assertTrue(state.doAction("owl", "l").contains("в холл школы"));
        assertTrue(state.doAction("owl", "e", "4", "d").contains("Класс D"));
        assertTrue(state.doAction("owl", "q").contains("выход из системы"));
        assertNull(state.currentUser());
    }

    @Test
    void enteringSameZoneTwiceNeedsNoAuthorization() {
        state.doAction("login", "pooh", "1!"); // охранник уже в холле
        String again = state.doAction("pooh", "E", "1");
        assertTrue(again.contains("уже находится здесь: Школа"), again);
        assertFalse(again.contains("вход разрешён"));
        // в истории остаётся только запись о входе в систему
        assertEquals(1, state.getActionHistory().size());
        assertTrue(state.getActionHistory().get(0).toString().contains("вход в систему"));
    }

    /** Текст записи собирается из слов; запись относится к классу, где стоит автор. */
    @Test
    void journalTextIsJoinedAndScopedToTheAuthorsClass() {
        state.doAction("login", "piglet", "2@");
        state.doAction("piglet", "E", "1");
        state.doAction("piglet", "E", "4", "B");
        String added = state.doAction("piglet", "W", "Собрание", "в", "пятницу");
        assertTrue(added.contains("[Класс B] Собрание в пятницу"), added);

        // ученику класса A эта запись не видна, а запись своего класса — видна
        state.doAction("piglet", "Q");
        state.doAction("login", "roo", "5%");
        state.doAction("roo", "E", "1");
        String studentView = state.doAction("roo", "J");
        assertFalse(studentView.contains("Собрание в пятницу"), studentView);
        assertTrue(studentView.contains("Контрольная по математике в пятницу"), studentView);
    }

    @Test
    void areaListAndHistoryAreCopies() {
        List<Object> areas = state.getAreaList();
        assertEquals(Location.values().length + 2, areas.size());
        assertEquals("Школа: 🐻 pooh", areas.get(0));
        String outside = String.valueOf(areas.get(areas.size() - 1));
        assertTrue(outside.startsWith("Вне школы: 🐷 piglet"), outside);
        assertTrue(outside.contains("🦉 owl"), outside);
        assertFalse(outside.contains("pooh"), "охранник в школе: " + outside);

        List<Object> history = state.getActionHistory();
        assertTrue(history.isEmpty());
        state.doAction("login", "owl", "7&");
        assertTrue(history.isEmpty(), "ранее полученная история — копия");
        assertEquals(List.of("10:00 🦉 owl [CHIEF] — вход в систему"), state.getActionHistory());
    }

    /** После выхода из системы человек остаётся там, где был, — это видно следующему пользователю. */
    @Test
    void userStaysWhereHeWasAfterLogout() {
        state.doAction("login", "owl", "7&");
        state.doAction("owl", "E", "1");
        state.doAction("owl", "E", "2");
        state.doAction("owl", "Q");
        assertNull(state.currentUser());
        assertEquals(Location.OWL_CABIN, state.getSchool().locationOf("owl"));

        state.doAction("login", "roo", "5%");
        assertEquals("roo", state.currentUser());
        assertTrue(state.getAreaList().get(Location.OWL_CABIN.ordinal()).toString().contains("owl"));
    }

    @Test
    void emptySchoolCanBeInjected() {
        SecureStateImpl custom = new SecureStateImpl(new School());
        assertNull(custom.doAction("login", "owl", "7&"), "в пустой школе нет пользователей");
        assertEquals("10:00 вход в систему отклонён: неверный логин или пароль", custom.getActionHistory().get(0));
        assertEquals("Школа: никого", custom.getAreaList().get(0));
        assertEquals("Вне школы: никого", custom.getAreaList().get(custom.getAreaList().size() - 1));
        assertEquals(0, custom.getSchool().getUsers().size());
    }
}
