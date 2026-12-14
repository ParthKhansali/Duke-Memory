import SwiftUI
import ServiceManagement

struct Palette {
    let name: String
    let sleeve: Color
    let label: Color
    static let all = [
        Palette(name: "Lilac", sleeve: Color(hex: 0xCCBCFF), label: Color(hex: 0xDFF5A8)),
        Palette(name: "Peach", sleeve: Color(hex: 0xFFB79E), label: Color(hex: 0xFFE699)),
        Palette(name: "Lime", sleeve: Color(hex: 0xDEF3A2), label: Color(hex: 0xBADDFF)),
        Palette(name: "Sky", sleeve: Color(hex: 0xB8DEFF), label: Color(hex: 0xFFB99A))
    ]
}
extension Color {
    init(hex: Int) {
        self.init(red: Double(hex >> 16)/255, green: Double((hex >> 8) & 255)/255, blue: Double(hex & 255)/255)
    }
    static let vinyl = Color(hex: 0x241E36)
}
private let mascot = NSImage(contentsOf: Bundle.main.url(forResource: "Duke", withExtension: "png")!)!

private struct Disc: View {
    let palette: Palette
    let angle: Double
    var body: some View {
        ZStack {
            ForEach(0..<4) { i in
                Circle().stroke(.white.opacity(0.2), lineWidth: 1).padding(-CGFloat(i * 6))
            }
            ZStack {
                Circle().fill(Color.vinyl)
                ForEach(0..<6) { i in
                    Circle().stroke(.white.opacity(0.13), lineWidth: 1).padding(CGFloat(4 + i * 3))
                }
                Circle().trim(from: 0.07, to: 0.13).stroke(.white.opacity(0.18), lineWidth: 13).padding(11)
                Circle().trim(from: 0.57, to: 0.63).stroke(.white.opacity(0.18), lineWidth: 13).padding(11)
                Circle().fill(palette.label).padding(20)
                Image(nsImage: mascot).resizable().clipShape(Circle()).padding(24)
            }.rotationEffect(.degrees(angle))
            Image(systemName: "sparkle").font(.title2).foregroundStyle(.white).offset(x: -54, y: -34)
            Image(systemName: "sparkle").font(.footnote).foregroundStyle(.white).offset(x: 47, y: 40)
        }.aspectRatio(1, contentMode: .fit)
    }
}

private struct Sleeve: View {
    @ObservedObject var model: Memory
    let palette: Palette
    let reduce: Bool
    @State private var drag: Float?
    @State private var origin: (Output, Float)?
    @State private var spin = 0.0
    @State private var pulse = 0.0
    private var value: Float { drag ?? model.level ?? 0 }
    private var canChange: Bool { model.level != nil && model.writable && !model.muted }
    private var limit: Float { model.protecting ? model.active?.maximum ?? 1 : 1 }

