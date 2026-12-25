import SwiftUI
import Shared

struct RootView: View {
    @ObservedObject var store: App11Store
    @State private var showSplash = true
    @State private var selectedTab = 0

    var body: some View {
        let palette = store.palette
        ZStack {
            palette.background.ignoresSafeArea()

            if let error = store.dbError {
                DbErrorView(store: store, palette: palette, errorDetail: error)
            } else {
                TabView(selection: $selectedTab) {
                    TodayTabView(store: store, palette: palette) {
                        selectedTab = 3
                    }
                    .tabItem {
                        Label(store.t("Today", "Сегодня"), systemImage: "checkmark.circle")
                    }
                    .tag(0)

                    PlansTabView(store: store, palette: palette)
                        .tabItem {
                            Label(store.t("Plans", "Планы"), systemImage: "list.bullet")
                        }
                        .tag(1)

                    TreeView(store: store, palette: palette)
                        .tabItem {
                            Label(store.t("Tree", "Дерево"), systemImage: "leaf")
                        }
                        .tag(2)

                    CharacterView(store: store, palette: palette)
                        .tabItem {
                            Label(store.t("Progress", "Прогресс"), systemImage: "person.crop.circle")
                        }
                        .tag(3)

                    SettingsTabView(store: store, palette: palette)
                        .tabItem {
                            Label(store.t("Settings", "Настройки"), systemImage: "gearshape")
                        }
                        .tag(4)
                }
                .tint(palette.primary)
            }

            if showSplash {
                SplashView(palette: palette)
                    .transition(.opacity)
                    .zIndex(1)
            }
        }
        .preferredColorScheme(palette.isLight ? .light : .dark)
        .onAppear {
            DispatchQueue.main.asyncAfter(deadline: .now() + 0.9) {
                withAnimation(.easeOut(duration: 0.28)) {
                    showSplash = false
                }
            }
        }
    }
}

private struct SplashView: View {
    let palette: AppThemePalette
    @State private var pulse = false

    var body: some View {
        ZStack {
            palette.background.ignoresSafeArea()
            VStack(spacing: 16) {
                BrandStarView(size: 72, color: palette.primary)
                    .scaleEffect(pulse ? 1.0 : 0.88)
                    .opacity(pulse ? 1.0 : 0.65)
                Text("11")
                    .font(.system(size: 20, weight: .semibold))
                    .foregroundColor(palette.onSurface)
            }
        }
        .onAppear {
            withAnimation(.easeOut(duration: 0.6)) {
                pulse = true
            }
        }
    }
}

private struct DbErrorView: View {
    @ObservedObject var store: App11Store
    let palette: AppThemePalette
    let errorDetail: String

    var body: some View {
        VStack(spacing: 16) {
            BrandStarView(size: 48, color: palette.error)
            Text(store.t("Database unavailable", "База данных недоступна"))
                .font(.headline)
                .foregroundColor(palette.onSurface)
            Text(errorDetail)
                .font(.caption)
                .foregroundColor(palette.textSecondary)
                .multilineTextAlignment(.center)
                .padding(.horizontal, 24)
            Button(store.t("Retry", "Повторить")) {
                store.retryDatabase()
            }
            .buttonStyle(.borderedProminent)
            .tint(palette.primary)
        }
        .padding()
    }
}

struct ModuleDisabledCard: View {
    @ObservedObject var store: App11Store
    let palette: AppThemePalette

    var body: some View {
        VStack(spacing: 12) {
            Text(store.t("Module 11 is disabled", "Модуль 11 выключен"))
                .font(.headline)
                .foregroundColor(palette.onSurface)
            Text(store.t("Enable it to view daily tasks and plans.", "Включите его, чтобы видеть задачи и планы."))
                .font(.subheadline)
                .foregroundColor(palette.textSecondary)
                .multilineTextAlignment(.center)
            Button(store.t("Enable module 11", "Включить модуль 11")) {
                store.setModuleEnabled(11, enabled: true)
            }
            .buttonStyle(.borderedProminent)
            .tint(palette.primary)
        }
        .padding(24)
        .frame(maxWidth: .infinity)
        .background(palette.surface)
        .clipShape(RoundedRectangle(cornerRadius: 16))
        .padding()
    }
}
