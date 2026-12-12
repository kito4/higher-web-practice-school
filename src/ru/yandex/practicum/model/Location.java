package ru.yandex.practicum.model;

/**
 * Зоны школы. Нумерация соответствует меню пользователя:
 * 1 — School, 2 — Owl Cabin (кабинет директора), 3 — Teachers Room, 4 — Class A, B, C, D.
 */
public enum Location {
    SCHOOL_HALL("Школа", false, null),
    OWL_CABIN("Кабинет директора", true, null),
    TEACHERS_ROOM("Учительская", true, null),
    CLASS_A("Класс A", true, 'A'),
    CLASS_B("Класс B", true, 'B'),
    CLASS_C("Класс C", true, 'C'),
    CLASS_D("Класс D", true, 'D');

    private final String title;
    private final boolean inner;          // внутреннее помещение школы (не холл)
    private final Character classLetter;  // буква класса или null

    Location(String title, boolean inner, Character classLetter) {
        this.title = title;
        this.inner = inner;
        this.classLetter = classLetter;
    }

    public String getTitle() {
        return title;
    }

    /** Внутреннее помещение школы: в него можно попасть только из холла. */
    public boolean isInner() {
        return inner;
    }

    public boolean isClass() {
        return classLetter != null;
    }

    public Character classLetter() {
        return classLetter;
    }

    /** Класс по букве (A–D, регистр не важен); null, если такого класса нет. */
    public static Location byClassLetter(String letter) {
        if (letter == null) {
            return null;
        }
        for (Location location : values()) {
            if (location.isClass() && String.valueOf(location.classLetter).equalsIgnoreCase(letter)) {
                return location;
            }
        }
        return null;
    }

    /** Зона по номеру из меню: 1–3 — школа, кабинет директора, учительская; 4 — класс по букве. */
    public static Location forMenu(int number, String classLetter) {
        if (number >= 1 && number <= 3) {
            return values()[number - 1];
        }
        return number == 4 ? byClassLetter(classLetter) : null;
    }
}
