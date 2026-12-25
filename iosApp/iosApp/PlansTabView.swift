import SwiftUI
import Shared

struct PlansTabView: View {
    @ObservedObject var store: App11Store
    let palette: AppThemePalette

    enum SectionKind: String, CaseIterable {
        case dailies
        case challenge
        case boards
        case sevenWhys
    }

    @State private var selectedSection: SectionKind = .dailies
    @State private var showVault = false
    @State private var editingTask: DailyTask? = nil
    @State private var showAddTask = false

    // New challenge fields
    @State private var challengeTitle = ""
    @State private var challengeBranch = "SPORT"
    @State private var challengeDays = 30
    @State private var confirmAbandonChallenge = false

    // Boards / Albums
    @State private var newAlbumTitle = ""
    @State private var selectedAlbum: Album? = nil
    @State private var newCardText = ""
    @State private var editingCard: AlbumCard? = nil
    @State private var linkSourceCardId: Int64? = nil

    private let branchOptions = ["SPORT", "STUDY", "HOBBY", "BOOKS"]
    private let linkColors: [Int64] = [0xFF888888, 0xFF3B82F6, 0xFF22C55E, 0xFFF59E0B, 0xFFEF4444, 0xFFA855F7]

    var body: some View {
        NavigationStack {
            VStack(spacing: 12) {
                Picker("", selection: $selectedSection) {
                    Text(store.t("Dailies", "Дейлики")).tag(SectionKind.dailies)
                    Text(store.t("Challenge", "Челлендж")).tag(SectionKind.challenge)
                    Text(store.t("Boards", "Доски")).tag(SectionKind.boards)
                    if store.module7Enabled {
                        Text(store.t("7 whys", "7 почему")).tag(SectionKind.sevenWhys)
                    }
                }
                .pickerStyle(.segmented)
                .padding(.horizontal, 16)
                .padding(.top, 8)

                if selectedSection == .sevenWhys {
                    SevenWhyView(store: store, palette: palette)
                        .padding(.horizontal, 16)
                } else if !store.module11Enabled {
                    ScrollView {
                        ModuleDisabledCard(store: store, palette: palette)
                    }
                } else {
                    switch selectedSection {
                    case .dailies:
                        dailiesContent
                    case .challenge:
                        challengeContent
                    case .boards:
                        boardsContent
                    case .sevenWhys:
                        EmptyView()
                    }
                }
            }
            .background(palette.background)
            .navigationTitle(store.t("Plans", "Планы"))
            .toolbar {
                if store.module11Enabled && selectedSection == .dailies {
                    ToolbarItem(placement: .primaryAction) {
                        Button {
                            showAddTask = true
                        } label: {
                            Image(systemName: "plus")
                        }
                    }
                }
            }
            .sheet(isPresented: $showAddTask) {
                TaskEditorSheet(store: store, palette: palette, existing: nil)
            }
            .sheet(isPresented: Binding(
                get: { editingTask != nil },
                set: { if !$0 { editingTask = nil } }
            )) {
                if let task = editingTask {
                    TaskEditorSheet(store: store, palette: palette, existing: task)
                }
            }
            .sheet(isPresented: Binding(
                get: { editingCard != nil },
                set: { if !$0 { editingCard = nil } }
            )) {
                if let card = editingCard {
                    CardEditorSheet(store: store, palette: palette, card: card)
                }
            }
            .alert(store.t("Abandon challenge?", "Отменить испытание?"), isPresented: $confirmAbandonChallenge) {
                Button(store.t("Cancel", "Отмена"), role: .cancel) {}
                Button(store.t("Abandon", "Отменить"), role: .destructive) {
                    store.abandonChallenge()
                }
            } message: {
                Text(store.t("Current challenge progress will be removed.", "Прогресс текущего испытания будет удалён."))
            }
            .onChange(of: store.module7Enabled) { enabled in
                if !enabled && selectedSection == .sevenWhys {
                    selectedSection = .dailies
                }
            }
        }
    }

