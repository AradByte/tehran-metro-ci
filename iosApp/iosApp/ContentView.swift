import SwiftUI

struct ContentView: View {
    @StateObject private var store = MetroStore()

    var body: some View {
        NavigationView {
            LinesView()
        }
        .navigationViewStyle(.stack)
        .environmentObject(store)
        .preferredColorScheme(.dark)
        .accentColor(MetroTheme.accent)
        .tint(MetroTheme.accent)
    }
}

// MARK: - Shared screen chrome

struct MetroScreen<Content: View>: View {
    @ViewBuilder var content: Content

    var body: some View {
        ZStack {
            MetroTheme.background.ignoresSafeArea()
            content
        }
        // Navigation-bar styling comes from `.preferredColorScheme(.dark)` at the root
        // (`.toolbarBackground` is iOS 16+, deployment target is iOS 15).
    }
}

struct BranchChoice: Identifiable {
    let id = UUID()
    let line: Int
    let branch: Bool
}

struct PushLink<Destination: View>: View {
    @Binding var isActive: Bool
    let destination: Destination

    var body: some View {
        NavigationLink(destination: destination, isActive: $isActive) {
            EmptyView()
        }
        .hidden()
    }
}
