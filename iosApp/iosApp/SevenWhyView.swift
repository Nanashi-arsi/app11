import SwiftUI
import Shared

struct SevenWhyView: View {
    @ObservedObject var store: App11Store
    let palette: AppThemePalette

    @State private var newQuestion = ""
    @State private var activeSession: SevenWhySession? = nil
    @State private var draftAnswers: [String] = Array(repeating: "", count: 7)
    @State private var draftConclusion = ""
    @State private var currentStep = 0
    @State private var sessionToDelete: SevenWhySession? = nil
    @State private var errorText: String? = nil

    var body: some View {
        ScrollView {
            if !store.module7Enabled {
                VStack(spacing: 12) {
                    Text(store.t("Module 7 is disabled", "Модуль 7 выключен"))
                        .font(.headline)
                        .foregroundColor(palette.onSurface)
                    Text(store.t("Enable 7 whys to start a reflection session.", "Включите «7 почему», чтобы начать сессию разбора."))
                        .font(.subheadline)
                        .foregroundColor(palette.textSecondary)
                        .multilineTextAlignment(.center)
                    Button(store.t("Enable module 7", "Включить модуль 7")) {
                        store.setModuleEnabled(7, enabled: true)
                    }
                    .buttonStyle(.borderedProminent)
                    .tint(palette.primary)
                }
                .padding(24)
                .frame(maxWidth: .infinity)
                .background(palette.surface)
                .clipShape(RoundedRectangle(cornerRadius: 16))
            } else if let session = activeSession {
                sessionEditor(session)
            } else {
                sessionList
            }
        }
        .alert(
            store.t("Delete session?", "Удалить сессию?"),
            isPresented: Binding(
                get: { sessionToDelete != nil },
                set: { if !$0 { sessionToDelete = nil } }
            )
        ) {
            Button(store.t("Cancel", "Отмена"), role: .cancel) {}
            Button(store.t("Delete", "Удалить"), role: .destructive) {
                if let s = sessionToDelete {
                    store.deleteSevenWhy(s.id)
                    if activeSession?.id == s.id {
                        activeSession = nil
                    }
                }
            }
        } message: {
            Text(sessionToDelete?.question ?? "")
        }
    }

