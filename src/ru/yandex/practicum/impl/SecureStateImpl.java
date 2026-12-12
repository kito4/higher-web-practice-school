package ru.yandex.practicum.impl;

import ru.yandex.practicum.SecureDatabase;
import ru.yandex.practicum.SecureState;
import ru.yandex.practicum.auth.AccessRequest;
import ru.yandex.practicum.auth.Authorizer;
import ru.yandex.practicum.model.Journal;
import ru.yandex.practicum.model.Location;
import ru.yandex.practicum.model.User;
import ru.yandex.practicum.world.School;
import ru.yandex.practicum.world.SchoolBootstrap;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Состояние защищённой школы — реализация интерфейса SecureState из задания.
 * Каждый запрос пользователя (вход в зону, выход, работа с журналом) проходит
 * через систему авторизации: Authorizer проверяет разрешения роли и их условия.
 * Результат каждого действия попадает в историю.
 */
public class SecureStateImpl implements SecureState {

    /** Служебное действие: вход в систему — doAction("login", логин, пароль). */
    public static final String LOGIN_ACTION = "login";
    /** Служебное действие: управляющая команда — doAction("control", команда, аргументы...). */
    public static final String CONTROL_ACTION = "control";

    private final School school;
    private final Authorizer authorizer;
    private final ControlPanel controlPanel;
    private String currentUser; // логин пользователя, выполнившего вход

    public SecureStateImpl() {
        this(SchoolBootstrap.createSchool());
    }

    /** Школа с заранее подготовленным состоянием — удобно для тестов. */
    public SecureStateImpl(School school) {
        this.school = school;
        this.authorizer = new Authorizer(school::snapshot);
        this.controlPanel = new ControlPanel(school);
    }

    @Override
    public List<Object> getAreaList() {
        return new ArrayList<Object>(school.renderState());
    }

    @Override
    public List<Object> getActionHistory() {
        return new ArrayList<Object>(school.getActionHistory());
    }

    /**
     * Обрабатывает одно действие.
     * <ul>
     *   <li>doAction("login", логин, пароль) — вход в систему; возвращает логин или null;</li>
     *   <li>doAction("control", команда, аргументы...) — управляющая команда служебного меню;</li>
     *   <li>doAction(логин, "E", "2") — команда меню от имени вошедшего пользователя:
     *       E — войти в зону, L — выйти, J — журнал, W — запись в журнал,
     *       H — история, Q — выход из системы, X — завершить программу.</li>
     * </ul>
     *
     * @return сообщение о результате действия
     */
    @Override
    public String doAction(String action, String... arguments) {
        String[] args = arguments == null ? new String[0] : arguments;
        if (args.length == 0) {
            return "Пустая команда";
        }
        if (LOGIN_ACTION.equals(action)) {
            return login(args);
        }
        if (CONTROL_ACTION.equals(action)) {
            return controlPanel.execute(args);
        }
        return userAction(action, args);
    }

    // ===== Вход и выход из системы =====

    private String login(String[] args) {
        if (args.length < 2) {
            return null;
        }
        User user = school.findUser(args[0]);
        if (user == null || !user.getCredentials().matches(args[0], args[1])) {
            record("вход в систему отклонён: неверный логин или пароль");
            return null;
        }
        currentUser = user.getLogin();
        record(user + " — вход в систему");
        return currentUser;
    }

    private String logout(User user) {
        currentUser = null;
        return record(user + " — выход из системы");
    }

    // ===== Команды меню =====

    private String userAction(String login, String[] args) {
        User user = currentUser == null ? null : school.findUser(currentUser);
        if (user == null || !user.getLogin().equals(login)) {
            return "Сначала выполните вход в систему";
        }
        switch (args[0].toUpperCase(Locale.ROOT)) {
            case "E":
                return enter(user, args);
            case "L":
                return leave(user);
            case "J":
                return watch(user);
            case "W":
                return edit(user, args);
            case "H":
                return String.join("\n", school.getActionHistory());
            case "Q":
                return logout(user);
            case "X":
                return null;
            default:
                return "Неизвестная команда: " + args[0];
        }
    }

