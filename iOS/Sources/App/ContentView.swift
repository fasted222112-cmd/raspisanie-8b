import SwiftUI

private enum AppTab: String, CaseIterable {
    case today = "Сегодня", week = "Неделя", settings = "Настройки", about = "О нас"
    var symbol: String {
        switch self {
        case .today: return "sun.max.fill"
        case .week: return "calendar"
        case .settings: return "slider.horizontal.3"
        case .about: return "info.circle"
        }
    }
}

struct ContentView: View {
    @AppStorage("mintAccent") private var mintAccent = true
    @AppStorage("compactCards") private var compactCards = false
    @StateObject private var store = ScheduleStore()
    @State private var selectedTab: AppTab = .today
    @State private var selectedDay = ScheduleStore.todayIndex
    @State private var ambientShift = false
    @Namespace private var tabNamespace

    private var accent: Color { mintAccent ? Color(red: 0.35, green: 1.0, blue: 0.72) : Color(red: 0.48, green: 0.68, blue: 1.0) }

    var body: some View {
        ZStack {
            LiquidBackdrop(accent: accent, shifted: ambientShift)
                .ignoresSafeArea()
            VStack(spacing: 0) {
                header
                ScrollView(showsIndicators: false) {
                    VStack(spacing: 18) {
                        Group {
                            switch selectedTab {
                            case .today: todayScreen
                            case .week: weekScreen
                            case .settings: settingsScreen
                            case .about: aboutScreen
                            }
                        }
                        .id(selectedTab)
                        .transition(.opacity.combined(with: .scale(scale: 0.985)))
                    }
                    .padding(.horizontal, 18)
                    .padding(.top, 14)
                    .padding(.bottom, 24)
                }
                tabBar
            }
        }
        .tint(accent)
        .animation(.spring(response: 0.48, dampingFraction: 0.88), value: selectedTab)
        .onAppear {
            withAnimation(.easeInOut(duration: 9).repeatForever(autoreverses: true)) {
                ambientShift = true
            }
        }
        .task { await store.load() }
        .alert("Доступ ограничен", isPresented: $store.isBanned) {
            Button("Закрыть", role: .cancel) { }
        } message: {
            Text(store.banReason)
        }
    }

    private var header: some View {
        HStack {
            VStack(alignment: .leading, spacing: 4) {
                Text("РАСПИСАНИЕ").font(.system(size: 10, weight: .bold, design: .rounded)).tracking(2.4).foregroundStyle(accent)
                Text("8Б").font(.system(size: 32, weight: .bold, design: .rounded))
            }
            Spacer()
            Image(systemName: "sparkles").font(.system(size: 18, weight: .semibold)).foregroundStyle(accent)
                .frame(width: 46, height: 46)
                .background(.ultraThinMaterial, in: Circle())
                .overlay(Circle().stroke(LinearGradient(colors: [.white.opacity(0.42), .white.opacity(0.06)], startPoint: .topLeading, endPoint: .bottomTrailing), lineWidth: 1))
                .shadow(color: accent.opacity(0.16), radius: 18, y: 7)
        }
        .padding(.horizontal, 22)
        .padding(.top, 10)
        .padding(.bottom, 6)
    }

    private var todayScreen: some View {
        TimelineView(.periodic(from: .now, by: 30)) { context in
            let index = ScheduleStore.todayIndex
            if let day = store.day(for: index) {
                VStack(spacing: 16) {
                    VStack(alignment: .leading, spacing: 12) {
                        HStack {
                            Label(day.name, systemImage: "calendar").font(.subheadline.weight(.semibold)).foregroundStyle(.white.opacity(0.7))
                            Spacer()
                            Text(Date.now.formatted(.dateTime.day().month(.wide))).font(.caption).foregroundStyle(.white.opacity(0.5))
                        }
                        Text(ScheduleStore.status(on: day, now: context.date))
                            .font(.caption.weight(.bold)).foregroundStyle(accent)
                        Text(ScheduleStore.headline(on: day, now: context.date))
                            .font(.system(size: 27, weight: .bold, design: .rounded)).fixedSize(horizontal: false, vertical: true)
                        HStack {
                            Label(ScheduleStore.countdown(on: day, now: context.date), systemImage: "timer")
                                .font(.subheadline.weight(.medium)).foregroundStyle(.white.opacity(0.75))
                            Spacer()
                            Text("\(day.subjects.count) уроков").font(.caption).foregroundStyle(.white.opacity(0.5))
                        }
                    }
                    .padding(20)
                    .background {
                        RoundedRectangle(cornerRadius: 28).fill(.ultraThinMaterial)
                            .overlay(RoundedRectangle(cornerRadius: 28).stroke(accent.opacity(0.28), lineWidth: 1))
                    }

                    VStack(alignment: .leading, spacing: 12) {
                        sectionTitle("План на день", subtitle: "ПОНЕДЕЛЬНИК — ПЯТНИЦА")
                        ForEach(day.subjects.indices, id: \.self) { i in
                            lessonRow(number: i + 1, subject: day.subjects[i], start: day.starts[i], end: day.ends[i], active: ScheduleStore.currentLesson(on: day, now: context.date) == i)
                        }
                    }
                }
            } else {
                emptyDay
            }
        }
    }

