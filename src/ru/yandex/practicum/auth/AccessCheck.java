package ru.yandex.practicum.auth;

/**
 * Общий интерфейс проверяемых правил доступа. Его реализуют и Условия (Condition),
 * и Разрешения (Permission), поэтому их можно единообразно перебирать и комбинировать.
 */
public interface AccessCheck {

    /** Выполнена ли проверка для запроса в данном окружении школы. */
    boolean isSatisfied(SchoolEnvironment env, AccessRequest request);
}
