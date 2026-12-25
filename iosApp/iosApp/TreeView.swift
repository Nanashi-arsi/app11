import SwiftUI
import Shared

struct TreeView: View {
    @ObservedObject var store: App11Store
    let palette: AppThemePalette
    @State private var showMbtiPicker = false
    @State private var selectedBranch: String? = nil

    private let branchIds = ["SPORT", "STUDY", "HOBBY", "BOOKS"]

    var body: some View {
        NavigationStack {
            ScrollView {
                if !store.module11Enabled {
                    ModuleDisabledCard(store: store, palette: palette)
                } else {
                    let mbti = store.progress?.mbtiType ?? "INTJ"
                    VStack(spacing: 16) {
                        // Organic 4-branch spirit tree Canvas
                        ZStack {
                            Canvas { ctx, sz in
                                let cx = sz.width / 2
                                let cy = sz.height / 2
                                let targets: [(String, CGPoint, CGPoint)] = [
                                    ("SPORT", CGPoint(x: sz.width * 0.18, y: sz.height * 0.24), CGPoint(x: sz.width * 0.28, y: sz.height * 0.48)),
                                    ("STUDY", CGPoint(x: sz.width * 0.82, y: sz.height * 0.24), CGPoint(x: sz.width * 0.72, y: sz.height * 0.48)),
                                    ("HOBBY", CGPoint(x: sz.width * 0.18, y: sz.height * 0.78), CGPoint(x: sz.width * 0.28, y: sz.height * 0.56)),
                                    ("BOOKS", CGPoint(x: sz.width * 0.82, y: sz.height * 0.78), CGPoint(x: sz.width * 0.72, y: sz.height * 0.56))
                                ]
                                // Trunk
                                var trunk = Path()
                                trunk.move(to: CGPoint(x: cx, y: sz.height * 0.94))
                                trunk.addLine(to: CGPoint(x: cx, y: cy))
                                ctx.stroke(trunk, with: .color(palette.outline.opacity(0.65)), style: StrokeStyle(lineWidth: 10, lineCap: .round))

                                for (id, end, ctrl) in targets {
                                    let count = store.branchCount(id)
                                    let w = CGFloat(GameRules.shared.branchWidth(tasksDone: count))
                                    let a = Double(GameRules.shared.branchAlpha(tasksDone: count))
                                    var path = Path()
                                    path.move(to: CGPoint(x: cx, y: cy))
                                    path.addQuadCurve(to: end, control: ctrl)
                                    ctx.stroke(
                                        path,
                                        with: .color(branchColor(id).opacity(a)),
                                        style: StrokeStyle(lineWidth: max(3, w), lineCap: .round)
                                    )
                                    let nodeR = max(7, min(15, 7 + CGFloat(count) * 0.35))
                                    ctx.fill(
                                        Path(ellipseIn: CGRect(x: end.x - nodeR, y: end.y - nodeR, width: nodeR * 2, height: nodeR * 2)),
                                        with: .color(branchColor(id).opacity(max(0.35, a)))
                                    )
                                }
                            }
                            .frame(height: 280)

                            // Centered MBTI badge with themed geometric symbol
                            Button { showMbtiPicker = true } label: {
                                VStack(spacing: 4) {
                                    MbtiSymbolView(mbti: mbti, color: palette.primary, size: 28)
                                    Text(mbti)
                                        .font(.caption.weight(.bold))
                                        .foregroundColor(palette.onSurface)
                                }
                                .padding(14)
                                .background(palette.surfaceVariant)
                                .clipShape(Circle())
                                .overlay(Circle().stroke(palette.primary.opacity(0.75), lineWidth: 2))
                            }
                            .buttonStyle(.plain)
                        }
                        .padding(12)
                        .background(palette.surface)
                        .clipShape(RoundedRectangle(cornerRadius: 16))

                        // Branch stats selector buttons
                        LazyVGrid(columns: [GridItem(.flexible()), GridItem(.flexible())], spacing: 10) {
                            ForEach(branchIds, id: \.self) { id in
                                let count = store.branchCount(id)
                                Button { selectedBranch = id } label: {
                                    HStack(spacing: 8) {
                                        Circle().fill(branchColor(id)).frame(width: 10, height: 10)
                                        VStack(alignment: .leading, spacing: 2) {
                                            Text(store.localizedBranch(id))
                                                .font(.subheadline.weight(.semibold))
                                                .foregroundColor(palette.onSurface)
                                            Text("\(count) \(store.t("done", "вып."))")
                                                .font(.caption)
                                                .foregroundColor(palette.textSecondary)
                                        }
                                        Spacer()
                                    }
                                    .padding(12)
                                    .background(palette.surface)
                                    .clipShape(RoundedRectangle(cornerRadius: 12))
                                }
                                .buttonStyle(.plain)
                            }
                        }

                        Button {
                            showMbtiPicker = true
                        } label: {
                            HStack {
                                Text(store.t("Personality type", "Тип личности"))
                                    .foregroundColor(palette.onSurface)
                                Spacer()
                                Text(mbti)
                                    .fontWeight(.semibold)
                                    .foregroundColor(palette.primary)
                                Image(systemName: "chevron.right")
                                    .font(.caption)
                                    .foregroundColor(palette.textTertiary)
                            }
                            .padding(14)
                            .background(palette.surface)
                            .clipShape(RoundedRectangle(cornerRadius: 12))
                        }
                        .buttonStyle(.plain)
                    }
                    .padding(16)
                }
            }
            .background(palette.background)
            .navigationTitle(store.t("Tree", "Дерево"))
            .sheet(isPresented: $showMbtiPicker) {
                NavigationStack {
                    let cols = Array(repeating: GridItem(.flexible(), spacing: 8), count: 4)
                    ScrollView {
                        LazyVGrid(columns: cols, spacing: 8) {
                            ForEach(store.allMbtiTypes, id: \.self) { type in
                                let sel = (store.progress?.mbtiType ?? "INTJ") == type
                                Button {
                                    store.setMbti(type)
                                    showMbtiPicker = false
                                } label: {
                                    VStack(spacing: 4) {
                                        MbtiSymbolView(mbti: type, color: sel ? palette.onPrimary : palette.primary, size: 20)
                                        Text(type)
                                            .font(.caption.weight(.semibold))
                                            .foregroundColor(sel ? palette.onPrimary : palette.onSurface)
                                    }
                                    .frame(maxWidth: .infinity)
                                    .padding(.vertical, 12)
                                    .background(sel ? palette.primary : palette.surface)
                                    .clipShape(RoundedRectangle(cornerRadius: 10))
                                }
                            }
                        }
                        .padding(16)
                    }
                    .background(palette.background)
                    .navigationTitle(store.t("Choose MBTI", "Выбор MBTI"))
                    .navigationBarTitleDisplayMode(.inline)
                    .toolbar {
                        ToolbarItem(placement: .cancellationAction) {
                            Button(store.t("Close", "Закрыть")) { showMbtiPicker = false }
                        }
                    }
                }
            }
            .sheet(isPresented: Binding(
                get: { selectedBranch != nil },
                set: { if !$0 { selectedBranch = nil } }
            )) {
                if let branchId = selectedBranch {
                    let count = store.branchCount(branchId)
                    NavigationStack {
                        VStack(spacing: 16) {
                            Circle()
                                .fill(branchColor(branchId))
                                .frame(width: 48, height: 48)
                            Text(store.localizedBranch(branchId))
                                .font(.title2.weight(.semibold))
                                .foregroundColor(palette.onSurface)
                            Text("\(count) \(store.t("tasks completed in this branch", "задач выполнено в этой ветви"))")
                                .font(.subheadline)
                                .foregroundColor(palette.textSecondary)
                                .multilineTextAlignment(.center)
                            Spacer()
                        }
                        .padding(24)
                        .frame(maxWidth: .infinity, maxHeight: .infinity)
                        .background(palette.background)
                        .navigationTitle(store.t("Branch stats", "Статистика ветви"))
                        .navigationBarTitleDisplayMode(.inline)
                        .toolbar {
                            ToolbarItem(placement: .confirmationAction) {
                                Button(store.t("Close", "Закрыть")) { selectedBranch = nil }
                            }
                        }
                    }
                }
            }
        }
    }

