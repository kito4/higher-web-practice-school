package ru.yandex.practicum.impl;

import ru.yandex.practicum.auth.Condition;
import ru.yandex.practicum.model.Location;
import ru.yandex.practicum.model.User;
import ru.yandex.practicum.permissions.Permission;
import ru.yandex.practicum.world.School;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * Управляющее меню: меняет состояние школы напрямую, минуя систему авторизации.
 * В реальной системе пользователям оно недоступно; здесь нужно, чтобы подготовить
 * ситуацию (посадить директора в кабинет, начать урок, закрыть вход) и посмотреть,
 * как на неё реагируют правила доступа.
 */
public class ControlPanel {

    private final School school;

    public ControlPanel(School school) {
        this.school = school;
    }

    /**
     * Выполняет управляющую команду.
     *
     * @param args команда и её аргументы: «1 owl 2» — переместить owl в кабинет директора
     * @return отчёт о выполнении
     */
    public String execute(String... args) {
        if (args == null || args.length == 0) {
            return "Ошибка: пустая команда";
        }
        try {
            return switch (args[0]) {
                case "1" -> move(args);
                case "2" -> lesson(args);
                case "3" -> hour(args);
                case "4" -> entrance(args);
                case "5" -> note(args);
                case "6" -> permissions(args);
                case "7" -> users();
                default -> "Неизвестная управляющая команда: " + args[0];
            };
        } catch (RuntimeException e) {
            return "Ошибка: " + e.getMessage();
        }
    }

    /** 1 <логин> <зона> [буква] — переместить пользователя; зона 0 — вывести из школы. */
    private String move(String[] args) {
        requireArgs(args, 3, "1 <логин> <зона 1–4 или 0> [буква класса]");
        String login = existingUser(args[1]);
        int number = parseNumber(args[2]);
        if (number == 0) {
            school.remove(login);
            return report("пользователь " + login + " выведен из школы");
        }
        Location area = Location.forMenu(number, args.length > 3 ? args[3] : null);
        if (area == null) {
            throw new IllegalArgumentException("нет такой зоны: " + String.join(" ",
                    Arrays.copyOfRange(args, 2, args.length)));
        }
        school.place(login, area);
        return report("пользователь " + login + " перемещён: " + area.getTitle());
    }

    /** 2 <A-D> — начать или закончить урок в классе. */
    private String lesson(String[] args) {
        requireArgs(args, 2, "2 <класс A–D>");
        char letter = parseClass(args[1]);
        boolean ongoing = !school.isLessonOngoing(letter);
        school.setLessonOngoing(letter, ongoing);
        return report("в классе " + letter + (ongoing ? " начался урок" : " закончился урок"));
    }

    /** 3 <0-23> — установить время суток. */
    private String hour(String[] args) {
        requireArgs(args, 2, "3 <час 0–23>");
        school.setHour(parseNumber(args[1]));
        return report("установлено время " + String.format("%02d:00", school.getHour()));
    }

    /** 4 <on|off> — открыть или закрыть вход в школу. */
    private String entrance(String[] args) {
        requireArgs(args, 2, "4 <on или off>");
        boolean open = switch (args[1].toLowerCase(Locale.ROOT)) {
            case "on" -> true;
            case "off" -> false;
            default -> throw new IllegalArgumentException("ожидается on или off, получено " + args[1]);
        };
        school.setEntranceOpen(open);
        return report("вход в школу " + (open ? "открыт" : "закрыт"));
    }

    /** 5 <логин> <hall|A-D> <текст> — добавить запись в журнал от имени пользователя. */
    private String note(String[] args) {
        requireArgs(args, 4, "5 <логин> <hall или класс A–D> <текст записи>");
        String login = existingUser(args[1]);
        Location scope = "hall".equalsIgnoreCase(args[2])
                ? Location.SCHOOL_HALL
                : Location.byClassLetter(args[2]);
        if (scope == null) {
            throw new IllegalArgumentException("нет такой зоны: " + args[2]);
        }
        String text = String.join(" ", Arrays.copyOfRange(args, 3, args.length));
        school.getJournal().add(login, scope, text);
        return report("в журнал добавлена запись: [" + scope.getTitle() + "] " + text);
    }

    /** 6 <логин> — разрешения пользователя и их условия. */
    private String permissions(String[] args) {
        requireArgs(args, 2, "6 <логин>");
        User user = school.findUser(existingUser(args[1]));
        StringBuilder builder = new StringBuilder(user + " — " + describeRoles(user) + "\n");
        for (Permission permission : user.getPermissions()) {
            builder.append("  ").append(permission.describe()).append("\n");
            if (!permission.getConditions().isEmpty()) {
                builder.append("      если: ").append(permission.getConditions().stream()
                        .map(Condition::describe).collect(Collectors.joining("; "))).append("\n");
            }
        }
        return builder.toString().stripTrailing();
    }

    /** 7 — все пользователи с ролями и местоположением. */
    private String users() {
        StringBuilder builder = new StringBuilder();
        for (User user : school.getUsers()) {
            Location location = school.locationOf(user.getLogin());
            builder.append(String.format("  %-22s %-16s %s%n", user, describeRoles(user),
                    location == null ? "вне школы" : location.getTitle()));
        }
        return builder.toString().stripTrailing();
    }

    private String describeRoles(User user) {
        return user.getRoles().stream()
                .map(role -> role.getName() + " (" + role.getTitle() + ")")
                .collect(Collectors.joining(", "));
    }

    private String existingUser(String login) {
        if (school.findUser(login) == null) {
            throw new IllegalArgumentException("нет такого пользователя: " + login);
        }
        return login;
    }

    /** Целое число из аргумента команды. */
    private int parseNumber(String value) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("ожидается число, получено " + value);
        }
    }

    private char parseClass(String letter) {
        if (Location.byClassLetter(letter) == null) {
            throw new IllegalArgumentException("нет такого класса: " + letter);
        }
        return letter.toUpperCase(Locale.ROOT).charAt(0);
    }

    private void requireArgs(String[] args, int min, String usage) {
        if (args.length < min) {
            throw new IllegalArgumentException("формат команды: " + usage);
        }
    }

    private String report(String message) {
        school.addActionToHistory(String.format("%02d:00 управление: %s", school.getHour(), message));
        return message;
    }

    /** Список команд управляющего меню — для отображения в консоли. */
    public static List<String> help() {
        return List.of(
                "1 <логин> <зона> [буква] — переместить пользователя (зона 1–4; 0 — вывести из школы)",
                "2 <A-D>      — начать или закончить урок в классе",
                "3 <0-23>     — установить время",
                "4 <on|off>   — открыть или закрыть вход в школу",
                "5 <логин> <hall|A-D> <текст> — добавить запись в журнал",
                "6 <логин>    — показать разрешения пользователя",
                "7            — показать всех пользователей",
                "0            — вернуться");
    }
}
