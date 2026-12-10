import WidgetKit
import Foundation
import SwiftUI

private struct WidgetLesson: Decodable, Identifiable {
    let weekday: Int
    let lesson_number: Int
    let subject: String
    let starts_at: String
    let ends_at: String
    var id: Int { lesson_number }
    var start: String { String(starts_at.prefix(5)) }
    var end: String { String(ends_at.prefix(5)) }
}

private struct ScheduleEntry: TimelineEntry {
    let date: Date
    let dayName: String
    let subject: String
    let status: String
    let countdown: String
    let lessons: [WidgetLesson]
}

private struct ScheduleProvider: TimelineProvider {
    private let projectURL = "https://ggmwrekogdyxryfmugkw.supabase.co"
    private let publishableKey = "sb_publishable_n-mWAIWgJVPJwdlVANlQgQ_cyG9F7lG"

    func placeholder(in context: Context) -> ScheduleEntry {
        ScheduleEntry(date: .now, dayName: "Понедельник", subject: "Алгебра", status: "Сейчас · 4-й урок", countdown: "До конца: 18 мин", lessons: [])
    }
    func getSnapshot(in context: Context, completion: @escaping (ScheduleEntry) -> Void) {
        Task { completion(await makeEntry()) }
    }
    func getTimeline(in context: Context, completion: @escaping (Timeline<ScheduleEntry>) -> Void) {
        Task {
            let now = Date()
            let lessons = await fetchLessons()
            let entries = (0...12).map { offset in
                makeEntry(at: now.addingTimeInterval(Double(offset) * 15 * 60), lessons: lessons)
            }
            completion(Timeline(entries: entries, policy: .after(now.addingTimeInterval(60 * 60))))
        }
    }
    private func fetchLessons() async -> [WidgetLesson] {
        guard var components = URLComponents(string: projectURL + "/rest/v1/schedule_lessons") else { return [] }
        components.queryItems = [
            URLQueryItem(name: "select", value: "weekday,lesson_number,subject,starts_at,ends_at"),
            URLQueryItem(name: "order", value: "weekday.asc,lesson_number.asc")
        ]
        guard let url = components.url else { return [] }
        var request = URLRequest(url: url)
        request.setValue(publishableKey, forHTTPHeaderField: "apikey")
        request.setValue("application/json", forHTTPHeaderField: "Accept")
        do {
            let (data, response) = try await URLSession.shared.data(for: request)
            guard let http = response as? HTTPURLResponse, (200..<300).contains(http.statusCode) else { return [] }
            return try JSONDecoder().decode([WidgetLesson].self, from: data)
        } catch { return [] }
    }
    private func makeEntry() async -> ScheduleEntry {
        makeEntry(at: .now, lessons: await fetchLessons())
    }
    private func makeEntry(at date: Date, lessons remoteLessons: [WidgetLesson]) -> ScheduleEntry {
        let weekday = Calendar.current.component(.weekday, from: date)
        let dayIndex = weekday == 1 ? 6 : weekday - 2
        let names = ["Понедельник", "Вторник", "Среда", "Четверг", "Пятница"]
        let fallback: [[String]] = [
            ["Разговоры о важном", "Русский язык", "Родной язык", "Алгебра", "Башкирский язык", "Химия", "География"],
            ["Геометрия", "Вероятность и статистика", "Литература", "Физкультура", "Английский язык", "Физика", "Труд"],
            ["Алгебра", "Биология", "Русский язык", "Родная литература", "Химия", "История", "ОБЗР"],
            ["Литература", "Геометрия", "География", "Физика", "Английский язык", "Физкультура / Музыка", "История"],
            ["Алгебра", "Информатика", "Биология", "Английский язык", "Русский язык", "История"]
        ]
        let starts = ["08:00", "08:45", "09:35", "10:25", "11:15", "12:05", "12:50"]
        let ends = ["08:40", "09:25", "10:15", "11:05", "11:55", "12:45", "13:30"]
        guard (0..<5).contains(dayIndex) else {
            return ScheduleEntry(date: date, dayName: "Выходной", subject: "Можно отдыхать", status: "Сегодня нет уроков", countdown: "До понедельника", lessons: [])
        }
        let remote = remoteLessons.filter { $0.weekday == dayIndex + 1 }.sorted { $0.lesson_number < $1.lesson_number }
        let list: [WidgetLesson] = remote.isEmpty ? fallback[dayIndex].enumerated().map { index, subject in
            WidgetLesson(weekday: dayIndex + 1, lesson_number: index + 1, subject: subject, starts_at: starts[index], ends_at: ends[index])
        } : remote
        func clock(_ value: String) -> Date {
            let parts = value.split(separator: ":").compactMap { Int($0) }
            return Calendar.current.date(bySettingHour: parts.first ?? 0, minute: parts.last ?? 0, second: 0, of: date) ?? date
        }
        for lesson in list {
            if date >= clock(lesson.start) && date < clock(lesson.end) {
                let left = max(0, Int(ceil(clock(lesson.end).timeIntervalSince(date) / 60)))
                return ScheduleEntry(date: date, dayName: names[dayIndex], subject: lesson.subject, status: "Сейчас · \(lesson.lesson_number)-й урок", countdown: "До конца: \(left) мин", lessons: list)
            }
            if date < clock(lesson.start) {
                return ScheduleEntry(date: date, dayName: names[dayIndex], subject: lesson.subject, status: "Следующий · \(lesson.lesson_number)-й урок", countdown: "Начало в \(lesson.start)", lessons: list)
            }
        }
        return ScheduleEntry(date: date, dayName: names[dayIndex], subject: "Уроки закончились", status: names[dayIndex], countdown: "До завтра", lessons: list)
    }
}

