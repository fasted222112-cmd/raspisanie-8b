package ru.lesson8b.schedule;

import java.time.DayOfWeek;
import java.time.LocalTime;

public final class ScheduleData {
    public static final String[][] DAYS = {
        {"Разговоры о важном", "Русский язык", "Родной язык", "Алгебра", "Башкирский язык", "Химия", "География"},
        {"Геометрия", "Вероятность и статистика", "Литература", "Физкультура", "Английский язык", "Физика", "Труд"},
        {"Алгебра", "Биология", "Русский язык", "Родная литература", "Химия", "История", "ОБЗР"},
        {"Литература", "Геометрия", "География", "Физика", "Английский язык", "Физкультура / Музыка", "История"},
        {"Алгебра", "Информатика", "Биология", "Английский язык", "Русский язык", "История"}
    };
    public static boolean[][] CANCELLED_BY_DAY = new boolean[5][];
    public static String[][] REPLACEMENT_BY_DAY = new String[5][];
    public static String[][] TEACHER_BY_DAY = {
        {"Хайбрахманова Л. З.", "Гайнетдинова Ф. М.", "Гайнетдинова Ф. М.", "Мерзлякова С. П.", "Закирова Г. Р. / Хайбрахманова Л. З.", "Корнилова Т. Г.", "Шилькова А. А."},
        {"Мерзлякова С. П.", "Мерзлякова С. П.", "Гайнетдинова Ф. М.", "Шаймарданова Ж. О.", "Загаретдинова Л. Н. / Блинова Р. И.", "Никитина А. А.", "Гилязова Л. И. / Хасанова Г. Х."},
        {"Мерзлякова С. П.", "Зиндиярова К. Н.", "Гайнетдинова Ф. М.", "Гайнетдинова Ф. М.", "Корнилова Т. Г.", "Хайбуллина Г. Н.", "Зиндияров Д. Ю."},
        {"Гайнетдинова Ф. М.", "Мерзлякова С. П.", "Шилькова А. А.", "Никитина А. А.", "Загаретдинова Л. Н. / Блинова Р. И.", "Шаймарданова Ж. О. / Мельникова Е. Н.", "Хайбуллина Г. Н."},
        {"Мерзлякова С. П.", "Бринозина Ф. И. / Мулагулов Т. Ф.", "Зиндиярова К. Н.", "Загаретдинова Л. Н. / Блинова Р. И.", "Гайнетдинова Ф. М.", "Хайбуллина Г. Н."}
    };
    public static String teacher(DayOfWeek day, int lesson) {
        int d = day.getValue() - 1;
        return d >= 0 && d < TEACHER_BY_DAY.length && lesson >= 0 && lesson < TEACHER_BY_DAY[d].length
                ? TEACHER_BY_DAY[d][lesson] : "";
    }

    public static final String[] START = {"08:00","08:45","09:35","10:25","11:15","12:05","12:50"};
    public static final String[] END = {"08:40","09:25","10:15","11:05","11:55","12:45","13:30"};
    public static final String[][] START_BY_DAY = {START.clone(),START.clone(),START.clone(),START.clone(),START.clone()};
    public static final String[][] END_BY_DAY = {END.clone(),END.clone(),END.clone(),END.clone(),END.clone()};
    public static String start(DayOfWeek day,int lesson){int d=day.getValue()-1;return d>=0&&d<5&&lesson<START_BY_DAY[d].length?START_BY_DAY[d][lesson]:START[lesson];}
    public static String end(DayOfWeek day,int lesson){int d=day.getValue()-1;return d>=0&&d<5&&lesson<END_BY_DAY[d].length?END_BY_DAY[d][lesson]:END[lesson];}

    private ScheduleData() {}

    public static String dayName(DayOfWeek day) {
        switch (day) {
            case MONDAY: return "Понедельник";
            case TUESDAY: return "Вторник";
            case WEDNESDAY: return "Среда";
            case THURSDAY: return "Четверг";
            case FRIDAY: return "Пятница";
            case SATURDAY: return "Суббота";
            default: return "Воскресенье";
        }
    }

    public static String[] subjects(DayOfWeek day) {
        int i = day.getValue() - 1;
        return i >= 0 && i < DAYS.length ? DAYS[i] : new String[0];
    }

    private static LocalTime at(String value) { return LocalTime.parse(value); }

    public static String statusNow(DayOfWeek day, LocalTime now) {
        String[] subjects = subjects(day);
        if (subjects.length == 0) return "Сегодня выходной";
        for (int i = 0; i < subjects.length; i++) {
            LocalTime start = at(start(day,i)), end = at(end(day,i));
            if (!now.isBefore(start) && now.isBefore(end)) return "Сейчас · " + (i + 1) + "-й урок";
            if (now.isBefore(start)) return "Перемена · до " + (i + 1) + "-го урока";
        }
        return "Уроки на сегодня закончились";
    }

    public static String currentSubject(DayOfWeek day, LocalTime now) {
        String[] subjects = subjects(day);
        for (int i = 0; i < subjects.length; i++)
            if (!now.isBefore(at(start(day,i))) && now.isBefore(at(end(day,i)))) return subjects[i];
        return subjects.length == 0 ? "Отдыхай!" : "Свободное время";
    }

    public static String remaining(DayOfWeek day, LocalTime now) {
        String[] subjects = subjects(day);
        for (int i = 0; i < subjects.length; i++) {
            LocalTime start = at(start(day,i)), end = at(end(day,i));
            if (!now.isBefore(start) && now.isBefore(end)) return "До конца: " + minutes(end.toSecondOfDay() - now.toSecondOfDay());
            if (now.isBefore(start)) return "Начало в " + start(day,i);
        }
        return "До завтра!";
    }

    private static String minutes(int seconds) {
        return Math.max(0, (seconds + 59) / 60) + " мин";
    }
}
