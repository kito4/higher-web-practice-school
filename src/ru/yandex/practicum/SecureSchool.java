package ru.yandex.practicum;

import ru.yandex.practicum.impl.ControlPanel;
import ru.yandex.practicum.impl.SecureStateImpl;
import ru.yandex.practicum.model.Location;

import java.util.Arrays;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Scanner;

public class SecureSchool {

    private static final String SERVICE_LOGIN = "service";
    private static final String SERVICE_PASSWORD = "control";

    private static String currentUser;
    private static final SecureState state = new SecureStateImpl();
    private static final Scanner scanner = new Scanner(System.in);
    private static boolean running = true;

    public static void main(String[] args) {
        while (running) {
            showState();
            if (currentUser == null) {
                showLogin();
            } else {
                showMenu();
            }
        }
        showHistory();
    }

    /** Вход в систему: логин и пароль. Здесь же открывается управляющее меню. */
    private static void showLogin() {
        System.out.println("Введите логин (X — выход, service — управляющее меню):");
        String login = readLine();
        if (login == null) {
            return;
        }
        login = login.trim();
        if (login.equalsIgnoreCase("X")) {
            running = false;
        } else if (login.equalsIgnoreCase(SERVICE_LOGIN)) {
            showControlMenu();
        } else {
            System.out.println("Введите пароль:");
            String password = readLine();
            if (password != null) {
                currentUser = state.doAction("login", login, password);
                if (currentUser == null) {
                    System.out.println("Неверный логин или пароль.");
                }
            }
        }
        System.out.println();
    }

    /** Меню действий пользователя — общее для всех; разрешения проверяет система авторизации. */
    private static void showMenu() {
        System.out.println("== [ Menu ] ==");
        System.out.println("E) Enter area:   \n      1) School ");
        System.out.println("     2) Owl Cabin");
        System.out.println("     3) Teachers Room");
        System.out.println("     4) Class A, B, C, or D");
        System.out.println("L) Leave area");
        System.out.println("J) Watch journal");
        System.out.println("W) Write to journal");
        System.out.println("H) Show action history");
        System.out.println("Q) Logout");
        System.out.println();
        System.out.println("X) Exit program");
        String line = readLine();
        if (line == null) {
            return;
        }
        String command = validate(line);
        if (command == null) {
            System.out.println("Некорректная команда, попробуйте снова...");
        } else if (command.equals("X")) {
            running = false;
        } else {
            if (command.equals("W")) { // текст записи не набран в той же строке
                System.out.println("Введите текст записи:");
                String text = readLine();
                if (text == null) {
                    return;
                }
                command = "W " + text.trim();
            }
            print(state.doAction(currentUser, command.split(" ")));
            if (command.equals("Q")) {
                currentUser = null;
            }
        }
        System.out.println();
    }

    /**
     * Проверяет команду меню и приводит её к единому виду: «E 2», «E 4 A», «L», ...
     *
     * @return нормализованная команда или null, если команда некорректна
     */
    static String validate(String line) {
        if (line.isBlank()) {
            return null;
        }
        String[] parts = line.trim().split("\\s+");
        switch (parts[0].toUpperCase(Locale.ROOT)) {
            case "L":
            case "J":
            case "H":
            case "Q":
            case "X":
                if (parts.length > 1) {
                    System.out.println("Too many arguments");
                    return null;
                }
                return parts[0].toUpperCase(Locale.ROOT);
            case "W":
                // «W текст» — запись в той же строке; «W» — текст наберут следующей строкой
                return parts.length > 1
                        ? "W " + String.join(" ", Arrays.copyOfRange(parts, 1, parts.length))
                        : "W";
            case "E":
                return validateEnter(parts);
            default:
                return null;
        }
    }

    /** Вход в зону: «E 1»–«E 3» или «E 4 <буква класса>». */
    private static String validateEnter(String[] parts) {
        if (parts.length < 2) {
            System.out.println("Too few arguments");
            return null;
        }
        int area;
        try {
            area = Integer.parseInt(parts[1]);
        } catch (NumberFormatException e) {
            System.out.println("Invalid area number");
            return null;
        }
        if (area >= 1 && area <= 3) {
            if (parts.length > 2) {
                System.out.println("Too many arguments");
                return null;
            }
            return "E " + area;
        }
        if (area != 4) {
            System.out.println("Wrong area");
            return null;
        }
        if (parts.length == 3) {
            String letter = parts[2].toUpperCase(Locale.ROOT);
            if (letter.length() != 1 || Location.byClassLetter(letter) == null) {
                System.out.println("Invalid arguments");
                return null;
            }
            return "E 4 " + letter;
        }
        System.out.println("Wrong class");
        return null;
    }

    /** Управляющее меню: служебный вход, недоступный обычному пользователю. */
    private static void showControlMenu() {
        System.out.println("Введите служебный пароль:");
        String password = readLine();
        if (password == null) {
            return;
        }
        if (!SERVICE_PASSWORD.equals(password.trim())) {
            System.out.println("Неверный служебный пароль.");
            return;
        }
        while (running) {
            System.out.println("== [ Управляющее меню ] ==");
            for (String line : ControlPanel.help()) {
                System.out.println(line);
            }
            String line = readLine();
            if (line == null) {
                return;
            }
            line = line.trim();
            if (line.equals("0")) {
                return;
            }
            if (!line.isEmpty()) {
                print(state.doAction("control", line.split("\\s+")));
                showState(); // после каждой управляющей команды показываем состояние школы
            }
        }
    }

    private static void print(String message) {
        if (message != null) {
            System.out.println(message);
        }
    }

    /** Читает строку; когда ввод закончился, завершает работу программы. */
    private static String readLine() {
        try {
            return scanner.nextLine();
        } catch (NoSuchElementException e) {
            running = false;
            return null;
        }
    }

    private static void showState() {
        StringBuilder stateBuilder = new StringBuilder("--===[ MAGIC SCHOOL ]===--\n");
        for (Object area : state.getAreaList()) {
            stateBuilder.append(area).append("\n");
        }
        System.out.println(stateBuilder);
    }

    private static void showHistory() {
        System.out.println("-- [ DAILY HISTORY ] --");
        for (Object action : state.getActionHistory()) {
            System.out.println(action);
        }
    }
}
