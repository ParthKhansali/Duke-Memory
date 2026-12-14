import AppKit
import CoreAudio
import AudioToolbox
import SwiftUI

private let system = AudioObjectID(kAudioObjectSystemObject)
private typealias Address = AudioObjectPropertyAddress
private func address(_ key: AudioObjectPropertySelector, output: Bool = false) -> Address {
    Address(mSelector: key, mScope: output ? kAudioDevicePropertyScopeOutput : kAudioObjectPropertyScopeGlobal, mElement: kAudioObjectPropertyElementMain)
}
private let route = address(kAudioHardwarePropertyDefaultOutputDevice)
private let devices = address(kAudioHardwarePropertyDevices)
private let volume = address(kAudioHardwareServiceDeviceProperty_VirtualMainVolume, output: true)
private let gain = address(kAudioDevicePropertyVolumeScalar, output: true)
private let mute = address(kAudioDevicePropertyMute, output: true)

private func number(_ id: AudioObjectID, _ property: Address) -> UInt32? {
    var a = property, value: UInt32 = 0, size: UInt32 = 4
    return AudioObjectGetPropertyData(id, &a, 0, nil, &size, &value) == noErr ? value : nil
}
private func string(_ id: AudioObjectID, _ property: AudioObjectPropertySelector) -> String? {
    var a = address(property), value: Unmanaged<CFString>?
    var size = UInt32(MemoryLayout.size(ofValue: value))
    guard AudioObjectGetPropertyData(id, &a, 0, nil, &size, &value) == noErr else { return nil }
    return value?.takeRetainedValue() as String?
}
struct Output: Identifiable, Equatable {
    let device: AudioObjectID
    let id: String
    let name: String
    let wireless: Bool

    static func read(_ d: AudioObjectID) -> Self? {
        var streams = address(kAudioDevicePropertyStreams, output: true)
        var size: UInt32 = 0
        guard d != 0, AudioObjectGetPropertyDataSize(d, &streams, 0, nil, &size) == noErr, size > 0,
              let uid = string(d, kAudioDevicePropertyDeviceUID), !uid.isEmpty,
              let name = string(d, kAudioObjectPropertyName) else { return nil }
        let transport = number(d, address(kAudioDevicePropertyTransportType))
        return Self(device: d, id: uid, name: name, wireless: transport == kAudioDeviceTransportTypeBluetooth || transport == kAudioDeviceTransportTypeBluetoothLE)
    }
    static var current: Output? { number(system, route).flatMap(read) }

    static func outputs() -> [Self] {
        var a = devices, bytes: UInt32 = 0
        guard AudioObjectGetPropertyDataSize(system, &a, 0, nil, &bytes) == noErr, bytes > 0 else { return [] }
        var ids = [AudioDeviceID](repeating: 0, count: Int(bytes)/4)
        guard AudioObjectGetPropertyData(system, &a, 0, nil, &bytes, &ids) == noErr else { return [] }
        return ids.prefix(Int(bytes)/4).compactMap(read).filter { $0.wireless }
    }
    var level: Float? {
        var a = volume, value: Float = 0, size: UInt32 = 4
        guard AudioObjectGetPropertyData(device, &a, 0, nil, &size, &value) == noErr,
              value.isFinite, (0...1).contains(value) else { return nil }
        return value
    }
    var writable: Bool {
        var a = volume, allowed: DarwinBoolean = false
        return AudioObjectIsPropertySettable(device, &a, &allowed) == noErr && allowed.boolValue
    }
    var muted: Bool { number(device, mute) == 1 }

    // Only the foreground slider may ask to raise a level. Re-read the exact
    // device and value so a stale drag cannot affect a newly selected output.
    func write(_ next: Float, expected: Float, manual: Bool = false) -> Bool {
        guard next.isFinite, (0...1).contains(next), manual || next < expected, writable,
              Self.current == self, let fresh = level, abs(fresh - expected) < 0.0001,
              manual || next < fresh, !muted else { return false }
        var a = volume, value = next
        return AudioObjectSetPropertyData(device, &a, 0, nil, 4, &value) == noErr
    }
}