    // MARK: - Dailies & Daily Vault
    private var dailiesContent: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 14) {
                Button {
                    showAddTask = true
                } label: {
                    Label(store.t("Add daily task", "Добавить дейлик"), systemImage: "plus.circle")
                        .frame(maxWidth: .infinity)
                }
                .buttonStyle(.borderedProminent)
                .tint(palette.primary)

                VStack(alignment: .leading, spacing: 8) {
                    Text(store.t("Tasks (\(store.todayTasks.count))", "Задачи (\(store.todayTasks.count))"))
                        .font(.subheadline.weight(.semibold))
                        .foregroundColor(palette.onSurface)

                    if store.todayTasks.isEmpty {
                        Text(store.t("No daily tasks yet.", "Пока нет дейликов."))
                            .font(.caption)
                            .foregroundColor(palette.textSecondary)
                    } else {
                        ForEach(store.todayTasks, id: \.id) { task in
                            HStack(spacing: 10) {
                                Button {
                                    store.completeTask(task)
                                } label: {
                                    Image(systemName: task.isDone ? "checkmark.circle.fill" : "circle")
                                        .foregroundColor(task.isDone ? palette.primary : palette.outline)
                                }
                                .buttonStyle(.plain)
                                .disabled(task.isDone)

                                VStack(alignment: .leading, spacing: 2) {
                                    Text(task.title)
                                        .font(.subheadline.weight(.medium))
                                        .foregroundColor(palette.onSurface)
                                    Text("\(store.localizedTaskType(task.type.name)) · \(store.localizedBranch(task.branch.name)) · \(task.minutes) \(store.t("min", "мин"))")
                                        .font(.caption)
                                        .foregroundColor(palette.textSecondary)
                                }

                                Spacer()

                                if !task.isDone {
                                    Button {
                                        editingTask = task
                                    } label: {
                                        Image(systemName: "pencil")
                                            .foregroundColor(palette.textSecondary)
                                    }
                                    .buttonStyle(.plain)
                                }

                                Button {
                                    store.deleteTask(task)
                                } label: {
                                    Image(systemName: "trash")
                                        .foregroundColor(palette.textTertiary)
                                }
                                .buttonStyle(.plain)
                            }
                            .padding(10)
                            .background(palette.surfaceVariant)
                            .clipShape(RoundedRectangle(cornerRadius: 10))
                        }
                    }
                }
                .padding(14)
                .background(palette.surface)
                .clipShape(RoundedRectangle(cornerRadius: 16))

                // Daily vault (unfinished task archive)
                VStack(alignment: .leading, spacing: 10) {
                    Button {
                        withAnimation { showVault.toggle() }
                    } label: {
                        HStack {
                            Text(store.t("Daily vault (\(store.unfinishedTasks.count))", "Архив невыполненных (\(store.unfinishedTasks.count))"))
                                .font(.subheadline.weight(.semibold))
                                .foregroundColor(palette.onSurface)
                            Spacer()
                            Image(systemName: showVault ? "chevron.up" : "chevron.down")
                                .font(.caption)
                                .foregroundColor(palette.textSecondary)
                        }
                    }
                    .buttonStyle(.plain)

                    if showVault {
                        if store.unfinishedTasks.isEmpty {
                            Text(store.t("Vault is empty.", "Архив пуст."))
                                .font(.caption)
                                .foregroundColor(palette.textSecondary)
                        } else {
                            ForEach(store.unfinishedTasks, id: \.id) { u in
                                HStack(spacing: 10) {
                                    VStack(alignment: .leading, spacing: 2) {
                                        Text(u.title)
                                            .font(.subheadline)
                                            .foregroundColor(palette.onSurface)
                                        Text("\(u.missedDate) · \(store.localizedBranch(u.branch.name))")
                                            .font(.caption)
                                            .foregroundColor(palette.textSecondary)
                                    }
                                    Spacer()
                                    Button {
                                        store.restoreUnfinished(u)
                                    } label: {
                                        Image(systemName: "arrow.uturn.left.circle")
                                            .foregroundColor(palette.primary)
                                    }
                                    .buttonStyle(.plain)
                                    Button {
                                        store.deleteUnfinished(u)
                                    } label: {
                                        Image(systemName: "trash")
                                            .foregroundColor(palette.textTertiary)
                                    }
                                    .buttonStyle(.plain)
                                }
                                .padding(10)
                                .background(palette.surfaceVariant)
                                .clipShape(RoundedRectangle(cornerRadius: 10))
                            }
                            Button(role: .destructive) {
                                store.clearUnfinished()
                            } label: {
                                Text(store.t("Clear vault", "Очистить архив"))
                                    .font(.caption.weight(.semibold))
                            }
                        }
                    }
                }
                .padding(14)
                .background(palette.surface)
                .clipShape(RoundedRectangle(cornerRadius: 16))
            }
            .padding(16)
        }
    }

    // MARK: - Challenge
    private var challengeContent: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 14) {
                if let challenge = store.activeChallenge {
                    let frac = min(1.0, max(0.0, Double(challenge.daysDone) / Double(max(1, challenge.durationDays))))
                    let checkedToday = challenge.lastCheckDate == store.todayStr
                    VStack(alignment: .leading, spacing: 10) {
                        Text(challenge.title)
                            .font(.headline)
                            .foregroundColor(palette.onSurface)
                        Text("\(store.localizedBranch(challenge.branch.name)) · \(challenge.daysDone) / \(challenge.durationDays) \(store.t("days", "дней"))")
                            .font(.caption)
                            .foregroundColor(palette.textSecondary)
                        ProgressView(value: frac).tint(palette.primary)
                        HStack {
                            Button(checkedToday ? store.t("Checked in today", "Отмечено сегодня") : store.t("Check in", "Отметить день")) {
                                store.checkInChallenge()
                            }
                            .buttonStyle(.borderedProminent)
                            .tint(palette.primary)
                            .disabled(checkedToday)

                            Spacer()

                            Button(store.t("Abandon", "Отменить"), role: .destructive) {
                                confirmAbandonChallenge = true
                            }
                            .buttonStyle(.bordered)
                        }
                    }
                    .padding(16)
                    .background(palette.surface)
                    .clipShape(RoundedRectangle(cornerRadius: 16))
                } else {
                    let minDays = Int(GameRules.shared.CHALLENGE_MIN_DAYS)
                    VStack(alignment: .leading, spacing: 12) {
                        Text(store.t("Start a 30+ day challenge", "Начать испытание на 30+ дней"))
                            .font(.headline)
                            .foregroundColor(palette.onSurface)
                        TextField(store.t("Challenge title", "Название испытания"), text: $challengeTitle)
                            .textFieldStyle(.plain)
                            .padding(10)
                            .background(palette.surfaceVariant)
                            .foregroundColor(palette.onSurface)
                            .clipShape(RoundedRectangle(cornerRadius: 10))
                        Picker(store.t("Branch", "Ветвь"), selection: $challengeBranch) {
                            ForEach(branchOptions, id: \.self) { b in
                                Text(store.localizedBranch(b)).tag(b)
                            }
                        }
                        .pickerStyle(.segmented)
                        Stepper(value: $challengeDays, in: minDays...365) {
                            Text("\(store.t("Duration", "Длительность")): \(challengeDays) \(store.t("days", "дней"))")
                        }
                        Button {
                            let ok = store.createChallenge(
                                title: challengeTitle,
                                branchName: challengeBranch,
                                days: Int32(challengeDays)
                            )
                            if ok {
                                challengeTitle = ""
                                challengeDays = minDays
                            }
                        } label: {
                            Text(store.t("Create challenge", "Создать испытание"))
                                .frame(maxWidth: .infinity)
                        }
                        .buttonStyle(.borderedProminent)
                        .tint(palette.primary)
                        .disabled(challengeTitle.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty)
                    }
                    .padding(16)
                    .background(palette.surface)
                    .clipShape(RoundedRectangle(cornerRadius: 16))
                }
            }
            .padding(16)
        }
    }

    // MARK: - Boards / Canvas
    private var boardsContent: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 14) {
                if let album = selectedAlbum {
                    boardCanvasView(album)
                } else {
                    VStack(alignment: .leading, spacing: 10) {
                        HStack(spacing: 8) {
                            TextField(store.t("New board title", "Название доски"), text: $newAlbumTitle)
                                .textFieldStyle(.plain)
                                .padding(10)
                                .background(palette.surfaceVariant)
                                .foregroundColor(palette.onSurface)
                                .clipShape(RoundedRectangle(cornerRadius: 10))
                            Button(store.t("Add", "Создать")) {
                                store.createAlbum(title: newAlbumTitle)
                                newAlbumTitle = ""
                            }
                            .buttonStyle(.borderedProminent)
                            .tint(palette.primary)
                            .disabled(newAlbumTitle.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty)
                        }

                        if store.albums.isEmpty {
                            Text(store.t("No boards yet. Create one to map ideas and links.", "Пока нет досок. Создайте доску для карточек и связей."))
                                .font(.caption)
                                .foregroundColor(palette.textSecondary)
                        } else {
                            ForEach(store.albums, id: \.id) { album in
                                HStack {
                                    Button {
                                        selectedAlbum = album
                                        store.loadBoard(albumId: album.id)
                                        linkSourceCardId = nil
                                    } label: {
                                        HStack {
                                            Image(systemName: "square.grid.2x2")
                                                .foregroundColor(palette.primary)
                                            Text(album.title)
                                                .font(.subheadline.weight(.medium))
                                                .foregroundColor(palette.onSurface)
                                            Spacer()
                                            Image(systemName: "chevron.right")
                                                .font(.caption)
                                                .foregroundColor(palette.textTertiary)
                                        }
                                    }
                                    .buttonStyle(.plain)

                                    Button {
                                        store.deleteAlbum(album)
                                    } label: {
                                        Image(systemName: "trash")
                                            .foregroundColor(palette.textTertiary)
                                    }
                                    .buttonStyle(.plain)
                                }
                                .padding(12)
                                .background(palette.surfaceVariant)
                                .clipShape(RoundedRectangle(cornerRadius: 12))
                            }
                        }
                    }
                    .padding(14)
                    .background(palette.surface)
                    .clipShape(RoundedRectangle(cornerRadius: 16))
                }
            }
            .padding(16)
        }
    }

    private func boardCanvasView(_ album: Album) -> some View {
        let cards = store.boardCards
        let links = store.boardLinks

        return VStack(alignment: .leading, spacing: 12) {
            HStack {
                Button {
                    selectedAlbum = nil
                    linkSourceCardId = nil
                } label: {
                    Label(store.t("Boards", "Доски"), systemImage: "chevron.left")
                }
                Spacer()
                Text(album.title)
                    .font(.headline)
                    .foregroundColor(palette.onSurface)
            }

            HStack(spacing: 8) {
                TextField(store.t("New card text", "Текст карточки"), text: $newCardText)
                    .textFieldStyle(.plain)
                    .padding(10)
                    .background(palette.surfaceVariant)
                    .foregroundColor(palette.onSurface)
                    .clipShape(RoundedRectangle(cornerRadius: 10))
                Button(store.t("Add", "Добавить")) {
                    let offset = Float((cards.count % 5) * 28)
                    store.addAlbumCard(albumId: album.id, text: newCardText, x: 70 + offset, y: 70 + offset)
                    newCardText = ""
                }
                .buttonStyle(.borderedProminent)
                .tint(palette.primary)
                .disabled(newCardText.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty)
            }

            if let sourceId = linkSourceCardId {
                HStack {
                    Text(store.t("Tap another card to link from #\(sourceId)", "Нажмите другую карточку для связи от #\(sourceId)"))
                        .font(.caption)
                        .foregroundColor(palette.primary)
                    Spacer()
                    Button(store.t("Cancel", "Отмена")) {
                        linkSourceCardId = nil
                    }
                    .font(.caption)
                }
            }

            // Interactive 2D canvas
            ZStack(alignment: .topLeading) {
                RoundedRectangle(cornerRadius: 14)
                    .fill(palette.surface)
                    .overlay(RoundedRectangle(cornerRadius: 14).stroke(palette.outline.opacity(0.4), lineWidth: 1))

                Canvas { ctx, _ in
                    for link in links {
                        guard let from = cards.first(where: { $0.id == link.fromId }),
                              let to = cards.first(where: { $0.id == link.toId }) else { continue }
                        var path = Path()
                        path.move(to: CGPoint(x: CGFloat(from.x), y: CGFloat(from.y)))
                        path.addLine(to: CGPoint(x: CGFloat(to.x), y: CGFloat(to.y)))
                        ctx.stroke(path, with: .color(swiftColorFromArgb(link.color)), lineWidth: 2.5)
                    }
                }

                ForEach(cards, id: \.id) { card in
                    BoardCardChip(
                        card: card,
                        isSelectedForLink: linkSourceCardId == card.id,
                        palette: palette,
                        onTap: {
                            if let src = linkSourceCardId {
                                if src != card.id {
                                    store.addCardLink(albumId: album.id, fromId: src, toId: card.id)
                                }
                                linkSourceCardId = nil
                            } else {
                                editingCard = card
                            }
                        },
                        onStartLink: {
                            linkSourceCardId = card.id
                        },
                        onMove: { newX, newY in
                            store.moveAlbumCard(albumId: album.id, id: card.id, x: newX, y: newY)
                        },
                        onDelete: {
                            store.deleteAlbumCard(card)
                        }
                    )
                }
            }
            .frame(height: 360)
            .clipped()

            if !links.isEmpty {
                VStack(alignment: .leading, spacing: 6) {
                    Text(store.t("Links (\(links.count))", "Связи (\(links.count))"))
                        .font(.caption.weight(.semibold))
                        .foregroundColor(palette.textSecondary)
                    ForEach(links, id: \.id) { link in
                        let a = cards.first(where: { $0.id == link.fromId })?.text ?? "#\(link.fromId)"
                        let b = cards.first(where: { $0.id == link.toId })?.text ?? "#\(link.toId)"
                        HStack {
                            Circle()
                                .fill(swiftColorFromArgb(link.color))
                                .frame(width: 12, height: 12)
                            Text("\(a) — \(b)")
                                .font(.caption)
                                .foregroundColor(palette.onSurface)
                                .lineLimit(1)
                            Spacer()
                            Button(store.t("Color", "Цвет")) {
                                let idx = linkColors.firstIndex(of: link.color) ?? -1
                                let next = linkColors[(idx + 1) % linkColors.count]
                                store.setCardLinkColor(albumId: album.id, id: link.id, color: next)
                            }
                            .font(.caption2)
                            Button {
                                store.deleteCardLink(link)
                            } label: {
                                Image(systemName: "trash").font(.caption2).foregroundColor(palette.textTertiary)
                            }
                            .buttonStyle(.plain)
                        }
                    }
                }
                .padding(12)
                .background(palette.surface)
                .clipShape(RoundedRectangle(cornerRadius: 12))
            }
        }
    }
}

