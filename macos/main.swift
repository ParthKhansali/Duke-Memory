import AppKit
import SwiftUI
import ServiceManagement

final class App: NSObject, NSApplicationDelegate, NSWindowDelegate {
    private var memory: Memory!
    private var panel: NSWindow?
    private var icon: NSStatusItem?
    private var ready = false

    func applicationDidFinishLaunching(_ note: Notification) {
        let args = CommandLine.arguments
        let loginEvent = NSAppleEventManager.shared().currentAppleEvent?
            .paramDescriptor(forKeyword: AEKeyword(keyAEPropData))?.enumCodeValue == keyAELaunchedAsLogInItem
        memory = Memory()
        memory.changed = { [weak self] in self?.updateIcon() }
        NotificationCenter.default.addObserver(self, selector: #selector(updateIcon),
            name: UserDefaults.didChangeNotification, object: UserDefaults.standard)
        updateIcon()
        if args.contains("--enable-login") {
            let service = SMAppService.mainApp
            do {
                if service.status == .enabled { try service.unregister() }
                try service.register()
            } catch { NSLog("Duke login registration: %@", error.localizedDescription) }
        }
        ready = true
        if !loginEvent && !args.contains("--background") { show() }
    }

    @objc func updateIcon() {
        let mode = UserDefaults.standard.object(forKey: "statusVisibility") as? Int ?? 1
        let visible = mode == 0 || (mode == 1 && memory.protecting)
        if !visible {
            if let icon { NSStatusBar.system.removeStatusItem(icon); self.icon = nil }
            return
        }
        if icon == nil {
            icon = NSStatusBar.system.statusItem(withLength: NSStatusItem.squareLength)
            icon?.button?.target = self
            icon?.button?.action = #selector(show)
        }
        icon?.button?.image = NSImage(systemSymbolName: "headphones", accessibilityDescription: "Duke Memory")
        icon?.button?.toolTip = memory.protecting ? "Duke Memory · Monitoring" : "Open Duke Memory"
    }

    @objc func show() {
        guard ready else { return }
        if panel == nil {
            let window = NSWindow(contentRect: NSRect(x: 0, y: 0, width: 390, height: 595),
                                  styleMask: [.titled, .closable, .miniaturizable, .resizable],
                                  backing: .buffered, defer: false)
            window.title = "Duke Memory"
            window.titleVisibility = .hidden
            window.titlebarAppearsTransparent = true
            window.isReleasedWhenClosed = false
            window.contentView = NSHostingView(rootView: DukePanel(model: memory))
            window.setContentSize(NSSize(width: 390, height: 595))
            window.center()
            window.setFrameAutosaveName("DukePanel")
            window.delegate = self
            panel = window
        }
        memory.refresh(list: true)
        NSApp.activate(ignoringOtherApps: true)
        panel?.makeKeyAndOrderFront(nil)
    }
    func windowWillClose(_ notification: Notification) { panel = nil }
    func applicationShouldHandleReopen(_ sender: NSApplication, hasVisibleWindows flag: Bool) -> Bool {
        show()
        return true
    }
    func applicationShouldTerminateAfterLastWindowClosed(_ sender: NSApplication) -> Bool { false }
}

// Launch Services normally reopens the existing app. Cover direct launches too.
if let identifier = Bundle.main.bundleIdentifier,
   let existing = NSRunningApplication.runningApplications(withBundleIdentifier: identifier)
    .first(where: { $0.processIdentifier != getpid() && !$0.isTerminated }) {
    if let url = existing.bundleURL { NSWorkspace.shared.open(url) }
    exit(0)
}
let application = NSApplication.shared
let delegate = App()
application.delegate = delegate
application.setActivationPolicy(.accessory)
let menu = NSMenu()
let submenu = NSMenu()
let entry = NSMenuItem()
entry.submenu = submenu
menu.addItem(entry)
submenu.addItem(withTitle: "Close Window", action: #selector(NSWindow.performClose(_:)), keyEquivalent: "w")
submenu.addItem(withTitle: "Quit Duke Memory", action: #selector(NSApplication.terminate(_:)), keyEquivalent: "q")
application.mainMenu = menu
application.run()