    func nudge(_ delta: Float) {
        if canChange, let item = model.output, let initial = model.level {
            model.change(initial + delta, item: item, original: initial)
        }
    }
    var body: some View {
        VStack(spacing: 10) {
            HStack {
                VStack(alignment: .leading, spacing: 4) {
                    Text("MAC OUTPUT").font(.system(size: 10, weight: .bold)).tracking(1)
                    Text(model.level == nil ? "—" : percent(value))
                        .font(.system(size: 49, weight: .bold, design: .rounded))
                        .monospacedDigit().minimumScaleFactor(0.76).lineLimit(1)
                    Text(model.muted ? "Muted" : canChange ? "Drag to adjust" : "Fixed volume")
                        .font(.system(size: 12, weight: .medium))
                }
                Spacer()
                Button {
                    guard !reduce else { return }
                    withAnimation(.easeOut(duration: 1.35)) { spin += 720 }
                } label: {
                    Disc(palette: palette, angle: reduce ? 0 : spin + Double(drag.map { $0 - (origin?.1 ?? 0) } ?? 0) * 270)
                        .frame(width: 120, height: 120)
                }.buttonStyle(.plain).accessibilityLabel("Spin the record")
            }.padding(.horizontal, 10)
            GeometryReader { box in
                let width = max(1, box.size.width - 28)
                let point = CGFloat(value) * width
                ZStack(alignment: .leading) {
                    Capsule().fill(.white.opacity(0.35)).overlay(Capsule().stroke(.white.opacity(0.45)))
                    ForEach(0..<43, id: \.self) { i in
                        let x = width * CGFloat(i) / 42
                        let base = 10 + 11 * abs(cos(Double(i) * 0.54)) + 3 * sin(Double(i) * 0.84)
                        let proximity = max(0, 1 - abs(Double(x-point))/34)
                        Capsule().fill(Color.vinyl.opacity(x <= point ? 1 : 0.27))
                            .frame(width: 3.4, height: base + (reduce ? 0 : proximity * (drag == nil ? pulse : 7)))
                            .offset(x: x + 12)
                    }
                    Capsule().fill(Color.vinyl).frame(width: 10, height: 30)
                        .overlay(Capsule().stroke(.white, lineWidth: 1.3))
                        .overlay(Capsule().fill(.white).frame(width: 2, height: 10))
                        .offset(x: point + 9)
                }.frame(height: 42)
                    .contentShape(Capsule())
                    .gesture(DragGesture(minimumDistance: 0).onChanged { pos in
                        guard canChange, let current = model.output, let initial = model.level else { return }
                        if origin == nil { origin = (current, initial) }
                        guard let (device, start) = origin, current == device, start == initial else {
                            drag = nil
                            return
                        }
                        let fromThumb = abs(pos.startLocation.x - 14 - CGFloat(start) * width) <= 16
                        drag = waveformLevel(start: start, requested: Float((pos.location.x-14)/width),
                                             limit: limit, draggedThumb: fromThumb && abs(pos.translation.width) >= 3)
                    }.onEnded { _ in
                        if NSApp.isActive, let (device, start) = origin, let final = drag {
                            if !reduce { spin += Double(final - start) * 270 }
                            model.change(final, item: device, original: start)
                        }
                        drag = nil; origin = nil
                    })
                    .accessibilityElement(children: .ignore).accessibilityLabel("Mac output volume")
                    .accessibilityValue(model.muted ? "Muted" : percent(value))
                    .accessibilityAdjustableAction { nudge($0 == .increment ? 0.025 : -0.025) }
                    .focusable(canChange)
                    .onMoveCommand { direction in
                        if direction == .right || direction == .up { nudge(0.025) }
                        if direction == .left || direction == .down { nudge(-0.025) }
                    }
                    .disabled(!canChange).opacity(canChange ? 1 : 0.65)
            }.frame(height: 42)
        }
        .foregroundStyle(Color.vinyl).padding(13)
        .background(palette.sleeve, in: RoundedRectangle(cornerRadius: 28, style: .continuous))
        .clipShape(RoundedRectangle(cornerRadius: 28, style: .continuous))
        .onChange(of: model.level) { [old = model.level] new in
            guard !reduce, drag == nil, let a = old, let b = new, a != b else { return }
            pulse = 8
            withAnimation(.easeOut(duration: 0.42)) {
                spin += b > a ? 40 : -40
                pulse = 0
            }
        }
        .onChange(of: model.output) { _ in drag = nil }
        .onReceive(NotificationCenter.default.publisher(for: NSApplication.didResignActiveNotification)) { _ in
            drag = nil; origin = nil
        }
    }
}

private struct Press: ButtonStyle {
    @Environment(\.isEnabled) private var enabled
    let color: Color
    let reduce: Bool
    func makeBody(configuration: Configuration) -> some View {
        configuration.label.frame(height: 42).padding(.horizontal, 12)
            .background(color, in: Capsule()).contentShape(Capsule())
            .scaleEffect(configuration.isPressed && !reduce ? 0.96 : 1)
            .opacity(enabled ? configuration.isPressed ? 0.8 : 1 : 0.45)
            .animation(reduce ? nil : .easeOut(duration: 0.13), value: configuration.isPressed)
    }
}