final class Memory: ObservableObject {
    @Published private(set) var output: Output?
    @Published private(set) var connected = [Output]()
    @Published private(set) var profiles: [Profile]
    @Published private(set) var level: Float?
    @Published private(set) var writable = false
    @Published private(set) var muted = false
    @Published private(set) var notice = ""
    @Published private(set) var last: String
    @Published private(set) var enabled: Bool
    var active: Profile? { profiles.first { $0.id == output?.id } }
    var protecting: Bool {
        enabled && output?.wireless == true && active?.paused == false && writable
    }
    var previousDuke: Float? {
        guard !prefs.bool(forKey: "migrated"), prefs.object(forKey: "level") != nil else { return nil }
        let value = prefs.float(forKey: "level")
        return (0...1).contains(value) ? value : nil
    }
    var changed: (() -> Void)?
    private let prefs = UserDefaults.standard
    private var baseline: Float = 0
    private var until: TimeInterval = 0
    private var watched: [Address] = []
    private var retry: DispatchWorkItem?
    private var deadline: DispatchWorkItem?
    private var manual: (value: Float, expires: Double)?
    private var correcting: (value: Float, from: Float)?
    private var attempts = 0
    private var now: Double { ProcessInfo.processInfo.systemUptime }
    private lazy var listener: AudioObjectPropertyListenerBlock = { [weak self] _, _ in self?.refresh() }
    private lazy var routes: AudioObjectPropertyListenerBlock = { [weak self] _, _ in self?.refresh(list: true) }

