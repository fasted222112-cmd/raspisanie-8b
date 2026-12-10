import Foundation
import SwiftUI

struct SchoolDay: Identifiable {
    let index: Int
    let name: String
    let subjects: [String]
    var id: Int { index }
}

enum ScheduleStore {
    static let starts = ["08:00", "08:45", "09:35", "10:25", "11:15", "12:05", "12:50"]
    static let ends   = ["08:40", "09:25", "10:15", "11:05", "11:55", "12:45", "13:30"]
    static let days: [SchoolDay] = [
        .init(index: 0, name: "Понедельник", subjects: ["Разговоры о важном", "Русский язык", "Родной язык", "Алгебра", "Башкирский язык", "Химия", "География"]),
        .init(index: 1, name: "Вторник", subjects: ["Геометрия", "Вероятность и статистика", "Литература", "Физкультура", "Английский язык", "Физика", "Труд"]),
        .init(index: 2, name: "Среда", subjects: ["Алгебра", "Биология", "Русский язык", "Родная литература", "Химия", "История", "ОБЗР"]),
        .init(index: 3, name: "Четверг", subjects: ["Литература", "Геометрия", "География", "Физика", "Английский язык", "Физкультура / Музыка", "История"]),
        .init(index: 4, name: "Пятница", subjects: ["Алгебра", "Информатика", "Биология", "Английский язык", "Русский язык", "История"])
    ]

    static var todayIndex: Int {
        let weekday = Calendar.current.component(.weekday, from: Date())
        return weekday == 1 ? 6 : weekday - 2
    }

    static func day(for index: Int) -> SchoolDay? {
        days.first { $0.index == index }
    }

    static func time(_ value: String) -> DateComponents {
        let parts = value.split(separator: ":").compactMap { Int($0) }
        return DateComponents(hour: parts.first ?? 0, minute: parts.last ?? 0)
    }

    static func date(_ value: String, on day: Date = Date()) -> Date {
        let c = time(value)
        return Calendar.current.date(bySettingHour: c.hour ?? 0, minute: c.minute ?? 0, second: 0, of: day) ?? day
    }

    static func currentLesson(on day: SchoolDay, now: Date = Date()) -> Int? {
        day.subjects.indices.first { now >= date(starts[$0], on: now) && now < date(ends[$0], on: now) }
    }

    static func status(on day: SchoolDay, now: Date = Date()) -> String {
        if let lesson = currentLesson(on: day, now: now) { return "Сейчас · \(lesson + 1)-й урок" }
        if let next = day.subjects.indices.first(where: { now < date(starts[$0], on: now) }) {
            return "Перемена · до \(next + 1)-го урока"
        }
        return "Уроки на сегодня закончились"
    }

    static func headline(on day: SchoolDay, now: Date = Date()) -> String {
        guard let lesson = currentLesson(on: day, now: now) else { return day.subjects.isEmpty ? "Выходной!" : "Свободное время" }
        return day.subjects[lesson]
    }

    static func countdown(on day: SchoolDay, now: Date = Date()) -> String {
        if let lesson = currentLesson(on: day, now: now) {
            return "До конца: \(max(0, Int(ceil(date(ends[lesson], on: now).timeIntervalSince(now) / 60)))) мин"
        }
        if let next = day.subjects.indices.first(where: { now < date(starts[$0], on: now) }) {
            return "Начало в \(starts[next])"
        }
        return "До завтра!"
    }
}