struct DukePanel: View {
    @ObservedObject var model: Memory
    @AppStorage("sleeve") private var sleeve = 0
    @AppStorage("reduceMotion") private var reduce = false
    @AppStorage("statusVisibility") private var visibility = 1
    @AppStorage("theme") private var theme = 0
    @State private var page = "Duke Memory"
    @State private var login = SMAppService.mainApp.status == .enabled
    @State private var loginMessage = ""
    @Environment(\.colorScheme) var scheme
    var palette: Palette { Palette.all.indices.contains(sleeve) ? Palette.all[sleeve] : Palette.all[0] }
    var card: Color { scheme == .dark ? Color(hex: 0x25242B) : .white }
    private var soft: Press { Press(color: card, reduce: reduce) }
    var home: Bool { page == "Duke Memory" }
    func go(_ next: String) {
        withAnimation(reduce ? nil : .easeOut(duration: 0.2)) { page = next }
    }
    func group<C: View>(@ViewBuilder _ content: () -> C) -> some View {
        VStack(alignment: .leading, spacing: 13, content: content)
            .frame(maxWidth: .infinity, alignment: .leading).padding(15)
            .background(card, in: RoundedRectangle(cornerRadius: 20, style: .continuous))
    }
    func row(_ name: String, symbol: String, detail: String = "", action: @escaping () -> Void) -> some View {
        Button(action: action) {
            HStack(spacing: 10) {
                Image(systemName: symbol).frame(width: 22)
                Text(name).fontWeight(.medium)
                Spacer()
                Text(detail).font(.caption).foregroundStyle(.secondary).lineLimit(1)
                Image(systemName: "chevron.right").font(.caption).foregroundStyle(.secondary)
            }.frame(minHeight: 24).contentShape(Rectangle())
        }.buttonStyle(.plain)
    }
    var body: some View {
        VStack(spacing: 14) {
            HStack {
                if home {
                    Image(nsImage: mascot).resizable().frame(width: 32, height: 32).clipShape(Circle())
                } else {
                    Button { go("Duke Memory") } label: { Image(systemName: "arrow.left").frame(width: 26, height: 26) }
                        .buttonStyle(.plain).keyboardShortcut(.cancelAction).accessibilityLabel("Back")
                }
                Text(page).font(.system(size: 21, weight: .bold, design: .rounded)).lineLimit(1)
                Spacer()
                if home {
                    Button { go("Settings") } label: { Image(systemName: "gearshape").font(.title3) }
                        .buttonStyle(soft).help("Settings").accessibilityLabel("Settings")
                }
            }
            ScrollView(showsIndicators: false) {
                VStack(spacing: 14) {
                    switch page {
                    case "Settings": settings
                    case "My devices": devicesPage
                    case "Activity":
                        group {
                            Text("Volume memory").font(.headline)
                            Text(model.last)
                            Divider()
                            Text("Duke learns gradual changes on saved Bluetooth outputs. It can lower a sudden jump after macOS reports it. It cannot prevent the first instant or control a headset's internal amplifier.").foregroundStyle(.secondary)
                            Button("Refresh output") { model.refresh(list: true) }
                        }
                    default: dashboard
                    }
                    if !model.notice.isEmpty { Text(model.notice).font(.callout).foregroundStyle(.secondary) }
                }.frame(maxWidth: .infinity).padding(.vertical, 2).id(page)
                    .transition(reduce ? .identity : .opacity.combined(with: .offset(x: 16)))
            }
        }.padding(17)
            .frame(minWidth: 370, idealWidth: 390, maxWidth: 470, minHeight: 525, idealHeight: 600)
            .background(scheme == .dark ? Color(hex: 0x17161B) : Color(hex: 0xF3F1F8))
            .tint(scheme == .dark ? palette.sleeve : Color(hex: 0x6249A4))
            .toggleStyle(.switch)
            .preferredColorScheme(theme == 0 ? nil : theme == 1 ? .light : .dark)
    }

