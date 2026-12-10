import WidgetKit
import SwiftUI

private struct ScheduleEntry: TimelineEntry {
    let date: Date
    let subject: String
    let status: String
    let countdown: String
    let lessonNumber: Int?
}

private struct ScheduleProvider: TimelineProvider {
    func placeholder(in context: Context) -> ScheduleEntry {
        ScheduleEntry(date: .now, subject: "Алгебра", status: "Сейчас · 4-й урок", countdown: "До конца: 18 мин", lessonNumber: 4)
    }
    func getSnapshot(in context: Context, completion: @escaping (ScheduleEntry) -> Void) {
        completion(makeEntry())
    }
    func getTimeline(in context: Context, completion: @escaping (Timeline<ScheduleEntry>) -> Void) {
        let now = Date()
        let entries = (0...20).map { offset -> ScheduleEntry in
            makeEntry(at: now.addingTimeInterval(Double(offset) * 5 * 60))
        }
        completion(Timeline(entries: entries, policy: .after(now.addingTimeInterval(60 * 60))))
    }
    private func makeEntry(at date: Date = .now) -> ScheduleEntry {
        let weekday = Calendar.current.component(.weekday, from: date)
        let dayIndex = weekday == 1 ? 6 : weekday - 2
        let subjects = [
            ["Разговоры о важном", "Русский язык", "Родной язык", "Алгебра", "Башкирский язык", "Химия", "География"],
            ["Геометрия", "Вероятность и статистика", "Литература", "Физкультура", "Английский язык", "Физика", "Труд"],
            ["Алгебра", "Биология", "Русский язык", "Родная литература", "Химия", "История", "ОБЗР"],
            ["Литература", "Геометрия", "География", "Физика", "Английский язык", "Физкультура / Музыка", "История"],
            ["Алгебра", "Информатика", "Биология", "Английский язык", "Русский язык", "История"]
        ]
        let starts = ["08:00", "08:45", "09:35", "10:25", "11:15", "12:05", "12:50"]
        let ends = ["08:40", "09:25", "10:15", "11:05", "11:55", "12:45", "13:30"]
        guard dayIndex >= 0, dayIndex < subjects.count else {
            return ScheduleEntry(date: date, subject: "Выходной!", status: "Сегодня можно отдыхать", countdown: "До понедельника", lessonNumber: nil)
        }
        func time(_ value: String) -> Date {
            let p = value.split(separator: ":").compactMap { Int($0) }
            return Calendar.current.date(bySettingHour: p[0], minute: p[1], second: 0, of: date) ?? date
        }
        let list = subjects[dayIndex]
        for i in list.indices {
            if date >= time(starts[i]) && date < time(ends[i]) {
                let left = max(0, Int(ceil(time(ends[i]).timeIntervalSince(date) / 60)))
                return ScheduleEntry(date: date, subject: list[i], status: "Сейчас · \(i + 1)-й урок", countdown: "Ещё \(left) мин", lessonNumber: i + 1)
            }
            if date < time(starts[i]) {
                return ScheduleEntry(date: date, subject: list[i], status: "Следующий · \(i + 1)-й урок", countdown: "Начало в \(starts[i])", lessonNumber: i + 1)
            }
        }
        return ScheduleEntry(date: date, subject: "Уроки закончились", status: "Отдыхай!", countdown: "До завтра", lessonNumber: nil)
    }
}

private struct ScheduleWidgetView: View {
    let entry: ScheduleEntry
    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            HStack {
                Text("РАСПИСАНИЕ 8Б").font(.system(size: 9, weight: .heavy)).tracking(1.4).foregroundStyle(Color.mint)
                Spacer()
                Image(systemName: "sparkles").foregroundStyle(Color.mint)
            }
            Text(entry.status).font(.caption.weight(.semibold)).foregroundStyle(.secondary)
            Text(entry.subject).font(.system(size: 20, weight: .bold, design: .rounded)).lineLimit(2).minimumScaleFactor(0.75)
            Spacer(minLength: 0)
            Text(entry.countdown).font(.caption2.weight(.medium)).foregroundStyle(Color.mint)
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
        .description("Текущий урок и время до конца занятия.")
        .supportedFamilies([.systemSmall, .systemMedium])
    }
}