    private var weekScreen: some View {
        VStack(spacing: 14) {
            sectionTitle("Вся неделя", subtitle: "РАСПИСАНИЕ 8Б")
            ForEach(store.days) { day in
                VStack(alignment: .leading, spacing: 10) {
                    HStack {
                        Text(day.name).font(.headline)
                        Spacer()
                        Text("\(day.subjects.count) уроков").font(.caption).foregroundStyle(.white.opacity(0.5))
                    }
                    ForEach(day.subjects.indices, id: \.self) { i in
                        HStack(spacing: 10) {
                            Text("\(i + 1)").font(.caption.monospacedDigit().weight(.bold)).foregroundStyle(accent).frame(width: 22)
                            Text(day.subjects[i]).font(.subheadline)
                            Spacer()
                            Text("\(day.starts.indices.contains(i) ? day.starts[i] : "—") — \(day.ends.indices.contains(i) ? day.ends[i] : "—")").font(.caption.monospacedDigit()).foregroundStyle(.white.opacity(0.45))
                        }
                    }
                }
                .padding(16)
                .glassCard(accent: accent)
            }
            Text("Суббота и воскресенье — выходные")
                .font(.caption).foregroundStyle(.white.opacity(0.45)).padding(.top, 4)
        }
    }

    private var settingsScreen: some View {
        VStack(alignment: .leading, spacing: 16) {
            sectionTitle("Настройки", subtitle: "ПЕРСОНАЛИЗАЦИЯ")
            VStack(spacing: 0) {
                Toggle(isOn: $mintAccent) {
                    Label("Мятный акцент", systemImage: "paintpalette")
                }.tint(accent).padding(16)
                Divider().overlay(.white.opacity(0.1)).padding(.leading, 16)
                Toggle(isOn: $compactCards) {
                    Label("Компактные карточки", systemImage: "rectangle.compress.vertical")
                }.tint(accent).padding(16)
            }
            .glassCard(accent: accent)
            Text("Изменения сохраняются автоматически.")
                .font(.caption).foregroundStyle(.white.opacity(0.45)).padding(.horizontal, 4)
        }
    }

    private var aboutScreen: some View {
        VStack(spacing: 16) {
            Image(systemName: "graduationcap.fill")
                .font(.system(size: 42)).foregroundStyle(accent)
                .frame(width: 100, height: 100)
                .background(.ultraThinMaterial, in: RoundedRectangle(cornerRadius: 30))
                .overlay(RoundedRectangle(cornerRadius: 30).stroke(accent.opacity(0.3), lineWidth: 1))
            Text("Расписание 8Б").font(.title2.bold())
            Text("Твоё расписание — всегда под рукой.")
                .font(.subheadline).foregroundStyle(.white.opacity(0.6))
            VStack(spacing: 8) {
                Text("СОЗДАТЕЛЬ").font(.caption2.weight(.bold)).tracking(2).foregroundStyle(accent)
                Text("Хабибуллин Кирилл").font(.headline)
                Text("Версия 1.0 · iOS").font(.caption).foregroundStyle(.white.opacity(0.45))
            }
            .frame(maxWidth: .infinity).padding(22).glassCard(accent: accent)
        }
        .frame(maxWidth: .infinity).padding(.top, 28)
    }

    private var emptyDay: some View {
        VStack(spacing: 12) {
            Image(systemName: "sun.max.fill").font(.largeTitle).foregroundStyle(accent)
            Text("Сегодня выходной!").font(.title2.bold())
            Text("Можно немного отдохнуть.").foregroundStyle(.white.opacity(0.6))
        }.frame(maxWidth: .infinity).padding(40).glassCard(accent: accent)
    }