    @ViewBuilder var dashboard: some View {
        Sleeve(model: model, palette: palette, reduce: reduce)
        Button { go("My devices") } label: {
            HStack(spacing: 12) {
                Image(systemName: model.output?.wireless == true ? "headphones" : "speaker.wave.2")
                    .font(.title3).frame(width: 40, height: 40).background(card, in: Circle())
                VStack(alignment: .leading, spacing: 4) {
                    Text(model.output?.name ?? "No output").font(.headline).lineLimit(1)
                    Text(model.active.map { "Saved " + percent($0.target) + ($0.pinned ? " · Pinned" : "") } ??
                         (model.output?.wireless == true ? "Save this output" : "Connect a Bluetooth output"))
                        .foregroundStyle(.secondary).font(.callout)
                }
                Spacer()
                Image(systemName: "chevron.right").foregroundStyle(.secondary)
            }.contentShape(Rectangle())
        }.buttonStyle(.plain)
        HStack {
            Button {
                if let output = model.output, let level = model.level {
                    model.change(0.1, item: output, original: level, quiet: true)
                }
            } label: {
                Label("Quiet now", systemImage: "speaker.wave.1").fontWeight(.semibold)
                    .foregroundStyle(Color.vinyl).frame(maxWidth: .infinity)
            }.buttonStyle(Press(color: palette.label, reduce: reduce))
                .disabled(!model.writable || model.muted || model.level == nil)
                .help("Lower the current Mac output to at most 10%")
            Button { model.refresh(list: true); go("My devices") } label: { Image(systemName: "hifispeaker.2") }
                .buttonStyle(soft).help("My devices").accessibilityLabel("My devices")
            Button { go("Activity") } label: { Image(systemName: "clock.arrow.circlepath") }
                .buttonStyle(soft).help("Activity").accessibilityLabel("Activity")
        }
        group {
            Toggle(isOn: Binding(get: { model.enabled }, set: model.setEnabled)) {
                VStack(alignment: .leading, spacing: 4) {
                    Text("Volume memory").font(.headline)
                    Text(!model.enabled ? "Paused" : model.protecting ? "Watching this output" :
                            model.active?.paused == true ? "This device is paused" : "Waiting for a saved Bluetooth output")
                        .font(.caption).foregroundStyle(.secondary)
                }.frame(maxWidth: .infinity, alignment: .leading)
            }
            Divider()
            row("Device controls", symbol: "slider.horizontal.3",
                detail: model.active.map { $0.maximum < 1 ? "Max " + percent($0.maximum) : "No limit" } ?? "My devices") {
                go("My devices")
            }
        }
        Text(model.last).font(.caption).foregroundStyle(.secondary)
    }

