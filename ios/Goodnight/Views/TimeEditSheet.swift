import SwiftUI

struct TimeEditSheet: View {
    let title: String
    let onSave: (Int) -> Void

    @Environment(\.dismiss) private var dismiss
    @Environment(\.colorScheme) private var colorScheme
    @State private var date: Date

    init(title: String, initialMinutes: Int, onSave: @escaping (Int) -> Void) {
        self.title = title
        self.onSave = onSave
        var comps = Calendar.current.dateComponents([.year, .month, .day], from: Date())
        comps.hour = (initialMinutes / 60) % 24
        comps.minute = initialMinutes % 60
        let initial = Calendar.current.date(from: comps) ?? Date()
        _date = State(initialValue: initial)
    }

    var body: some View {
        let palette = Palette.of(colorScheme)
        NavigationStack {
            VStack(spacing: 12) {
                DatePicker("", selection: $date, displayedComponents: .hourAndMinute)
                    .datePickerStyle(.wheel)
                    .labelsHidden()
                    .environment(\.locale, Locale(identifier: "zh_CN"))
                Spacer()
            }
            .padding()
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .background(
                LinearGradient(
                    colors: [palette.backgroundTop, palette.backgroundBottom],
                    startPoint: .top,
                    endPoint: .bottom
                )
                .ignoresSafeArea()
            )
            .navigationTitle(title)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("取消") { dismiss() }
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button("保存") {
                        let c = Calendar.current.dateComponents([.hour, .minute], from: date)
                        onSave((c.hour ?? 0) * 60 + (c.minute ?? 0))
                        dismiss()
                    }
                }
            }
        }
        .presentationDetents([.medium])
    }
}