    private var sessionList: some View {
        VStack(alignment: .leading, spacing: 14) {
            // New reflection form
            VStack(alignment: .leading, spacing: 10) {
                Text(store.t("Start a 7 whys reflection", "Начать разбор «7 почему»"))
                    .font(.subheadline.weight(.semibold))
                    .foregroundColor(palette.onSurface)
                TextField(store.t("What happened or what bothers you?", "Что случилось или что вас беспокоит?"), text: $newQuestion)
                    .textFieldStyle(.plain)
                    .padding(12)
                    .background(palette.surfaceVariant)
                    .foregroundColor(palette.onSurface)
                    .clipShape(RoundedRectangle(cornerRadius: 10))
                Button {
                    guard let created = store.startSevenWhy(question: newQuestion) else { return }
                    newQuestion = ""
                    openSession(created)
                } label: {
                    Label(store.t("Start session", "Начать сессию"), systemImage: "plus.circle")
                        .frame(maxWidth: .infinity)
                }
                .buttonStyle(.borderedProminent)
                .tint(palette.primary)
                .disabled(newQuestion.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty)
            }
            .padding(14)
            .background(palette.surface)
            .clipShape(RoundedRectangle(cornerRadius: 16))

            // Saved sessions
            VStack(alignment: .leading, spacing: 10) {
                Text(store.t("Saved sessions (\(store.sevenWhySessions.count))", "Сохранённые сессии (\(store.sevenWhySessions.count))"))
                    .font(.subheadline.weight(.semibold))
                    .foregroundColor(palette.onSurface)

                if store.sevenWhySessions.isEmpty {
                    Text(store.t("No reflection sessions yet.", "Пока нет сохранённых сессий."))
                        .font(.caption)
                        .foregroundColor(palette.textSecondary)
                } else {
                    ForEach(store.sevenWhySessions, id: \.id) { s in
                        let filledCount = s.answers.filter { !$0.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty }.count
                        let isComplete = s.conclusion != nil && filledCount == 7
                        HStack(spacing: 10) {
                            Button {
                                openSession(s)
                            } label: {
                                VStack(alignment: .leading, spacing: 4) {
                                    Text(s.question)
                                        .font(.subheadline.weight(.medium))
                                        .foregroundColor(palette.onSurface)
                                        .multilineTextAlignment(.leading)
                                    Text(
                                        isComplete
                                            ? store.t("Completed · 7/7", "Завершено · 7/7")
                                            : store.t("Draft · \(filledCount)/7 answers", "Черновик · \(filledCount)/7 ответов")
                                    )
                                    .font(.caption)
                                    .foregroundColor(isComplete ? palette.primary : palette.textSecondary)
                                }
                                .frame(maxWidth: .infinity, alignment: .leading)
                            }
                            .buttonStyle(.plain)

                            Button {
                                sessionToDelete = s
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

    private func sessionEditor(_ session: SevenWhySession) -> some View {
        let allFilled = draftAnswers.count == 7 && draftAnswers.allSatisfy {
            !$0.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty
        }

        return VStack(alignment: .leading, spacing: 14) {
            HStack {
                Button {
                    saveCurrentStep(session)
                    activeSession = nil
                } label: {
                    Label(store.t("Sessions", "Сессии"), systemImage: "chevron.left")
                        .font(.subheadline.weight(.medium))
                }
                Spacer()
                Text("\(min(currentStep + 1, 7)) / 7")
                    .font(.caption.weight(.semibold))
                    .foregroundColor(palette.primary)
            }

            VStack(alignment: .leading, spacing: 6) {
                Text(store.t("Root question", "Исходный вопрос"))
                    .font(.caption)
                    .foregroundColor(palette.textSecondary)
                Text(session.question)
                    .font(.headline)
                    .foregroundColor(palette.onSurface)
            }
            .padding(14)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(palette.surface)
            .clipShape(RoundedRectangle(cornerRadius: 14))

            // Step selector chips
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 8) {
                    ForEach(0..<7, id: \.self) { idx in
                        let filled = !draftAnswers[idx].trimmingCharacters(in: .whitespacesAndNewlines).isEmpty
                        Button {
                            saveCurrentStep(session)
                            currentStep = idx
                        } label: {
                            Text("\(idx + 1)")
                                .font(.caption.weight(.semibold))
                                .frame(width: 32, height: 32)
                                .background(
                                    currentStep == idx
                                        ? palette.primary
                                        : (filled ? palette.primary.opacity(0.22) : palette.surfaceVariant)
                                )
                                .foregroundColor(currentStep == idx ? palette.onPrimary : palette.onSurface)
                                .clipShape(Circle())
                        }
                    }
                }
            }

            // Current step editor
            VStack(alignment: .leading, spacing: 8) {
                let promptText = currentStep == 0
                    ? store.t("Why did this happen? (Step 1)", "Почему это произошло? (Шаг 1)")
                    : store.t("Why? (Step \(currentStep + 1))", "Почему? (Шаг \(currentStep + 1))")
                Text(promptText)
                    .font(.subheadline.weight(.semibold))
                    .foregroundColor(palette.onSurface)

                if currentStep > 0 {
                    let prev = draftAnswers[currentStep - 1].trimmingCharacters(in: .whitespacesAndNewlines)
                    if !prev.isEmpty {
                        Text(prev)
                            .font(.caption)
                            .foregroundColor(palette.textSecondary)
                            .padding(8)
                            .frame(maxWidth: .infinity, alignment: .leading)
                            .background(palette.surfaceVariant)
                            .clipShape(RoundedRectangle(cornerRadius: 8))
                    }
                }

                TextEditor(text: Binding(
                    get: { draftAnswers[currentStep] },
                    set: { draftAnswers[currentStep] = $0 }
                ))
                .frame(minHeight: 88)
                .padding(6)
                .background(palette.surfaceVariant)
                .foregroundColor(palette.onSurface)
                .clipShape(RoundedRectangle(cornerRadius: 10))
                .scrollContentBackground(.hidden)

                HStack {
                    Button(store.t("Previous", "Назад")) {
                        saveCurrentStep(session)
                        currentStep = max(0, currentStep - 1)
                    }
                    .buttonStyle(.bordered)
                    .disabled(currentStep == 0)

                    Spacer()

                    Button(store.t("Save step", "Сохранить шаг")) {
                        saveCurrentStep(session)
                    }
                    .buttonStyle(.bordered)

                    if currentStep < 6 {
                        Button(store.t("Next", "Далее")) {
                            saveCurrentStep(session)
                            currentStep += 1
                        }
                        .buttonStyle(.borderedProminent)
                        .tint(palette.primary)
                    }
                }
            }
            .padding(14)
            .background(palette.surface)
            .clipShape(RoundedRectangle(cornerRadius: 14))

            // Conclusion & finish
            VStack(alignment: .leading, spacing: 8) {
                Text(store.t("Conclusion", "Вывод"))
                    .font(.subheadline.weight(.semibold))
                    .foregroundColor(palette.onSurface)
                TextField(store.t("Key insight or next action", "Главный вывод или следующий шаг"), text: $draftConclusion)
                    .textFieldStyle(.plain)
                    .padding(10)
                    .background(palette.surfaceVariant)
                    .foregroundColor(palette.onSurface)
                    .clipShape(RoundedRectangle(cornerRadius: 10))

                if let err = errorText {
                    Text(err)
                        .font(.caption)
                        .foregroundColor(palette.error)
                }

                Button {
                    finishSession(session)
                } label: {
                    Text(store.t("Complete reflection", "Завершить разбор"))
                        .frame(maxWidth: .infinity)
                }
                .buttonStyle(.borderedProminent)
                .tint(palette.primary)
                .disabled(!allFilled)
            }
            .padding(14)
            .background(palette.surface)
            .clipShape(RoundedRectangle(cornerRadius: 14))
        }
    }

    private func openSession(_ session: SevenWhySession) {
        var padded = Array(session.answers.prefix(7))
        while padded.count < 7 {
            padded.append("")
        }
        draftAnswers = padded
        draftConclusion = session.conclusion ?? ""
        currentStep = padded.firstIndex { $0.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty } ?? 0
        errorText = nil
        activeSession = session
    }

    private func saveCurrentStep(_ session: SevenWhySession) {
        if let updated = store.saveSevenWhyAnswer(session: session, index: currentStep, answer: draftAnswers[currentStep]) {
            activeSession = updated
        }
    }

    private func finishSession(_ session: SevenWhySession) {
        var current = session
        for i in 0..<7 {
            if let updated = store.saveSevenWhyAnswer(session: current, index: i, answer: draftAnswers[i]) {
                current = updated
            }
        }
        guard current.answers.count == 7,
              current.answers.allSatisfy({ !$0.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty }) else {
            errorText = store.t("Fill in all 7 answers before completing.", "Заполните все 7 ответов перед завершением.")
            return
        }
        store.completeSevenWhy(session: current, conclusion: draftConclusion)
        activeSession = nil
        errorText = nil
    }
}
