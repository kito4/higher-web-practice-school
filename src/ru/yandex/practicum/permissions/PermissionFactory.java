package ru.yandex.practicum.permissions;

import ru.yandex.practicum.auth.Condition;
import ru.yandex.practicum.model.Location;

/**
 * Создаёт разрешение по строке из матрицы прав SecureDatabase.ROLE_ACTIONS.
 * Формат строки: «действие», «действие:цель» или «действие:цель?» — знак «?» отмечает
 * право, которое выдаётся с условиями. Какие именно условия — решает AccessRules.
 */
public final class PermissionFactory {

    private PermissionFactory() {
    }

    /** Например, create("TEACHER", "enter:cabin?") вернёт DirectorRoomAccessAllowed с условиями. */
    public static Permission create(String role, String spec) {
        String rule = spec.endsWith("?") ? spec.substring(0, spec.length() - 1) : spec;
        String[] parts = rule.split(":", 2);
        String action = parts[0];
        String target = parts.length > 1 ? parts[1] : null;
        Condition[] conditions = AccessRules.conditionsFor(role, action, target).toArray(new Condition[0]);
        String description = describe(action, target);
        return switch (action) {
            case "enter" -> enter(rule, description, target, conditions);
            case "leave" -> new LeaveAreaPermission(rule, description, areaOf(target), conditions);
            case "watch" -> new WatchDataPermission(rule, description, target, conditions);
            case "edit" -> new EditDataPermission(rule, description, target, conditions);
            default -> throw new IllegalArgumentException("Неизвестное действие: " + spec);
        };
    }

    private static Permission enter(String rule, String description, String target, Condition[] conditions) {
        if (target == null) {
            return new EnterAreaPermission(rule, description, null, conditions);
        }
        return switch (target) {
            case "school" -> new EnterAreaPermission(rule, description, Location.SCHOOL_HALL, conditions);
            case "room" -> new EnterAreaPermission(rule, description, Location.TEACHERS_ROOM, conditions);
            case "cabin" -> new DirectorRoomAccessAllowed(conditions);
            case "class" -> new EnterAnyClassPermission(rule, description, conditions);
            default -> throw new IllegalArgumentException("Неизвестная зона: " + rule);
        };
    }

    /** Человеческое описание права: «вход: Кабинет директора». */
    private static String describe(String action, String target) {
        String verb = switch (action) {
            case "enter" -> "вход";
            case "leave" -> "выход";
            case "watch" -> "просмотр";
            default -> "редактирование";
        };
        String what = switch (target == null ? "" : target) {
            case "" -> "любая цель";
            case "school" -> Location.SCHOOL_HALL.getTitle();
            case "room" -> Location.TEACHERS_ROOM.getTitle();
            case "cabin" -> Location.OWL_CABIN.getTitle();
            case "class" -> "учебный класс";
            case "journal" -> "журнал";
            default -> target;
        };
        return verb + ": " + what;
    }

    /** Зона по имени из SecureDatabase.AREA; для классов и «любой зоны» — null. */
    private static Location areaOf(String target) {
        return switch (target == null ? "" : target) {
            case "school" -> Location.SCHOOL_HALL;
            case "room" -> Location.TEACHERS_ROOM;
            case "cabin" -> Location.OWL_CABIN;
            default -> null;
        };
    }
}
