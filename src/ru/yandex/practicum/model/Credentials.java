package ru.yandex.practicum.model;

/**
 * Секреты пользователя: логин и пароль.
 * Пароль хранится только внутри объекта — наружу доступна лишь проверка совпадения,
 * а toString() пароль не показывает.
 */
public class Credentials {

    private final String login;
    private final String password;

    public Credentials(String login, String password) {
        this.login = login;
        this.password = password;
    }

    public String getLogin() {
        return login;
    }

    /** Проверяет предъявленные логин и пароль. */
    public boolean matches(String login, String password) {
        return this.login.equals(login) && this.password.equals(password);
    }

    @Override
    public String toString() {
        return "Credentials{login='" + login + "', password=***}";
    }
}
