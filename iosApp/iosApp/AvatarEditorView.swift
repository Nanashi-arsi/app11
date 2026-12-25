import SwiftUI
import Shared

struct AvatarEditorView: View {
    @ObservedObject var store: App11Store
    @Environment(\.dismiss) private var dismiss
    @State private var draft: AvatarDraft
    @State private var collapsedKeys: Set<String> = AvatarEditorView.loadCollapsed()

    private let skinPalette: [Int64] = [0xFFFFDBB4, 0xFFF1C27D, 0xFFE0AC69, 0xFFC68642, 0xFF8D5524, 0xFF5C3A21]
    private let hairPalette: [Int64] = [0xFF2B1B17, 0xFF6B4423, 0xFFE6C068, 0xFF9E9E9E]
    private let outfitPalette: [Int64] = [0xFF3B6EA5, 0xFF2EAD5B, 0xFFE5484D, 0xFF374151]
    private let hairStylesEn = ["Short", "Long", "Bob", "Curly", "Buzz", "Ponytail", "Bun", "Wavy", "Pixie", "Mohawk"]
    private let hairStylesRu = ["Короткие", "Длинные", "Каре", "Кудри", "Ёжик", "Хвост", "Пучок", "Волны", "Пикси", "Ирокез"]
    private let eyeStylesEn = ["Normal", "Happy", "Calm", "Wink", "Surprised"]
    private let eyeStylesRu = ["Обычные", "Весёлые", "Спокойные", "Подмиг", "Удивление"]
    private let mouthStylesEn = ["Smile", "Neutral", "Smirk", "Open"]
    private let mouthStylesRu = ["Улыбка", "Нейтральный", "Ухмылка", "Открыт"]
    private let accessoriesEn = ["None", "Glasses", "Headphones", "Cap", "Earrings", "Mask", "Scarf", "Hat"]
    private let accessoriesRu = ["Нет", "Очки", "Наушники", "Кепка", "Серьги", "Маска", "Шарф", "Шляпа"]
    private let outfitTypes = ["tshirt", "hoodie", "tank", "shirt", "sweater", "jacket", "suit", "dress", "sport"]
    private let frameShapes = ["circle", "rounded_square", "hexagon", "capsule"]
    private let frameStyles = ["thin", "double", "gradient", "level"]
    private let glowColors = ["primary", "amber", "green", "purple", "none"]
    private let titleIds = ["novice", "seeker", "master", "legend"]

    init(store: App11Store) {
        self.store = store
        _draft = State(initialValue: store.currentAvatar)
    }

