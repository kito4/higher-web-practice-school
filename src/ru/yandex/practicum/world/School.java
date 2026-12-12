package ru.yandex.practicum.world;

import ru.yandex.practicum.auth.SchoolEnvironment;
import ru.yandex.practicum.model.Journal;
import ru.yandex.practicum.model.Location;
import ru.yandex.practicum.model.Role;
import ru.yandex.practicum.model.User;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Школа и её текущее состояние: кто из пользователей где находится,
 * в каких классах идут уроки, открыт ли вход, сколько времени; здесь же журнал
 * и история действий. По запросу отдаёт снимок окружения (SchoolEnvironment)
 * для системы авторизации.
 */
public class School {

    private final List<User> users = new ArrayList<>();
    private final Map<Location, List<String>> peopleByArea = new EnumMap<>(Location.class);
    private final Set<Character> lessons = new HashSet<>();
    private final Journal journal = new Journal();
    private final List<String> actionHistory = new ArrayList<>();

    private boolean entranceOpen = true;
    private int hour = 10;

    public School() {
        for (Location area : Location.values()) {
            peopleByArea.put(area, new ArrayList<>());
        }
    }

    // ===== Пользователи =====

    public void register(User user) {
        users.add(user);
    }

    public User findUser(String login) {
        for (User user : users) {
            if (user.getLogin().equals(login)) {
                return user;
            }
        }
        return null;
    }

    public List<User> getUsers() {
        return List.copyOf(users);
    }

    // ===== Перемещения =====

    /**
     * Перемещает человека в зону — из той зоны, где он был раньше.
     *
     * @return false, если он уже находится в этой зоне
     */
    public boolean place(String login, Location area) {
        if (isPresent(area, login)) {
            return false;
        }
        remove(login);
        peopleByArea.get(area).add(login);
        return true;
    }

    /** Выводит человека из школы. @return false, если он и так не был в школе. */
    public boolean remove(String login) {
        boolean removed = false;
        for (List<String> people : peopleByArea.values()) {
            removed |= people.remove(login);
        }
        return removed;
    }

    /** Зона, в которой сейчас находится человек, или null, если он вне школы. */
    public Location locationOf(String login) {
        for (Location area : Location.values()) {
            if (isPresent(area, login)) {
                return area;
            }
        }
        return null;
    }

    /** Находится ли человек именно в этой зоне (для школы — в холле, а не в помещениях). */
    public boolean isPresent(Location area, String login) {
        return peopleByArea.get(area).contains(login);
    }

    public boolean isInside(String login) {
        return locationOf(login) != null;
    }

    public List<String> peopleIn(Location area) {
        return List.copyOf(peopleByArea.get(area));
    }

    /** Директор у себя в кабинете, если там находится пользователь с ролью CHIEF. */
    public boolean isDirectorInCabin() {
        for (String login : peopleByArea.get(Location.OWL_CABIN)) {
            User user = findUser(login);
            if (user != null && user.hasRole(Role.CHIEF)) {
                return true;
            }
        }
        return false;
    }

    private List<String> guardsOnDuty() {
        List<String> guards = new ArrayList<>();
        for (User user : users) {
            if (user.hasRole(Role.GUARD) && isInside(user.getLogin())) {
                guards.add(user.getLogin());
            }
        }
        return guards;
    }

    // ===== Параметры школы (меняются управляющими командами) =====

    public boolean isEntranceOpen() {
        return entranceOpen;
    }

    public void setEntranceOpen(boolean entranceOpen) {
        this.entranceOpen = entranceOpen;
    }

    public int getHour() {
        return hour;
    }

    public void setHour(int hour) {
        if (hour < 0 || hour > 23) {
            throw new IllegalArgumentException("Час должен быть в диапазоне 0–23, получено " + hour);
        }
        this.hour = hour;
    }

    public boolean isLessonOngoing(char classLetter) {
        return lessons.contains(classLetter);
    }

    public void setLessonOngoing(char classLetter, boolean ongoing) {
        lessons.remove(classLetter);
        if (ongoing) {
            lessons.add(classLetter);
        }
    }

    public Set<Character> getOngoingLessons() {
        return Set.copyOf(lessons);
    }

    public Journal getJournal() {
        return journal;
    }

    public void addActionToHistory(String record) {
        actionHistory.add(record);
    }

    public List<String> getActionHistory() {
        return List.copyOf(actionHistory);
    }

    // ===== Снимок окружения и отображение =====

    /** Неизменяемый снимок состояния — то, что видит система авторизации. */
    public SchoolEnvironment snapshot() {
        return new SchoolEnvironment(peopleByArea, lessons, isDirectorInCabin(),
                entranceOpen, hour, guardsOnDuty());
    }

    /** Строки с состоянием школы: по одной на каждую зону и итоговая строка параметров. */
    public List<String> renderState() {
        List<String> lines = new ArrayList<>();
        for (Location area : Location.values()) {
            String lesson = area.isClass() && isLessonOngoing(area.classLetter()) ? " (идёт урок)" : "";
            lines.add(area.getTitle() + lesson + ": " + describePeople(peopleByArea.get(area)));
        }
        lines.add(String.format("Время %02d:00, вход %s, директор %s", hour,
                entranceOpen ? "открыт" : "закрыт",
                isDirectorInCabin() ? "в кабинете" : "вне кабинета"));
        List<String> outside = new ArrayList<>();
        for (User user : users) {
            if (!isInside(user.getLogin())) {
                outside.add(describeUser(user.getLogin()));
            }
        }
        lines.add("Вне школы: " + (outside.isEmpty() ? "никого" : String.join(", ", outside)));
        return lines;
    }

    private String describePeople(List<String> logins) {
        if (logins.isEmpty()) {
            return "никого";
        }
        return logins.stream().map(this::describeUser).collect(Collectors.joining(", "));
    }

    private String describeUser(String login) {
        User user = findUser(login);
        return user == null ? login : user.getIcon() + " " + login;
    }
}
