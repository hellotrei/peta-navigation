import SwiftUI

public struct PetaCard<Content: View>: View {
    private let content: Content

    public init(@ViewBuilder content: () -> Content) {
        self.content = content()
    }

    public var body: some View {
        VStack(alignment: .leading, spacing: PetaSpacing.md) {
            content
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(PetaSpacing.lg)
        .background(PetaColor.surface)
        .clipShape(RoundedRectangle(cornerRadius: PetaRadius.card))
        .overlay(
            RoundedRectangle(cornerRadius: PetaRadius.card)
                .stroke(PetaColor.border, lineWidth: PetaSpacing.border)
        )
    }
}

public struct PetaButton: View {
    private let title: String
    private let action: () -> Void

    public init(_ title: String, action: @escaping () -> Void) {
        self.title = title
        self.action = action
    }

    public var body: some View {
        Button(action: action) {
            Text(title)
                .font(PetaFont.label)
                .foregroundStyle(PetaColor.onAccent)
                .frame(maxWidth: .infinity)
                .padding(.vertical, PetaSpacing.md)
                .background(PetaColor.accent)
                .clipShape(RoundedRectangle(cornerRadius: PetaRadius.button))
        }
    }
}

public struct PetaStatusRow: View {
    private let label: String
    private let statusText: String
    private let isHealthy: Bool

    public init(label: String, statusText: String, isHealthy: Bool) {
        self.label = label
        self.statusText = statusText
        self.isHealthy = isHealthy
    }

    public var body: some View {
        let color = isHealthy ? PetaColor.statusOk : PetaColor.statusWarn
        HStack(spacing: PetaSpacing.sm) {
            Circle()
                .fill(color)
                .frame(width: PetaSpacing.sm, height: PetaSpacing.sm)
            Text(label)
                .font(PetaFont.body)
                .foregroundStyle(PetaColor.textPrimary)
            Spacer()
            Text(statusText)
                .font(PetaFont.caption)
                .foregroundStyle(color)
        }
    }
}