    private func sectionTitle(_ title: String, subtitle: String) -> some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(title).font(.title2.bold())
            Text(subtitle).font(.caption2.weight(.bold)).tracking(1.7).foregroundStyle(accent.opacity(0.8))
        }.frame(maxWidth: .infinity, alignment: .leading).padding(.bottom, 2)
    }

    private func lessonRow(number: Int, subject: String, start: String, end: String, active: Bool) -> some View {
        HStack(spacing: 12) {
            Text(String(format: "%02d", number))
                .font(.caption.monospacedDigit().bold()).foregroundStyle(active ? .black : accent)
                .frame(width: 34, height: 34)
                .background(active ? accent : accent.opacity(0.12), in: RoundedRectangle(cornerRadius: 11))
            VStack(alignment: .leading, spacing: 3) {
                Text(subject).font(.subheadline.weight(active ? .bold : .medium))
                Text("\(start) — \(end)").font(.caption2.monospacedDigit()).foregroundStyle(.white.opacity(0.45))
            }
            Spacer()
            if active { Image(systemName: "waveform.path").foregroundStyle(accent) }
        }
        .padding(compactCards ? 9 : 12)
        .background(active ? accent.opacity(0.10) : .white.opacity(0.035), in: RoundedRectangle(cornerRadius: 17))
        .overlay(RoundedRectangle(cornerRadius: 17).stroke(active ? accent.opacity(0.35) : .white.opacity(0.06), lineWidth: 1))
    }

    private var tabBar: some View {
        HStack(spacing: 4) {
            ForEach(AppTab.allCases, id: \.self) { tab in
                Button {
                    withAnimation(.spring(response: 0.42, dampingFraction: 0.78)) {
                        selectedTab = tab
                    }
                } label: {
                    VStack(spacing: 5) {
                        Image(systemName: tab.symbol).font(.system(size: 17, weight: .semibold))
                            .symbolEffect(.bounce, value: selectedTab == tab)
                        Text(tab.rawValue).font(.system(size: 10, weight: .semibold))
                    }
                    .foregroundStyle(selectedTab == tab ? accent : .white.opacity(0.48))
                    .frame(maxWidth: .infinity).padding(.vertical, 11)
                    .background {
                        if selectedTab == tab {
                            RoundedRectangle(cornerRadius: 17, style: .continuous)
                                .fill(.white.opacity(0.10))
                                .overlay(RoundedRectangle(cornerRadius: 17, style: .continuous).stroke(.white.opacity(0.12), lineWidth: 1))
                                .matchedGeometryEffect(id: "active-tab", in: tabNamespace)
                        }
                    }
                }
                .buttonStyle(SoftPressStyle())
            }
        }
        .padding(7)
        .background(.ultraThinMaterial, in: RoundedRectangle(cornerRadius: 25, style: .continuous))
        .overlay(RoundedRectangle(cornerRadius: 25, style: .continuous).stroke(LinearGradient(colors: [.white.opacity(0.34), .white.opacity(0.05)], startPoint: .topLeading, endPoint: .bottomTrailing), lineWidth: 1))
        .shadow(color: .black.opacity(0.24), radius: 24, y: 10)
        .padding(.horizontal, 14).padding(.bottom, 6)
    }
}

private struct LiquidBackdrop: View {
    let accent: Color
    let shifted: Bool

    var body: some View {
        ZStack {
            LinearGradient(
                colors: [Color(red: 0.045, green: 0.065, blue: 0.095), Color(red: 0.018, green: 0.025, blue: 0.045), Color(red: 0.025, green: 0.03, blue: 0.055)],
                startPoint: .topLeading,
                endPoint: .bottomTrailing
            )
            Circle()
                .fill(accent.opacity(0.22))
                .frame(width: 330, height: 330)
                .blur(radius: 86)
                .offset(x: shifted ? 165 : 95, y: shifted ? -285 : -220)
            Circle()
                .fill(Color(red: 0.38, green: 0.48, blue: 1).opacity(0.13))
                .frame(width: 300, height: 300)
                .blur(radius: 92)
                .offset(x: shifted ? -180 : -110, y: shifted ? 340 : 260)
        }
        .allowsHitTesting(false)
    }
}

private struct SoftPressStyle: ButtonStyle {
    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .scaleEffect(configuration.isPressed ? 0.965 : 1)
            .opacity(configuration.isPressed ? 0.86 : 1)
            .animation(.spring(response: 0.30, dampingFraction: 0.68), value: configuration.isPressed)
    }
}

private extension View {
    func glassCard(accent: Color) -> some View {
        background {
            RoundedRectangle(cornerRadius: 27, style: .continuous)
                .fill(.ultraThinMaterial)
                .overlay {
                    RoundedRectangle(cornerRadius: 27, style: .continuous)
                        .fill(LinearGradient(colors: [.white.opacity(0.075), .white.opacity(0.012), accent.opacity(0.035)], startPoint: .topLeading, endPoint: .bottomTrailing))
                }
        }
        .overlay {
            RoundedRectangle(cornerRadius: 27, style: .continuous)
                .stroke(LinearGradient(colors: [.white.opacity(0.32), accent.opacity(0.12), .white.opacity(0.045)], startPoint: .topLeading, endPoint: .bottomTrailing), lineWidth: 1)
        }
        .shadow(color: .black.opacity(0.18), radius: 22, y: 9)
        .shadow(color: accent.opacity(0.055), radius: 24, y: 5)
    }
}
