package ru.yandex.practicum.model;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Школьный журнал — охраняемые данные системы (SecureDatabase.DATA).
 * Видимость записей зависит от роли: ученик видит общие записи и записи своего класса,
 * родитель — общие записи и записи классов своих детей, персонал — весь журнал.
 */
public class Journal {

    /** Запись журнала: кто добавил, к какой зоне относится, текст. */
    public static class Entry {
        private final String author;
        private final Location scope;
        private final String text;

        public Entry(String author, Location scope, String text) {
            this.author = author;
            this.scope = scope;
            this.text = text;
        }

        public String getAuthor() {
            return author;
        }

        /** Зона записи: класс или холл (общая запись). */
        public Location getScope() {
            return scope;
        }

        public String getText() {
            return text;
        }

        @Override
        public String toString() {
            return "[" + scope.getTitle() + "] " + text + " — " + author;
        }
    }

    private final List<Entry> entries = new ArrayList<>();

    public void add(String author, Location scope, String text) {
        entries.add(new Entry(author, scope, text));
    }

    public int size() {
        return entries.size();
    }

    public List<Entry> getAll() {
        return List.copyOf(entries);
    }

    /** Записи, доступные пользователю с учётом его роли. */
    public List<Entry> visibleTo(User user) {
        if (user.hasRole(Role.STUDENT)) {
            return user.getSchoolClass() == null
                    ? List.of()
                    : entriesOfClasses(List.of(user.getSchoolClass()));
        }
        if (user.hasRole(Role.PARENT)) {
            return entriesOfClasses(user.getChildrenClasses());
        }
        return getAll();
    }

    /** Общие записи (холл) видят все, записи классов — только перечисленные. */
    private List<Entry> entriesOfClasses(Collection<Character> classes) {
        List<Entry> visible = new ArrayList<>();
        for (Entry entry : entries) {
            Location scope = entry.getScope();
            boolean common = !scope.isClass();
            boolean own = scope.isClass() && classes.contains(scope.classLetter());
            if (common || own) {
                visible.add(entry);
            }
        }
        return visible;
    }
}