private struct BoardCardChip: View {
    let card: AlbumCard
    let isSelectedForLink: Bool
    let palette: AppThemePalette
    let onTap: () -> Void
    let onStartLink: () -> Void
    let onMove: (Float, Float) -> Void
    let onDelete: () -> Void

    @State private var dragOffset: CGSize = .zero

    var body: some View {
        VStack(alignment: .leading, spacing: 2) {
            Text(card.text)
                .font(.caption.weight(.semibold))
                .foregroundColor(palette.onSurface)
                .lineLimit(2)
            if !card.description_.isEmpty {
                Text(card.description_)
                    .font(.caption2)
                    .foregroundColor(palette.textSecondary)
                    .lineLimit(1)
            }
        }
        .padding(.horizontal, 10)
        .padding(.vertical, 6)
        .frame(maxWidth: 132, alignment: .leading)
        .background(palette.surfaceVariant)
        .clipShape(RoundedRectangle(cornerRadius: 10))
        .overlay(
            RoundedRectangle(cornerRadius: 10)
                .stroke(isSelectedForLink ? palette.primary : palette.outline, lineWidth: isSelectedForLink ? 2 : 1)
        )
        .position(
            x: max(48, min(320, CGFloat(card.x) + dragOffset.width)),
            y: max(28, min(332, CGFloat(card.y) + dragOffset.height))
        )
        .gesture(
            DragGesture()
                .onChanged { value in
                    dragOffset = value.translation
                }
                .onEnded { value in
                    let nx = Float(max(48, min(320, CGFloat(card.x) + value.translation.width)))
                    let ny = Float(max(28, min(332, CGFloat(card.y) + value.translation.height)))
                    dragOffset = .zero
                    onMove(nx, ny)
                }
        )
        .onTapGesture(perform: onTap)
        .contextMenu {
            Button(action: onStartLink) {
                Label("Link", systemImage: "link")
            }
            Button(role: .destructive, action: onDelete) {
                Label("Delete", systemImage: "trash")
            }
        }
    }
}

