package ru.yandex.practicum.conditions;

import ru.yandex.practicum.auth.AccessRequest;
import ru.yandex.practicum.auth.Condition;
import ru.yandex.practicum.auth.SchoolEnvironment;

/**
 * Вход в школу открыт (управляющей командой его можно закрыть).
 */
public class EntranceOpenCondition extends Condition {

    public EntranceOpenCondition() {
        super("вход в школу открыт");
    }

    @Override
    public boolean isSatisfied(SchoolEnvironment env, AccessRequest request) {
        return env.isEntranceOpen();
    }
}