    private func branchColor(_ id: String) -> Color {
        switch id {
        case "SPORT": return Color(red: 0.95, green: 0.51, blue: 0.51)
        case "STUDY": return Color(red: 0.51, green: 0.81, blue: 1.0)
        case "HOBBY": return Color(red: 0.92, green: 0.76, blue: 0.43)
        default: return Color(red: 0.44, green: 0.84, blue: 0.63)
        }
    }
}

private struct MbtiSymbolView: View {
    let mbti: String
    let color: Color
    let size: CGFloat

    var body: some View {
        let isAnalyst = mbti.contains("N") && mbti.contains("T")
        let isDiplomat = mbti.contains("N") && mbti.contains("F")
        let isSentinel = mbti.contains("S") && mbti.contains("J")
        Canvas { ctx, sz in
            let cx = sz.width / 2, cy = sz.height / 2, r = min(sz.width, sz.height) * 0.42
            var p = Path()
            if isAnalyst {
                p.move(to: CGPoint(x: cx, y: cy - r))
                p.addLine(to: CGPoint(x: cx + r, y: cy + r * 0.75))
                p.addLine(to: CGPoint(x: cx - r, y: cy + r * 0.75))
                p.closeSubpath()
            } else if isDiplomat {
                p = Path(ellipseIn: CGRect(x: cx - r, y: cy - r, width: r * 2, height: r * 2))
            } else if isSentinel {
                p = Path(roundedRect: CGRect(x: cx - r, y: cy - r, width: r * 2, height: r * 2), cornerRadius: 3)
            } else {
                p.move(to: CGPoint(x: cx, y: cy - r))
                p.addLine(to: CGPoint(x: cx + r, y: cy))
                p.addLine(to: CGPoint(x: cx, y: cy + r))
                p.addLine(to: CGPoint(x: cx - r, y: cy))
                p.closeSubpath()
            }
            ctx.stroke(p, with: .color(color), lineWidth: 2)
        }
        .frame(width: size, height: size)
    }
}