    /** Вход в зону: номер из меню 1–3 или 4 с буквой класса. */
    private String enter(User user, String[] args) {
        Location target = parseArea(args);
        if (target == null) {
            return "Ошибка: укажите зону — 1, 2, 3 или 4 с буквой класса (например, E 4 A)";
        }
        if (school.locationOf(user.getLogin()) == target) {
            return user + " уже находится здесь: " + target.getTitle();
        }
        AccessRequest request = AccessRequest.enter(user, target);
        String reason = authorizer.checkAccess(user, request);
        if (reason != null) {
            return record(user + " — вход запрещён: " + target.getTitle() + " (" + reason + ")");
        }
        school.place(user.getLogin(), target);
        return record(user + " — вход разрешён: " + target.getTitle());
    }

    /** Выход из текущей зоны: из помещения — в холл школы, из холла — на улицу. */
    private String leave(User user) {
        Location current = school.locationOf(user.getLogin());
        if (current == null) {
            return user + " находится вне школы";
        }
        AccessRequest request = AccessRequest.leave(user, current);
        String reason = authorizer.checkAccess(user, request);
        if (reason != null) {
            return record(user + " — выход запрещён: " + current.getTitle() + " (" + reason + ")");
        }
        if (current.isInner()) {
            school.place(user.getLogin(), Location.SCHOOL_HALL);
            return record(user + " — выход разрешён: из «" + current.getTitle() + "» в холл школы");
        }
        school.remove(user.getLogin());
        return record(user + " — выход разрешён: покинул школу");
    }

    private String watch(User user) {
        AccessRequest request = AccessRequest.watch(user, SecureDatabase.DATA[0]);
        String reason = authorizer.checkAccess(user, request);
        if (reason != null) {
            return record(user + " — просмотр журнала запрещён (" + reason + ")");
        }
        List<Journal.Entry> entries = school.getJournal().visibleTo(user);
        record(user + " — просмотрел журнал");
        if (entries.isEmpty()) {
            return "Журнал пуст";
        }
        StringBuilder builder = new StringBuilder("-- [ Журнал ] --");
        for (Journal.Entry entry : entries) {
            builder.append("\n  ").append(entry);
        }
        return builder.toString();
    }

    private String edit(User user, String[] args) {
        String text = String.join(" ", Arrays.copyOfRange(args, 1, args.length)).trim();
        if (text.isEmpty()) {
            return "Ошибка: текст записи не может быть пустым";
        }
        AccessRequest request = AccessRequest.edit(user, SecureDatabase.DATA[0]);
        String reason = authorizer.checkAccess(user, request);
        if (reason != null) {
            return record(user + " — запись в журнал запрещена (" + reason + ")");
        }
        // запись относится к классу, где находится автор, или к школе в целом
        Location location = school.locationOf(user.getLogin());
        Location scope = location != null && location.isClass() ? location : Location.SCHOOL_HALL;
        school.getJournal().add(user.getLogin(), scope, text);
        return record(user + " — запись добавлена в журнал: [" + scope.getTitle() + "] " + text);
    }

    private Location parseArea(String[] args) {
        if (args.length < 2) {
            return null;
        }
        try {
            return Location.forMenu(Integer.parseInt(args[1]), args.length > 2 ? args[2] : null);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Записывает результат действия в историю и возвращает его как ответ пользователю. */
    private String record(String message) {
        school.addActionToHistory(String.format("%02d:00 %s", school.getHour(), message));
        return message;
    }

    // ===== Доступ к внутреннему состоянию (для меню и тестов) =====

    /** Логин пользователя, выполнившего вход, или null. */
    public String currentUser() {
        return currentUser;
    }

    public School getSchool() {
        return school;
    }

    public Authorizer getAuthorizer() {
        return authorizer;
    }
}
