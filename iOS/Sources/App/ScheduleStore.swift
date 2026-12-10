import Foundation
import SwiftUI
import Combine
import UIKit

struct SchoolDay: Identifiable {
    let index: Int
    let name: String
    let subjects: [String]
    var starts: [String]
    var ends: [String]
    var id: Int { index }
}

private struct ScheduleRow: Decodable {
    let weekday: Int
    let lesson_number: Int
    let subject: String
    let starts_at: String
    let ends_at: String
}

private struct DevicePingResponse: Decodable {
    let banned: Bool
    let reason: String?
    let banned_until: String?
}

@MainActor
final class ScheduleStore: ObservableObject {
    static let projectURL = "https://ggmwrekogdyxryfmugkw.supabase.co"
    static let publishableKey = "sb_publishable_n-mWAIWgJVPJwdlVANlQgQ_cyG9F7lG"

    static let defaultStarts = ["08:00", "08:45", "09:35", "10:25", "11:15", "12:05", "12:50"]
    static let defaultEnds   = ["08:40", "09:25", "10:15", "11:05", "11:55", "12:45", "13:30"]

    static let fallbackDays: [SchoolDay] = [
        .init(index: 0, name: "Понедельник", subjects: ["Разговоры о важном", "Русский язык", "Родной язык", "Алгебра", "Башкирский язык", "Химия", "География"], starts: defaultStarts, ends: defaultEnds),
        .init(index: 1, name: "Вторник", subjects: ["Геометрия", "Вероятность и статистика", "Литература", "Физкультура", "Английский язык", "Физика", "Труд"], starts: defaultStarts, ends: defaultEnds),
        .init(index: 2, name: "Среда", subjects: ["Алгебра", "Биология", "Русский язык", "Родная литература", "Химия", "История", "ОБЗР"], starts: defaultStarts, ends: defaultEnds),
        .init(index: 3, name: "Четверг", subjects: ["Литература", "Геометрия", "География", "Физика", "Английский язык", "Физкультура / Музыка", "История"], starts: defaultStarts, ends: defaultEnds),
        .init(index: 4, name: "Пятница", subjects: ["Алгебра", "Информатика", "Биология", "Английский язык", "Русский язык", "История"], starts: defaultStarts, ends: defaultEnds)
    ]

    @Published private(set) var days = fallbackDays
    @Published var isLoading = false
    @Published var isBanned = false
    @Published var banReason = "Доступ к приложению ограничен."
    @Published var connectionError: String?

    func day(for index: Int) -> SchoolDay? {
        days.first { $0.index == index }
    }

    func load() async {
        isLoading = true
        connectionError = nil
        defer { isLoading = false }

        async let scheduleTask: Void = loadSchedule()
        async let deviceTask: Void = pingDevice()
        _ = await (scheduleTask, deviceTask)
    }

    private func loadSchedule() async {
        guard let url = URL(string: Self.projectURL + "/rest/v1/schedule_lessons?select=weekday,lesson_number,subject,starts_at,ends_at&order=weekday.asc,lesson_number.asc") else { return }
        do {
            var request = URLRequest(url: url)
            request.httpMethod = "GET"
            request.setValue(Self.publishableKey, forHTTPHeaderField: "apikey")
            request.setValue("application/json", forHTTPHeaderField: "Accept")
            let (data, response) = try await URLSession.shared.data(for: request)
            guard let http = response as? HTTPURLResponse, (200..<300).contains(http.statusCode) else {
                throw URLError(.badServerResponse)
            }
            let rows = try JSONDecoder().decode([ScheduleRow].self, from: data)
            guard !rows.isEmpty else { return }
            var updated: [SchoolDay] = []
            let names = ["Понедельник", "Вторник", "Среда", "Четверг", "Пятница"]
            for weekday in 1...5 {
                let lessons = rows.filter { $0.weekday == weekday }.sorted { $0.lesson_number < $1.lesson_number }
                guard !lessons.isEmpty else { continue }
                updated.append(SchoolDay(
                    index: weekday - 1,
                    name: names[weekday - 1],
                    subjects: lessons.map(\.subject),
                    starts: lessons.map { String($0.starts_at.prefix(5)) },
                    ends: lessons.map { String($0.ends_at.prefix(5)) }
                ))
            }
            if !updated.isEmpty { days = updated }
        } catch {
            connectionError = "Не удалось обновить расписание. Показана последняя встроенная версия."
        }
    }

    private func pingDevice() async {
        let defaults = UserDefaults.standard
        let deviceID: String
        if let saved = defaults.string(forKey: "schedule_device_id") {
            deviceID = saved
        } else {
            deviceID = UUID().uuidString.lowercased()
            defaults.set(deviceID, forKey: "schedule_device_id")
        }

        guard let url = URL(string: Self.projectURL + "/rest/v1/rpc/device_ping") else { return }
        var request = URLRequest(url: url)
        request.httpMethod = "POST"
        request.setValue(Self.publishableKey, forHTTPHeaderField: "apikey")
        request.setValue("application/json", forHTTPHeaderField: "Content-Type")
        let version = Bundle.main.infoDictionary?["CFBundleShortVersionString"] as? String ?? "1.0"
        let body: [String: String] = [
            "p_device_id": deviceID,
            "p_device_name": "iPhone / iPad",
            "p_manufacturer": "Apple",
            "p_model": UIDevice.current.model,
            "p_app_version": version
        ]
        request.httpBody = try? JSONSerialization.data(withJSONObject: body)
        do {
            let (data, response) = try await URLSession.shared.data(for: request)
            guard let http = response as? HTTPURLResponse, (200..<300).contains(http.statusCode) else { return }
            let result = try JSONDecoder().decode(DevicePingResponse.self, from: data)
            if result.banned {
                banReason = result.reason?.isEmpty == false ? result.reason! : "Доступ к приложению ограничен."
                if let until = result.banned_until {
                    banReason += "\nДо: " + until
                }
                isBanned = true
            }
        } catch {
            // The app remains usable when the device registry is temporarily unavailable.
        }
    }

    static var todayIndex: Int {
        let weekday = Calendar.current.component(.weekday, from: Date())
        return weekday == 1 ? 6 : weekday - 2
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
        day.subjects.indices.first {
            let start = day.starts.indices.contains($0) ? day.starts[$0] : defaultStarts[$0]
            let end = day.ends.indices.contains($0) ? day.ends[$0] : defaultEnds[$0]
            return now >= date(start, on: now) && now < date(end, on: now)
        }
    }

    static func status(on day: SchoolDay, now: Date = Date()) -> String {
        if let lesson = currentLesson(on: day, now: now) { return "Сейчас · \(lesson + 1)-й урок" }
        if let next = day.subjects.indices.first(where: {
            let start = day.starts.indices.contains($0) ? day.starts[$0] : defaultStarts[$0]
            return now < date(start, on: now)
        }) {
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
            let end = day.ends.indices.contains(lesson) ? day.ends[lesson] : defaultEnds[lesson]
            return "До конца: \(max(0, Int(ceil(date(end, on: now).timeIntervalSince(now) / 60)))) мин"
        }
        if let next = day.subjects.indices.first(where: {
            let start = day.starts.indices.contains($0) ? day.starts[$0] : defaultStarts[$0]
            return now < date(start, on: now)
        }) {
            let start = day.starts.indices.contains(next) ? day.starts[next] : defaultStarts[next]
            return "Начало в \(start)"
        }
        return "До завтра!"
    }
}
