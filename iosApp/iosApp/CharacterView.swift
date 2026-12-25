import SwiftUI
import Shared

struct CharacterView: View {
    @ObservedObject var store: App11Store
    let palette: AppThemePalette
    @State private var showAvatarEditor = false

    var body: some View {
        NavigationStack {
            ScrollView {
                if !store.module11Enabled {
                    ModuleDisabledCard(store: store, palette: palette)
                } else if let p = store.progress {
                    let now = store.nowMillis()
                    let streak = store.activeStreak()
                    let achCount = Int32(store.unlockedAchievementIds.count)
                    let passiveMult = GameRules.shared.passiveMultiplier(rebirths: p.rebirths, achievementsCount: achCount)
                    let streakMult = GameRules.shared.streakMultiplier(streak: streak)
                    let tempMult = GameRules.shared.tempMultiplier(buffExpiryTime: p.buffExpiryTime, now: now)
                    let buffActive = GameRules.shared.isBuffActive(buffExpiryTime: p.buffExpiryTime, now: now)
                    let req = max(1, GameRules.shared.requiredXp(level: p.level))
                    let frac = min(1.0, max(0.0, Double(p.currentXp) / Double(req)))

                    VStack(spacing: 14) {
                        // Avatar header + edit entry
                        VStack(spacing: 10) {
                            AvatarViewSwift(draft: store.currentAvatar, size: 104)
                            Text(store.localizedTitle(p.avatarTitleId))
                                .font(.caption.weight(.medium))
                                .foregroundColor(palette.textSecondary)
                            Text(store.t("Level \(p.level)", "Уровень \(p.level)"))
                                .font(.title2.weight(.semibold))
                                .foregroundColor(palette.onSurface)
                            ProgressView(value: frac)
                                .tint(palette.primary)
                            Text("\(p.currentXp) / \(req) XP")
                                .font(.caption)
                                .foregroundColor(palette.textSecondary)
                            Button {
                                showAvatarEditor = true
                            } label: {
                                Label(store.t("Edit avatar", "Редактировать аватар"), systemImage: "pencil")
                                    .font(.subheadline.weight(.medium))
                            }
                            .buttonStyle(.borderedProminent)
                            .tint(palette.primary)
                        }
                        .padding(16)
                        .frame(maxWidth: .infinity)
                        .background(palette.surface)
                        .clipShape(RoundedRectangle(cornerRadius: 16))

                        // Stats & multipliers
                        VStack(spacing: 10) {
                            statRow(store.t("Streak", "Серия"), "\(streak) \(store.t("days", "дней"))", palette)
                            statRow(store.t("Rebirths", "Перерождения"), "\(p.rebirths)", palette)
                            statRow(store.t("Passive XP multiplier", "Постоянный множитель XP"), String(format: "×%.2f", passiveMult), palette)
                            statRow(store.t("Streak multiplier", "Множитель серии"), String(format: "×%.2f", streakMult), palette)
                            if buffActive {
                                let remHours = max(1, GameRules.shared.buffRemainingMillis(buffExpiryTime: p.buffExpiryTime, now: now) / 3_600_000)
                                statRow(store.t("Active boost", "Активный буст"), "\(String(format: "×%.2f", tempMult)) · \(remHours) \(store.t("h", "ч"))", palette)
                            } else {
                                statRow(store.t("Active boost", "Активный буст"), store.t("None", "Нет"), palette)
                            }
                        }
                        .padding(16)
                        .background(palette.surface)
                        .clipShape(RoundedRectangle(cornerRadius: 16))

                        // Theme picker (incl. Super light)
                        VStack(alignment: .leading, spacing: 10) {
                            Text(store.t("Theme", "Тема"))
                                .font(.subheadline.weight(.semibold))
                                .foregroundColor(palette.onSurface)
                            LazyVGrid(columns: [GridItem(.adaptive(minimum: 120), spacing: 8)], spacing: 8) {
                                ForEach(AppThemePalette.all, id: \.id) { item in
                                    let unlocked = store.isThemeUnlocked(item.id)
                                    let selected = store.activeThemeId == item.id
                                    Button {
                                        store.selectTheme(item.id)
                                    } label: {
                                        HStack(spacing: 8) {
                                            Circle()
                                                .fill(item.primary)
                                                .frame(width: 14, height: 14)
                                            Text(AppThemePalette.displayName(item.id, isRussian: store.isRussian))
                                                .font(.caption.weight(.medium))
                                                .foregroundColor(unlocked ? palette.onSurface : palette.textTertiary)
                                                .lineLimit(1)
                                            Spacer()
                                            if selected {
                                                Image(systemName: "checkmark").font(.caption2).foregroundColor(palette.primary)
                                            } else if !unlocked {
                                                Image(systemName: "lock").font(.caption2).foregroundColor(palette.textTertiary)
                                            }
                                        }
                                        .padding(10)
                                        .background(selected ? palette.primary.opacity(0.14) : palette.surfaceVariant)
                                        .clipShape(RoundedRectangle(cornerRadius: 10))
                                    }
                                    .disabled(!unlocked)
                                }
                            }
                        }
                        .padding(16)
                        .background(palette.surface)
                        .clipShape(RoundedRectangle(cornerRadius: 16))

                        RebirthAchievementsSection(store: store, palette: palette)
                    }
                    .padding(16)
                }
            }
            .background(palette.background)
            .navigationTitle(store.t("Progress", "Прогресс"))
            .sheet(isPresented: $showAvatarEditor) {
                AvatarEditorView(store: store)
            }
        }
    }

    private func statRow(_ label: String, _ value: String, _ palette: AppThemePalette) -> some View {
        HStack {
            Text(label)
                .font(.subheadline)
                .foregroundColor(palette.textSecondary)
            Spacer()
            Text(value)
                .font(.subheadline.weight(.semibold))
                .foregroundColor(palette.onSurface)
        }
    }
}
