package ru.yandex.practicum.auth;

import ru.yandex.practicum.model.Location;

import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Снимок окружения школы на момент проверки доступа: кто где находится,
 * в каких классах идут уроки, на месте ли директор, открыт ли вход,
 * дежурит ли охрана и сколько сейчас времени.
 * Условия (Condition) читают эти данные, но не меняют их.
 */
public final class SchoolEnvironment {

    public static final int MAX_CLASS_CAPACITY = 4; // вместимость учебного класса
    public static final int CABIN_CAPACITY = 2;     // директор и один посетитель
    public static final int WORK_DAY_START = 8;     // начало рабочего дня
    public static final int WORK_DAY_END = 20;      // конец рабочего дня

    private final Map<Location, List<String>> peopleByArea; // логины людей по зонам
    private final Set<Character> lessons;                   // классы, в которых идёт урок
    private final boolean directorInCabin;                  // директор у себя в кабинете
    private final boolean entranceOpen;                     // вход в школу открыт
    private final int hour;                                 // время суток, 0–23
    private final List<String> guardsOnDuty;                // охранники, находящиеся в школе

    public SchoolEnvironment(Map<Location, List<String>> peopleByArea, Set<Character> lessons,
                             boolean directorInCabin, boolean entranceOpen, int hour,
                             List<String> guardsOnDuty) {
        // снимок — копия: дальнейшие изменения школы на него не влияют
        Map<Location, List<String>> peopleCopy = new EnumMap<>(Location.class);
        for (Map.Entry<Location, List<String>> entry : peopleByArea.entrySet()) {
            peopleCopy.put(entry.getKey(), List.copyOf(entry.getValue()));
        }
        this.peopleByArea = Collections.unmodifiableMap(peopleCopy);
        this.lessons = Set.copyOf(lessons);
        this.directorInCabin = directorInCabin;
        this.entranceOpen = entranceOpen;
        this.hour = hour;
        this.guardsOnDuty = List.copyOf(guardsOnDuty);
    }

    public List<String> peopleIn(Location area) {
        return peopleByArea.getOrDefault(area, List.of());
    }

    public int countIn(Location area) {
        return peopleIn(area).size();
    }

    /** Находится ли человек в здании школы (в холле или в любом помещении). */
    public boolean isInside(String login) {
        for (List<String> people : peopleByArea.values()) {
            if (people.contains(login)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Находится ли человек в зоне. Школа (холл) — это всё здание:
     * тот, кто в кабинете или в классе, тоже находится в школе.
     */
    public boolean isPresent(Location area, String login) {
        return area == Location.SCHOOL_HALL ? isInside(login) : peopleIn(area).contains(login);
    }

    /** Идёт ли урок в классе. */
    public boolean isLessonOngoing(char classLetter) {
        return lessons.contains(classLetter);
    }

    public boolean isDirectorInCabin() {
        return directorInCabin;
    }

    public boolean isEntranceOpen() {
        return entranceOpen;
    }

    public int getHour() {
        return hour;
    }

    /** Рабочее время школы — от WORK_DAY_START до WORK_DAY_END. */
    public boolean isWorkingHours() {
        return hour >= WORK_DAY_START && hour < WORK_DAY_END;
    }

    /** Находится ли в школе хотя бы один охранник. */
    public boolean isGuardOnDuty() {
        return !guardsOnDuty.isEmpty();
    }
}
