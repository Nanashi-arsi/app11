import SwiftUI
import Shared

struct RebirthAchievementsSection: View {
    @ObservedObject var store: App11Store
    let palette: AppThemePalette
    @State private var confirmRebirth = false
    @State private var selectedAchievement: AchievementDef? = nil

    var body: some View {
        if let p = store.progress {
            let targetLevel = GameRules.shared.rebirthLevel(rebirths: p.rebirths)
            let canRebirth = p.level >= targetLevel
            let frac = Double(GameRules.shared.rebirthProgress(level: p.level, rebirths: p.rebirths))
            let unlocked = store.achievements.filter { store.unlockedAchievementIds.contains($0.id) }
            let locked = store.achievements.filter { !store.unlockedAchievementIds.contains($0.id) }

            VStack(spacing: 14) {
                // Rebirth card
                VStack(alignment: .leading, spacing: 10) {
                    HStack {
                        Text(store.t("Rebirth", "Перерождение"))
                            .font(.subheadline.weight(.semibold))
                            .foregroundColor(palette.onSurface)
                        Spacer()
                        Text("\(p.level) / \(targetLevel)")
                            .font(.caption.weight(.semibold))
                            .foregroundColor(palette.primary)
                    }
                    ProgressView(value: frac).tint(palette.primary)
                    Text(store.t(
                        "Rewards: +10% permanent XP, +20% boost for 7 days. Resets current level to 1.",
                        "Награды: +10% постоянный XP, +20% буст на 7 дней. Сбрасывает текущий уровень до 1."
                    ))
                    .font(.caption)
                    .foregroundColor(palette.textSecondary)
                    Button(store.t("Reboot", "Перерождение")) {
                        confirmRebirth = true
                    }
                    .buttonStyle(.borderedProminent)
                    .tint(palette.primary)
                    .disabled(!canRebirth)
                }
                .padding(16)
                .background(palette.surface)
                .clipShape(RoundedRectangle(cornerRadius: 16))
                .alert(store.t("Confirm rebirth?", "Подтвердить перерождение?"), isPresented: $confirmRebirth) {
                    Button(store.t("Cancel", "Отмена"), role: .cancel) {}
                    Button(store.t("Confirm", "Подтвердить"), role: .destructive) {
                        store.performRebirth()
                    }
                } message: {
                    Text(store.t(
                        "Your level resets to 1 and you gain +10% permanent XP plus a 7-day +20% boost.",
                        "Уровень сбросится до 1, вы получите +10% постоянного XP и буст +20% на 7 дней."
                    ))
                }

                // Achievements: within reach
                VStack(alignment: .leading, spacing: 10) {
                    Text(store.t("Within reach (\(locked.count))", "Впереди (\(locked.count))"))
                        .font(.subheadline.weight(.semibold))
                        .foregroundColor(palette.onSurface)
                    ForEach(locked, id: \.id) { def in
                        achievementRow(def, unlocked: false)
                    }
                }
                .padding(16)
                .background(palette.surface)
                .clipShape(RoundedRectangle(cornerRadius: 16))

                // Achievements: collection
                VStack(alignment: .leading, spacing: 10) {
                    Text(store.t("Collection (\(unlocked.count))", "Коллекция (\(unlocked.count))"))
                        .font(.subheadline.weight(.semibold))
                        .foregroundColor(palette.onSurface)
                    if unlocked.isEmpty {
                        Text(store.t("No achievements unlocked yet", "Пока нет открытых достижений"))
                            .font(.caption)
                            .foregroundColor(palette.textSecondary)
                    } else {
                        ForEach(unlocked, id: \.id) { def in
                            achievementRow(def, unlocked: true)
                        }
                    }
                }
                .padding(16)
                .background(palette.surface)
                .clipShape(RoundedRectangle(cornerRadius: 16))
            }
            .alert(
                store.isRussian ? (selectedAchievement?.title ?? "") : (selectedAchievement?.titleEn ?? ""),
                isPresented: Binding(
                    get: { selectedAchievement != nil },
                    set: { if !$0 { selectedAchievement = nil } }
                )
            ) {
                Button(store.t("Close", "Закрыть"), role: .cancel) {}
            } message: {
                if let def = selectedAchievement {
                    let status = store.unlockedAchievementIds.contains(def.id)
                        ? store.t("Unlocked", "Открыто")
                        : store.t("Locked", "Закрыто")
                    Text("\(store.isRussian ? def.description_ : def.descriptionEn)\n\n\(status)")
                }
            }
        }
    }

    private func achievementRow(_ def: AchievementDef, unlocked: Bool) -> some View {
        Button { selectedAchievement = def } label: {
            HStack(spacing: 10) {
                Image(systemName: unlocked ? "checkmark.seal.fill" : "lock")
                    .foregroundColor(unlocked ? palette.primary : palette.textTertiary)
                VStack(alignment: .leading, spacing: 2) {
                    Text(store.isRussian ? def.title : def.titleEn)
                        .font(.subheadline)
                        .foregroundColor(unlocked ? palette.onSurface : palette.textSecondary)
                    Text(store.isRussian ? def.description_ : def.descriptionEn)
                        .font(.caption)
                        .foregroundColor(palette.textTertiary)
                }
                Spacer()
            }
            .padding(10)
            .background(palette.surfaceVariant)
            .clipShape(RoundedRectangle(cornerRadius: 10))
        }
        .buttonStyle(.plain)
    }
}