private struct ScheduleWidgetView: View {
    @Environment(\.widgetFamily) private var family
    let entry: ScheduleEntry
    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            HStack {
                Text("РАСПИСАНИЕ 8Б").font(.system(size: 9, weight: .heavy)).tracking(1.4).foregroundStyle(Color.mint)
                Spacer()
                Text(entry.dayName).font(.caption2).foregroundStyle(.secondary)
                Image(systemName: "sparkles").foregroundStyle(Color.mint)
            }
            if family == .systemLarge {
                ForEach(entry.lessons) { lesson in
                    HStack(spacing: 8) {
                        Text("\(lesson.lesson_number)").font(.caption2.monospacedDigit().bold()).foregroundStyle(Color.mint).frame(width: 16)
                        Text(lesson.subject).font(.caption).lineLimit(1)
                        Spacer(minLength: 4)
                        Text(lesson.start).font(.caption2.monospacedDigit()).foregroundStyle(.secondary)
                    }.padding(.vertical, 2)
                }
                Spacer(minLength: 0)
                Text(entry.status + " · " + entry.countdown).font(.caption2.weight(.semibold)).foregroundStyle(Color.mint)
            } else {
                Text(entry.status).font(.caption.weight(.semibold)).foregroundStyle(.secondary)
                Text(entry.subject).font(.system(size: 20, weight: .bold, design: .rounded)).lineLimit(2).minimumScaleFactor(0.75)
                Spacer(minLength: 0)
                Text(entry.countdown).font(.caption2.weight(.medium)).foregroundStyle(Color.mint)
            }
        }
        .padding()
        .containerBackground(.ultraThinMaterial, for: .widget)
    }
}

@main
struct ScheduleWidget: Widget {
    let kind = "ScheduleWidget"
    var body: some WidgetConfiguration {
        StaticConfiguration(kind: kind, provider: ScheduleProvider()) { entry in
            ScheduleWidgetView(entry: entry)
        }
        .configurationDisplayName("Расписание 8Б")
        .description("Текущий урок, время до конца занятия и расписание на день.")
        .supportedFamilies([.systemSmall, .systemMedium, .systemLarge])
    }
}