    @ViewBuilder var devicesPage: some View {
        group {
            Text("Bluetooth outputs").font(.headline)
            Text("Connect a device and choose it in Sound settings. Save it at a comfortable level.").foregroundStyle(.secondary)
            row("Open Sound settings", symbol: "speaker.wave.2") {
                NSWorkspace.shared.open(URL(string: "x-apple.systempreferences:com.apple.Sound-Settings.extension")!)
            }
            ForEach(model.connected.filter { output in !model.profiles.contains { $0.id == output.id } }) { item in
                Divider()
                HStack {
                    Text(item.name)
                    Spacer()
                    Button("Save current level") { model.add(item) }
                        .disabled(model.output != item || !item.writable || model.muted)
                }
            }
        }
        if let old = model.previousDuke {
            group {
                Text("ZEB-DUKE · Saved " + percent(old)).font(.headline)
                Text("Your previous level will move to this headset when it becomes the Mac output.").foregroundStyle(.secondary)
            }
        }
        ForEach(model.profiles) { profile in
            ProfileEditor(model: model, profile: profile, card: card)
        }
    }
    @ViewBuilder var settings: some View {
        group {
            HStack {
                VStack(alignment: .leading) {
                    Text("RECORD COLOR").font(.caption.bold())
                    Text(palette.name).font(.title.bold())
                }
                Spacer()
                Disc(palette: palette, angle: 0).frame(width: 104, height: 104)
            }.foregroundStyle(Color.vinyl).padding(.horizontal, 16).padding(.vertical, 8)
                .background(palette.sleeve, in: RoundedRectangle(cornerRadius: 16)).clipped()
            HStack {
                ForEach(Palette.all.indices, id: \.self) { i in
                    let p = Palette.all[i]
                    Button { withAnimation(reduce ? nil : .easeOut(duration: 0.18)) { sleeve = i } } label: {
                        Circle().fill(p.sleeve).overlay(Circle().fill(p.label).padding(9))
                            .overlay(Circle().stroke(sleeve == i ? Color.primary : .clear, lineWidth: 2))
                            .frame(width: 34, height: 34).frame(maxWidth: .infinity)
                    }.buttonStyle(.plain).accessibilityLabel(p.name).help(p.name)
                }
            }
            Picker("Theme", selection: $theme) { Text("System").tag(0); Text("Light").tag(1); Text("Dark").tag(2) }
                .pickerStyle(.segmented)
            Toggle("Reduce motion", isOn: $reduce)
        }
        group {
            row("My devices", symbol: "headphones", detail: String(model.profiles.count)) { go("My devices") }
            Picker("Menu bar", selection: $visibility) {
                Text("Always").tag(0); Text("While protecting").tag(1); Text("Hidden").tag(2)
            }
            Toggle("Open at login", isOn: Binding(get: { login }, set: { value in
                let service = SMAppService.mainApp
                do {
                    if value { try service.register() } else { try service.unregister() }
                    loginMessage = service.status == .requiresApproval ? "Approve Duke in System Settings → Login Items." : ""
                } catch { loginMessage = error.localizedDescription }
                login = service.status == .enabled
            }))
            if !loginMessage.isEmpty { Text(loginMessage).font(.caption) }
            Text("Reopen Duke Memory from Applications or Spotlight. Closing this window keeps memory active.").font(.caption).foregroundStyle(.secondary)
        }
        HStack { Text("Duke Memory for Mac · 1.0"); Spacer(); Button("Quit Duke") { NSApp.terminate(nil) } }
            .font(.caption)
    }
}

private struct ProfileEditor: View {
    @ObservedObject var model: Memory
    let profile: Profile
    let card: Color
    @State private var limit: Float?
    func update(_ edit: (inout Profile) -> Void) {
        var next = profile; edit(&next); model.save(next)
    }
    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack {
                Text(profile.name).font(.headline)
                Spacer()
                Text("Saved " + percent(profile.target)).foregroundStyle(.secondary)
            }
            Toggle("Pin reconnect level", isOn: Binding(get: { profile.pinned }, set: { v in
                update { $0.pinned = v }
            }))
            Toggle("Pause this device", isOn: Binding(get: { profile.paused }, set: { v in
                update { $0.paused = v }
            }))
            let cap = limit ?? profile.maximum
            HStack {
                Text("Maximum")
                Slider(value: Binding(get: { cap }, set: { limit = $0 }), in: 0.01...1, step: 0.01) { Text("Maximum") }.labelsHidden()
                Text(cap >= 0.999 ? "None" : percent(cap)).monospacedDigit().frame(width: 45)
            }
            if let limit {
                HStack {
                    Button("Cancel") { self.limit = nil }
                    Spacer()
                    Button("Apply maximum") {
                        update { $0.maximum = limit }
                        self.limit = nil
                    }
                }
            }
            HStack {
                if let v = model.level, model.output?.id == profile.id, !model.muted {
                    Button("Save " + percent(v)) { update { $0.target = min(v, $0.maximum) } }
                } else { Text("Inactive").foregroundStyle(.secondary) }
                Spacer()
                Button("Forget", role: .destructive) { model.forget(profile) }
            }
        }.padding(14).background(card, in: RoundedRectangle(cornerRadius: 18))
    }
}
