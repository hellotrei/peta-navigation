import SwiftUI

public enum PetaColor {
    public static let background = Color(red: 0, green: 0, blue: 0)
    public static let surface = Color(red: 17/255, green: 20/255, blue: 24/255)
    public static let surfaceElevated = Color(red: 26/255, green: 31/255, blue: 38/255)
    public static let border = Color(red: 43/255, green: 50/255, blue: 61/255)
    public static let accent = Color(red: 0, green: 230/255, blue: 118/255)
    public static let onAccent = Color(red: 0, green: 33/255, blue: 14/255)
    public static let textPrimary = Color(red: 245/255, green: 247/255, blue: 250/255)
    public static let textSecondary = Color(red: 160/255, green: 170/255, blue: 184/255)
    public static let statusOk = Color(red: 0, green: 230/255, blue: 118/255)
    public static let statusWarn = Color(red: 1, green: 196/255, blue: 0)
    public static let statusError = Color(red: 1, green: 82/255, blue: 82/255)
}

public enum PetaSpacing {
    public static let xs: CGFloat = 4
    public static let sm: CGFloat = 8
    public static let md: CGFloat = 12
    public static let lg: CGFloat = 16
    public static let xl: CGFloat = 24
    public static let xxl: CGFloat = 32
    public static let border: CGFloat = 1
}

public enum PetaRadius {
    public static let button: CGFloat = 12
    public static let card: CGFloat = 16
}

public enum PetaFont {
    public static let headline = Font.system(size: 24, weight: .bold)
    public static let title = Font.system(size: 16, weight: .semibold)
    public static let body = Font.system(size: 14, weight: .regular)
    public static let label = Font.system(size: 14, weight: .semibold)
    public static let caption = Font.system(size: 12, weight: .medium)
}
