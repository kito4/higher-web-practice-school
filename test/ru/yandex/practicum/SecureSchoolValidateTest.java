package ru.yandex.practicum;

import org.junit.jupiter.api.Test;

import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Разбор команд меню: «E 2», «E 4 A», «L»… Некорректная команда не должна
 * доходить до системы авторизации.
 */
class SecureSchoolValidateTest {

    @Test
    void enterCommandsAreNormalized() {
        assertEquals("E 1", SecureSchool.validate("E 1"));
        assertEquals("E 2", SecureSchool.validate("e 2"));
        assertEquals("E 3", SecureSchool.validate("  E   3  "));
        assertEquals("E 4 A", SecureSchool.validate("E 4 A"));
        assertEquals("E 4 D", SecureSchool.validate("e 4 d"));
    }

    @Test
    void otherCommandsAcceptNoArguments() {
        for (String command : new String[]{"L", "J", "H", "Q", "X"}) {
            assertEquals(command, SecureSchool.validate(command));
            assertEquals(command, SecureSchool.validate(command.toLowerCase(Locale.ROOT)));
            assertNull(SecureSchool.validate(command + " 2"), command + " не принимает аргументов");
        }
    }

    /** Текст записи можно набрать в той же строке, что и «W», или следующей. */
    @Test
    void writeCommandTakesTextFromTheSameLine() {
        assertEquals("W", SecureSchool.validate("W"));
        assertEquals("W", SecureSchool.validate("  w  "));
        assertEquals("W Привет от Иа-Иа", SecureSchool.validate("w Привет   от Иа-Иа"));
        assertEquals("W 2", SecureSchool.validate("W 2"));
    }

    @Test
    void malformedCommandsAreRejected() {
        assertNull(SecureSchool.validate(""));
        assertNull(SecureSchool.validate("   "));
        assertNull(SecureSchool.validate("E"));
        assertNull(SecureSchool.validate("E A"));
        assertNull(SecureSchool.validate("E 0"));
        assertNull(SecureSchool.validate("E 5"));
        assertNull(SecureSchool.validate("E 4"));
        assertNull(SecureSchool.validate("E 4 E"));
        assertNull(SecureSchool.validate("E 4 AB"));
        assertNull(SecureSchool.validate("E 4 A B"));
        assertNull(SecureSchool.validate("E 2 A"));
        assertNull(SecureSchool.validate("Z"));
        assertNull(SecureSchool.validate("ENTER 1"));
    }
}