private struct TaskEditorSheet: View {
    @ObservedObject var store: App11Store
    let palette: AppThemePalette
    let existing: DailyTask?
    @Environment(\.dismiss) private var dismiss

    @State private var title: String
    @State private var note: String
    @State private var typeName: String
    @State private var branchName: String
    @State private var difficulty: Int
    @State private var minutes: Int

    init(store: App11Store, palette: AppThemePalette, existing: DailyTask?) {
        self.store = store
        self.palette = palette
        self.existing = existing
        _title = State(initialValue: existing?.title ?? "")
        _note = State(initialValue: existing?.note ?? "")
        _typeName = State(initialValue: existing?.type.name ?? "EASY")
        _branchName = State(initialValue: existing?.branch.name ?? "SPORT")
        _difficulty = State(initialValue: Int(existing?.difficulty ?? 3))
        _minutes = State(initialValue: Int(existing?.minutes ?? 10))
    }

    var body: some View {
        NavigationStack {
            Form {
                TextField(store.t("Title", "Название"), text: $title)
                TextField(store.t("Note (optional)", "Заметка (необязательно)"), text: $note)
                Picker(store.t("Difficulty group", "Тип"), selection: $typeName) {
                    Text(store.t("Easy", "Лёгкий")).tag("EASY")
                    Text(store.t("Medium", "Средний")).tag("MEDIUM")
                    Text(store.t("Hard", "Сложный")).tag("HARD")
                }
                Picker(store.t("Branch", "Ветвь"), selection: $branchName) {
                    ForEach(["SPORT", "STUDY", "HOBBY", "BOOKS"], id: \.self) { b in
                        Text(store.localizedBranch(b)).tag(b)
                    }
                }
                Stepper(value: $difficulty, in: 1...10) {
                    Text("\(store.t("Difficulty", "Сложность")): \(difficulty)/10")
                }
                Stepper(value: $minutes, in: 5...240, step: 5) {
                    Text("\(store.t("Time", "Время")): \(minutes) \(store.t("min", "мин"))")
                }
            }
            .navigationTitle(existing == nil ? store.t("New task", "Новая задача") : store.t("Edit task", "Редактировать"))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(store.t("Cancel", "Отмена")) { dismiss() }
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button(store.t("Save", "Сохранить")) {
                        if let t = existing {
                            store.updateTask(
                                t,
                                title: title,
                                note: note,
                                typeName: typeName,
                                branchName: branchName,
                                difficulty: Int32(difficulty),
                                minutes: Int32(minutes)
                            )
                        } else {
                            store.addTask(
                                title: title,
                                note: note,
                                typeName: typeName,
                                branchName: branchName,
                                difficulty: Int32(difficulty),
                                minutes: Int32(minutes)
                            )
                        }
                        dismiss()
                    }
                    .disabled(title.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty)
                }
            }
        }
    }
}

private struct CardEditorSheet: View {
    @ObservedObject var store: App11Store
    let palette: AppThemePalette
    let card: AlbumCard
    @Environment(\.dismiss) private var dismiss

    @State private var text: String
    @State private var desc: String

    init(store: App11Store, palette: AppThemePalette, card: AlbumCard) {
        self.store = store
        self.palette = palette
        self.card = card
        _text = State(initialValue: card.text)
        _desc = State(initialValue: card.description_)
    }

    var body: some View {
        NavigationStack {
            Form {
                TextField(store.t("Card title", "Заголовок"), text: $text)
                TextField(store.t("Description", "Описание"), text: $desc, axis: .vertical)
                    .lineLimit(3...8)
            }
            .navigationTitle(store.t("Edit card", "Карточка"))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(store.t("Cancel", "Отмена")) { dismiss() }
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button(store.t("Save", "Сохранить")) {
                        store.saveAlbumCard(card, text: text, description: desc)
                        dismiss()
                    }
                }
            }
        }
    }
}
