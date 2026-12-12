package ru.yandex.practicum.permissions;

import ru.yandex.practicum.auth.Condition;
import ru.yandex.practicum.conditions.AnyOfCondition;
import ru.yandex.practicum.conditions.CabinNotFullCondition;
import ru.yandex.practicum.conditions.ClassNotFullCondition;
import ru.yandex.practicum.conditions.DirectorPresenceCondition;
import ru.yandex.practicum.conditions.EntranceOpenCondition;
import ru.yandex.practicum.conditions.GuardOnDutyCondition;
import ru.yandex.practicum.conditions.GuardianInSchoolCondition;
import ru.yandex.practicum.conditions.InsideSchoolCondition;
import ru.yandex.practicum.conditions.NoLessonCondition;
import ru.yandex.practicum.conditions.OwnClassCondition;
import ru.yandex.practicum.conditions.PresentInAreaCondition;
import ru.yandex.practicum.conditions.WorkingHoursCondition;
import ru.yandex.practicum.model.Location;
import ru.yandex.practicum.model.Role;

import java.util.ArrayList;
import java.util.List;

/**
 * Книга правил школы: для пары «роль + действие:цель» перечисляет условия,
 * при которых право действует. Матрица SecureDatabase.ROLE_ACTIONS говорит, что роли разрешено;
 * эта книга — при каких условиях. Чтобы добавить новое правило, достаточно добавить строку сюда.
 */
final class AccessRules {

    private AccessRules() {
    }

    /** Условия, при которых роль может выполнить действие над целью (цель null — любая). */
    static List<Condition> conditionsFor(String role, String action, String target) {
        List<Condition> conditions = new ArrayList<>();
        switch (action) {
            case "enter":
                addEnterConditions(role, target, conditions);
                break;
            case "leave":
                conditions.add(new PresentInAreaCondition(areaOf(target)));
                break;
            case "watch":
                // журнал посетители читают, только находясь в школе
                if (isVisitor(role)) {
                    conditions.add(new InsideSchoolCondition());
                }
                break;
            case "edit":
                break;
            default:
                throw new IllegalArgumentException("Неизвестное действие: " + action);
        }
        return conditions;
    }

    private static void addEnterConditions(String role, String target, List<Condition> conditions) {
        if (target == null) {
            return; // «enter» без цели — в любую зону, без условий
        }
        switch (target) {
            case "school" -> conditions.addAll(schoolEntrance(role));
            case "room" -> conditions.add(new InsideSchoolCondition());
            case "cabin" -> {
                conditions.add(new InsideSchoolCondition());
                conditions.add(DirectorPresenceCondition.inCabin());
                conditions.add(new CabinNotFullCondition());
            }
            case "class" -> {
                conditions.add(new InsideSchoolCondition());
                conditions.add(new ClassNotFullCondition());
                if (Role.STUDENT.equals(role)) {
                    conditions.add(new OwnClassCondition());
                    conditions.add(new NoLessonCondition());
                }
            }
            default -> throw new IllegalArgumentException("Неизвестная зона: " + target);
        }
    }

    /** Вход в школу: охрана открывает её сама, посетители приходят в рабочее время и по правилам сопровождения. */
    private static List<Condition> schoolEntrance(String role) {
        switch (role) {
            case Role.TEACHER:
                return List.of(new EntranceOpenCondition(), new WorkingHoursCondition());
            case Role.PARENT:
                return List.of(new EntranceOpenCondition(), new WorkingHoursCondition(), new GuardOnDutyCondition());
            case Role.STUDENT:
                return List.of(new EntranceOpenCondition(), new WorkingHoursCondition(),
                        new AnyOfCondition(new GuardOnDutyCondition(), new GuardianInSchoolCondition()));
            default:
                return List.of(); // ADMIN, CHIEF, GUARD — без условий
        }
    }

    private static boolean isVisitor(String role) {
        return Role.STUDENT.equals(role) || Role.PARENT.equals(role);
    }

    /** Зона по имени из SecureDatabase.AREA; null — любая зона. */
    private static Location areaOf(String target) {
        if (target == null) {
            return null;
        }
        return switch (target) {
            case "school" -> Location.SCHOOL_HALL;
            case "room" -> Location.TEACHERS_ROOM;
            case "cabin" -> Location.OWL_CABIN;
            default -> throw new IllegalArgumentException("Неизвестная зона: " + target);
        };
    }
}
