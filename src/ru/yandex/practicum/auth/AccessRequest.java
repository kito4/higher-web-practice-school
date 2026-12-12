package ru.yandex.practicum.auth;

import ru.yandex.practicum.model.Location;
import ru.yandex.practicum.model.User;

/**
 * Запрос доступа: кто (пользователь), что хочет сделать (действие) и над чем
 * (зона школы — для входа и выхода, данные — для просмотра и редактирования).
 */
public final class AccessRequest {

    /** Действия из SecureDatabase.ACTIONS. */
    public enum Action {
        ENTER("вход"),
        LEAVE("выход"),
        WATCH("просмотр"),
        EDIT("редактирование");

        private final String title;

        Action(String title) {
            this.title = title;
        }

        public String getTitle() {
            return title;
        }
    }

    private final User user;
    private final Action action;
    private final Location area; // зона — для входа и выхода
    private final String data;   // название данных — для просмотра и редактирования

    private AccessRequest(User user, Action action, Location area, String data) {
        this.user = user;
        this.action = action;
        this.area = area;
        this.data = data;
    }

    public static AccessRequest enter(User user, Location area) {
        return new AccessRequest(user, Action.ENTER, area, null);
    }

    public static AccessRequest leave(User user, Location area) {
        return new AccessRequest(user, Action.LEAVE, area, null);
    }

    public static AccessRequest watch(User user, String data) {
        return new AccessRequest(user, Action.WATCH, null, data);
    }

    public static AccessRequest edit(User user, String data) {
        return new AccessRequest(user, Action.EDIT, null, data);
    }

    public User getUser() {
        return user;
    }

    public Action getAction() {
        return action;
    }

    public Location getArea() {
        return area;
    }

    public String getData() {
        return data;
    }

    @Override
    public String toString() {
        return action.getTitle() + ": " + (area != null ? area.getTitle() : data);
    }
}
