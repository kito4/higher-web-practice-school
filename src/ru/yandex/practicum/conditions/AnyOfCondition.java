package ru.yandex.practicum.conditions;

import ru.yandex.practicum.auth.AccessCheck;
import ru.yandex.practicum.auth.AccessRequest;
import ru.yandex.practicum.auth.Condition;
import ru.yandex.practicum.auth.SchoolEnvironment;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Составное условие «ИЛИ»: достаточно, чтобы выполнилась хотя бы одна из проверок.
 * Внутри могут быть и условия, и целые разрешения — у них общий интерфейс AccessCheck.
 */
public class AnyOfCondition extends Condition {

    private final List<AccessCheck> variants;

    public AnyOfCondition(AccessCheck... variants) {
        super("выполнено хотя бы одно из условий: ("
                + Arrays.stream(variants).map(Object::toString).collect(Collectors.joining("; ")) + ")");
        this.variants = List.of(variants);
    }

    @Override
    public boolean isSatisfied(SchoolEnvironment env, AccessRequest request) {
        for (AccessCheck variant : variants) {
            if (variant.isSatisfied(env, request)) {
                return true;
            }
        }
        return false;
    }
}
