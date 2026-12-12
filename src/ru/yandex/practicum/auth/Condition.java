package ru.yandex.practicum.auth;

/**
 * Условие доступа — абстрактный базовый класс всех условий.
 * Условие проверяет одно правило по окружению школы (env) и запросу (request).
 * Разрешение действует только тогда, когда все его условия выполнены.
 */
public abstract class Condition implements AccessCheck {

    private final String description;

    protected Condition(String description) {
        this.description = description;
    }

    /** Краткое описание правила — попадает в причину отказа. */
    public String describe() {
        return description;
    }

    @Override
    public abstract boolean isSatisfied(SchoolEnvironment env, AccessRequest request);

    @Override
    public String toString() {
        return description;
    }
}
