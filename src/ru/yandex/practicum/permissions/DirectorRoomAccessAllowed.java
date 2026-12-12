package ru.yandex.practicum.permissions;

import ru.yandex.practicum.auth.AccessRequest;
import ru.yandex.practicum.auth.Condition;
import ru.yandex.practicum.auth.SchoolEnvironment;
import ru.yandex.practicum.conditions.DirectorPresenceCondition;
import ru.yandex.practicum.model.Location;

import java.util.List;

/**
 * Разрешение на вход в кабинет директора (DirectorRoomAccessAllowed из задания).
 * Это конкретный наследник EnterAreaPermission: он сам изучает список условий
 * и требует, чтобы там были данные о нахождении или отсутствии директора в кабинете
 * (DirectorPresenceCondition). Без таких данных разрешение не выдаётся.
 */
public class DirectorRoomAccessAllowed extends EnterAreaPermission {

    public DirectorRoomAccessAllowed(Condition... conditions) {
        super("enter:cabin", "вход: Кабинет директора", Location.OWL_CABIN, conditions);
    }

    @Override
    public String denialReason(SchoolEnvironment env, AccessRequest request, List<Condition> extraConditions) {
        if (!matches(request)) {
            return "разрешение «" + getName() + "» не относится к запросу «" + request + "»";
        }
        boolean directorFactKnown = false;
        for (Condition condition : allConditions(extraConditions)) {
            if (condition instanceof DirectorPresenceCondition) {
                directorFactKnown = true;
                break;
            }
        }
        if (!directorFactKnown) {
            return "нет данных о том, где находится директор";
        }
        return super.denialReason(env, request, extraConditions);
    }
}
