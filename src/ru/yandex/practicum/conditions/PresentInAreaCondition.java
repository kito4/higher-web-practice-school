package ru.yandex.practicum.conditions;

import ru.yandex.practicum.auth.AccessRequest;
import ru.yandex.practicum.auth.Condition;
import ru.yandex.practicum.auth.SchoolEnvironment;
import ru.yandex.practicum.model.Location;

/**
 * Пользователь находится в заданной зоне. Зона null — «хотя бы где-то в школе».
 * Нужно, чтобы покинуть зону: нельзя выйти оттуда, где не находишься.
 */
public class PresentInAreaCondition extends Condition {

    private final Location area;

    public PresentInAreaCondition(Location area) {
        super(area == null
                ? "пользователь находится в школе"
                : "пользователь находится в зоне «" + area.getTitle() + "»");
        this.area = area;
    }

    @Override
    public boolean isSatisfied(SchoolEnvironment env, AccessRequest request) {
        return area == null
                ? env.isInside(request.getUser().getLogin())
                : env.isPresent(area, request.getUser().getLogin());
    }
}