    init() {
        profiles = (try? JSONDecoder().decode([Profile].self, from: prefs.data(forKey: "profiles") ?? Data())) ?? []
        last = prefs.string(forKey: "last") ?? "No corrections yet"
        enabled = !prefs.bool(forKey: "disabled")
        for var a in [route, devices] {
            AudioObjectAddPropertyListenerBlock(system, &a, .main, routes)
        }
        NSWorkspace.shared.notificationCenter.addObserver(self, selector: #selector(woke), name: NSWorkspace.didWakeNotification, object: nil)
        refresh(list: true, restart: true)
    }

    @objc private func woke() { refresh(list: true, restart: true) }
    private func persist() { prefs.set(try? JSONEncoder().encode(profiles), forKey: "profiles") }
    func setEnabled(_ on: Bool) {
        enabled = on
        prefs.set(!on, forKey: "disabled")
        refresh(restart: true)
    }
    func save(_ profile: Profile) {
        if let i = profiles.firstIndex(where: { $0.id == profile.id }) {
            profiles[i] = profile
        } else {
            profiles.append(profile)
        }
        persist()
        refresh(restart: profile.id == output?.id)
    }
    func forget(_ profile: Profile) {
        profiles.removeAll { $0.id == profile.id }
        persist()
        refresh(restart: profile.id == output?.id)
    }
    func add(_ item: Output) {
        guard item.wireless, item == Output.current, let v = item.level, item.writable, !item.muted else {
            notice = "Select this output and unmute it in Sound settings first."
            return
        }
        save(Profile(id: item.id, name: item.name, target: v))
    }
    private func learn(_ value: Float) {
        guard let idx = profiles.firstIndex(where: { $0.id == output?.id }), enabled else { return }
        var profile = profiles[idx]
        profile.learn(value)
        if profile != profiles[idx] { profiles[idx] = profile; persist() }
    }

    func change(_ value: Float, item: Output, original: Float, quiet: Bool = false) {
        guard output == item, !item.muted, let current = item.level, quiet || abs(original - current) < 0.0001 else {
            refresh()
            notice = "Output changed. Try again."
            return
        }
        let cap = protecting ? active?.maximum ?? 1 : 1
        let next = quiet ? min(current, 0.10, cap) : min(1, max(0, value), cap)
        if abs(next-current) < 0.0001 { return }
        guard item.write(next, expected: current, manual: !quiet) else {
            notice = "Could not adjust this output. Check Sound settings."
            return
        }
        correcting = nil
        manual = (next, now + 0.45)
        until = 0
        confirm()
        refresh()
    }
    private func confirm() {
        retry?.cancel()
        let work = DispatchWorkItem { [weak self] in self?.refresh() }
        retry = work
        DispatchQueue.main.asyncAfter(deadline: .now() + 0.5, execute: work)
    }
    func refresh(list: Bool = false, restart: Bool = false) {
        let device = Output.current
        if list { connected = Output.outputs() }
        let switched = restart || device != output
        if switched {
            if let old = output {
                for var a in watched { AudioObjectRemovePropertyListenerBlock(old.device, &a, .main, listener) }
            }
            retry?.cancel(); deadline?.cancel()
            manual = nil; correcting = nil; attempts = 0
            watched.removeAll()
            output = device
            level = nil
            notice = ""
            writable = device?.writable ?? false
            muted = device?.muted ?? false
            // Migrate the old Mac helper once. No default level for new outputs.
            if let d = device, d.wireless, d.name.uppercased() == "ZEB-DUKE",
               !prefs.bool(forKey: "migrated"), prefs.object(forKey: "level") != nil {
                let old = prefs.float(forKey: "level")
                if active == nil && (0...1).contains(old) {
                    profiles.append(Profile(id: d.id, name: d.name, target: old))
                    persist()
                }
                prefs.set(true, forKey: "migrated")
            }
            baseline = active?.target ?? 0
            until = now + 1.8
            if let d = device {
                for var a in [volume, gain, mute] where AudioObjectHasProperty(d.device, &a) {
                    if AudioObjectAddPropertyListenerBlock(d.device, &a, .main, listener) == noErr { watched.append(a) }
                }
                if d.wireless {
                    let check = DispatchWorkItem { [weak self] in self?.refresh() }
                    deadline = check
                    DispatchQueue.main.asyncAfter(deadline: .now() + 1.85, execute: check)
                    confirm()
                }
            }
            changed?()
        }
        guard let d = device else { return }
        let v = d.level
        if v != level { level = v }
        if writable != d.writable { writable = d.writable; changed?() }
        let wasMuted = muted
        if wasMuted != d.muted { muted = d.muted }
        guard let v, !muted else { return }
        if let change = manual {
            if abs(v-change.value) < 0.001 {
                manual = nil; baseline = v; learn(v); notice = ""
                return
            }
            if now < change.expires && abs(v-change.value) < 0.01 { return }
            manual = nil
        }
        guard d.wireless, protecting, let profile = active else { return }
        if !watched.contains(where: { $0.mSelector != mute.mSelector }) {
            notice = "Volume events unavailable. Reconnect this output."
            return
        }
        if let correction = correcting {
            if v <= correction.value + 0.0001 {
                last = "Last correction  \(percent(correction.from)) → \(percent(v))"
                prefs.set(last, forKey: "last")
                attempts = 0
                notice = ""
                correcting = nil
            } else if attempts >= 2 && abs(v - correction.from) < 0.0001 {
                notice = "Volume change was not confirmed. Check Sound settings."
                return
            }
        }
        let connecting = now < until || wasMuted
        if let goal = profile.reduction(from: v, baseline: baseline, connecting: connecting) {
            guard d.write(goal, expected: v) else { notice = "Could not lower this output."; return }
            correcting = (goal, v); attempts += 1
            confirm()
            return
        }
        correcting = nil; attempts = 0
        if !connecting {
            baseline = v
            if v > 0 { learn(v) }
        }
    }
}
func percent(_ v: Float) -> String { "\(Int((v * 100).rounded()))%" }
