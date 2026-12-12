package ru.yandex.practicum.model;

import org.junit.jupiter.api.Test;
import ru.yandex.practicum.SecureDatabase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Секреты пользователя: проверка пары «логин + пароль» и сокрытие пароля. */
class CredentialsTest {

    @Test
    void matchesRequiresExactLoginAndPassword() {
        Credentials credentials = new Credentials("owl", "7&");
        assertTrue(credentials.matches("owl", "7&"));
        assertFalse(credentials.matches("owl", "7*"), "чужой пароль");
        assertFalse(credentials.matches("robin", "7&"), "чужой логин");
        assertFalse(credentials.matches("OWL", "7&"), "логин чувствителен к регистру");
        assertFalse(credentials.matches("", ""), "пустая пара");
        assertFalse(credentials.matches("owl", null), "без пароля");
    }

    @Test
    void passwordIsNeverShownOutsideTheObject() {
        Credentials credentials = new Credentials("owl", "7&");
        assertEquals("owl", credentials.getLogin());
        assertEquals("Credentials{login='owl', password=***}", credentials.toString());
        assertFalse(credentials.toString().contains("7&"));
    }

    /** Пароль одного пользователя не подходит к учётной записи другого. */
    @Test
    void passwordOfOneUserDoesNotFitAnother() {
        for (int i = 0; i < SecureDatabase.USERS.length; i++) {
            Credentials credentials = new Credentials(SecureDatabase.USERS[i], SecureDatabase.PASSWORDS[i]);
            assertTrue(credentials.matches(SecureDatabase.USERS[i], SecureDatabase.PASSWORDS[i]), SecureDatabase.USERS[i]);
            for (int j = 0; j < SecureDatabase.PASSWORDS.length; j++) {
                if (j != i) {
                    assertFalse(credentials.matches(SecureDatabase.USERS[i], SecureDatabase.PASSWORDS[j]),
                            SecureDatabase.USERS[i] + " с паролем " + SecureDatabase.USERS[j]);
                }
            }
        }
    }
}