    var body: some View {
        let palette = store.palette
        let hairNames = store.isRussian ? hairStylesRu : hairStylesEn
        let eyeNames = store.isRussian ? eyeStylesRu : eyeStylesEn
        let mouthNames = store.isRussian ? mouthStylesRu : mouthStylesEn
        let accNames = store.isRussian ? accessoriesRu : accessoriesEn
        let level = store.progress?.level ?? 1
        let rebirths = store.progress?.rebirths ?? 0

        NavigationStack {
            VStack(spacing: 0) {
                VStack(spacing: 6) {
                    AvatarViewSwift(draft: draft, size: 112)
                    Text(store.localizedTitle(draft.titleId))
                        .font(.caption.weight(.medium))
                        .foregroundColor(palette.textSecondary)
                }
                .padding(.vertical, 12)
                .frame(maxWidth: .infinity)
                .background(palette.background)

                ScrollView {
                    VStack(spacing: 12) {
                        collapsibleGroup("gender", store.t("Gender", "Пол"), draft.gender == "female" ? store.t("Female", "Женский") : store.t("Male", "Мужской"), palette) {
                            HStack(spacing: 8) {
                                chipButton(store.t("Male", "Мужской"), selected: draft.gender == "male", palette: palette) { draft.gender = "male" }
                                chipButton(store.t("Female", "Женский"), selected: draft.gender == "female", palette: palette) { draft.gender = "female" }
                            }
                        }

                        collapsibleGroup("skin", store.t("Skin", "Кожа"), "\(skinPalette.count)", palette) {
                            colorRow(skinPalette, selected: draft.skinColor, palette: palette) { draft.skinColor = $0 }
                        }

                        collapsibleGroup("hair_color", store.t("Hair color", "Цвет волос"), store.t("Presets + custom", "Палитра + свой"), palette) {
                            VStack(alignment: .leading, spacing: 8) {
                                colorRow(hairPalette, selected: draft.hairColor, palette: palette) { draft.hairColor = $0 }
                                ColorPicker(store.t("Custom color", "Свой цвет"), selection: Binding(
                                    get: { swiftColorFromArgb(draft.hairColor) },
                                    set: { draft.hairColor = argbFromSwiftColor($0, fallback: draft.hairColor) }
                                ))
                                .foregroundColor(palette.onSurface)
                            }
                        }

                        collapsibleGroup("hair_style", store.t("Hair style", "Причёска"), "\(hairNames[safe: Int(draft.hairStyle)] ?? hairNames[0]) · \(hairNames.count)", palette) {
                            gridOptions(hairNames, selected: Int(draft.hairStyle), palette: palette) { draft.hairStyle = Int32($0) }
                        }

                        collapsibleGroup("outfit_type", store.t("Outfit type", "Тип одежды"), "\(store.localizedOutfitType(draft.outfitType)) · \(outfitTypes.count)", palette) {
                            gridOptions(outfitTypes.map { store.localizedOutfitType($0) }, selected: outfitTypes.firstIndex(of: draft.outfitType) ?? 0, palette: palette) {
                                draft.outfitType = outfitTypes[$0]
                            }
                        }

                        collapsibleGroup("outfit_color", store.t("Outfit color", "Цвет одежды"), store.t("Presets + custom", "Палитра + свой"), palette) {
                            VStack(alignment: .leading, spacing: 8) {
                                colorRow(outfitPalette, selected: draft.outfitColor, palette: palette) { draft.outfitColor = $0 }
                                ColorPicker(store.t("Custom color", "Свой цвет"), selection: Binding(
                                    get: { swiftColorFromArgb(draft.outfitColor) },
                                    set: { draft.outfitColor = argbFromSwiftColor($0, fallback: draft.outfitColor) }
                                ))
                                .foregroundColor(palette.onSurface)
                            }
                        }

                        collapsibleGroup("eyes", store.t("Eyes", "Глаза"), "\(eyeNames[safe: Int(draft.eyeStyle)] ?? eyeNames[0]) · \(eyeNames.count)", palette) {
                            gridOptions(eyeNames, selected: Int(draft.eyeStyle), palette: palette) { draft.eyeStyle = Int32($0) }
                        }

                        collapsibleGroup("mouth", store.t("Mouth", "Рот"), "\(mouthNames[safe: Int(draft.mouthStyle)] ?? mouthNames[0]) · \(mouthNames.count)", palette) {
                            gridOptions(mouthNames, selected: Int(draft.mouthStyle), palette: palette) { draft.mouthStyle = Int32($0) }
                        }

                        collapsibleGroup("accessory", store.t("Accessory", "Аксессуар"), "\(accNames[safe: Int(draft.accessory)] ?? accNames[0]) · \(accNames.count)", palette) {
                            gridOptions(accNames, selected: Int(draft.accessory), palette: palette) { draft.accessory = Int32($0) }
                        }

                        collapsibleGroup("frame_shape", store.t("Frame shape", "Форма рамки"), draft.frameShape, palette) {
                            gridOptions(frameShapes, selected: frameShapes.firstIndex(of: draft.frameShape) ?? 0, palette: palette) { draft.frameShape = frameShapes[$0] }
                        }

                        collapsibleGroup("frame_style", store.t("Frame style", "Стиль рамки"), draft.frameStyle, palette) {
                            gridOptions(frameStyles, selected: frameStyles.firstIndex(of: draft.frameStyle) ?? 0, palette: palette) { draft.frameStyle = frameStyles[$0] }
                        }

                        collapsibleGroup("glow", store.t("Glow color", "Цвет свечения"), draft.glowColor, palette) {
                            gridOptions(glowColors, selected: glowColors.firstIndex(of: draft.glowColor) ?? 0, palette: palette) { draft.glowColor = glowColors[$0] }
                        }

                        collapsibleGroup("titles", store.t("Title", "Титул"), store.localizedTitle(draft.titleId), palette) {
                            VStack(spacing: 8) {
                                ForEach(titleIds, id: \.self) { id in
                                    let unlocked = GameRules.shared.avatarTitleUnlocked(titleId: id, level: level, rebirths: rebirths)
                                    Button {
                                        if unlocked { draft.titleId = id }
                                    } label: {
                                        HStack {
                                            Text(store.localizedTitle(id))
                                                .foregroundColor(unlocked ? palette.onSurface : palette.textTertiary)
                                            Spacer()
                                            if draft.titleId == id {
                                                Image(systemName: "checkmark").foregroundColor(palette.primary)
                                            } else if !unlocked {
                                                Image(systemName: "lock").foregroundColor(palette.textTertiary)
                                            }
                                        }
                                        .padding(10)
                                        .background(draft.titleId == id ? palette.primary.opacity(0.14) : palette.surfaceVariant)
                                        .clipShape(RoundedRectangle(cornerRadius: 10))
                                    }
                                    .disabled(!unlocked)
                                }
                            }
                        }
                    }
                    .padding(16)
                }
            }
            .background(palette.background)
            .navigationTitle(store.t("Edit character", "Редактировать персонажа"))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(store.t("Cancel", "Отмена")) { dismiss() }
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button(store.t("Save", "Сохранить")) {
                        store.saveAppearance(draft)
                        dismiss()
                    }
                }
            }
        }
    }

    private func collapsibleGroup<Content: View>(
        _ key: String,
        _ title: String,
        _ summary: String,
        _ palette: AppThemePalette,
        @ViewBuilder content: () -> Content
    ) -> some View {
        let isCollapsed = collapsedKeys.contains(key)
        return VStack(alignment: .leading, spacing: 10) {
            Button {
                withAnimation(.easeInOut(duration: 0.2)) {
                    if isCollapsed { collapsedKeys.remove(key) } else { collapsedKeys.insert(key) }
                    Self.saveCollapsed(collapsedKeys)
                }
            } label: {
                HStack {
                    Text(title)
                        .font(.subheadline.weight(.semibold))
                        .foregroundColor(palette.onSurface)
                    Spacer()
                    Text(summary)
                        .font(.caption)
                        .foregroundColor(palette.textSecondary)
                        .lineLimit(1)
                    Image(systemName: "chevron.down")
                        .font(.caption.weight(.semibold))
                        .foregroundColor(palette.textSecondary)
                        .rotationEffect(.degrees(isCollapsed ? -90 : 0))
                }
                .padding(.vertical, 4)
            }
            .buttonStyle(.plain)

            if !isCollapsed {
                content()
            }
        }
        .padding(14)
        .background(palette.surface)
        .clipShape(RoundedRectangle(cornerRadius: 14))
    }

    private func colorRow(_ items: [Int64], selected: Int64, palette: AppThemePalette, onPick: @escaping (Int64) -> Void) -> some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 10) {
                ForEach(items, id: \.self) { argb in
                    Button { onPick(argb) } label: {
                        Circle()
                            .fill(swiftColorFromArgb(argb))
                            .frame(width: 32, height: 32)
                            .overlay(
                                Circle()
                                    .stroke(selected == argb ? palette.primary : palette.outline.opacity(0.5), lineWidth: selected == argb ? 3 : 1)
                            )
                    }
                }
            }
        }
    }

    private func chipButton(_ label: String, selected: Bool, palette: AppThemePalette, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Text(label)
                .font(.caption.weight(.medium))
                .foregroundColor(selected ? palette.onPrimary : palette.onSurface)
                .padding(.horizontal, 12)
                .padding(.vertical, 8)
                .background(selected ? palette.primary : palette.surfaceVariant)
                .clipShape(RoundedRectangle(cornerRadius: 10))
        }
    }

    private func gridOptions(_ labels: [String], selected: Int, palette: AppThemePalette, onPick: @escaping (Int) -> Void) -> some View {
        let cols = [GridItem(.adaptive(minimum: 84), spacing: 8)]
        return LazyVGrid(columns: cols, spacing: 8) {
            ForEach(Array(labels.enumerated()), id: \.offset) { idx, label in
                chipButton(label, selected: idx == selected, palette: palette) { onPick(idx) }
            }
        }
    }

    private static let prefsKey = "app11_ios_avatar_collapsed"
    private static func loadCollapsed() -> Set<String> {
        Set(UserDefaults.standard.stringArray(forKey: prefsKey) ?? [])
    }
    private static func saveCollapsed(_ keys: Set<String>) {
        UserDefaults.standard.set(Array(keys), forKey: prefsKey)
    }
}

private extension Array {
    subscript(safe index: Int) -> Element? {
        indices.contains(index) ? self[index] : nil
    }
}
