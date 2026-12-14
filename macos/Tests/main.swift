import Foundation

var a = Profile(id: "one", name: "Studio", target: 0.19)
var b = Profile(id: "two", name: "Studio", target: 0.35)
precondition(a.reduction(from: 0.88, baseline: 0.19, connecting: false) == 0.19)
precondition(a.reduction(from: 0.25, baseline: 0.19, connecting: false) == nil)
precondition(a.reduction(from: 0.25, baseline: 0.19, connecting: true) == 0.19)
precondition(a.reduction(from: 0.12, baseline: 0.19, connecting: true) == nil)
a.learn(0.25); a.learn(0); precondition(a.target == 0.25 && b.target == 0.35)
a.pinned = true; a.learn(0.31); precondition(a.target == 0.25)
precondition(a.reduction(from: 1, baseline: 0.31, connecting: false) == 0.31)
b.maximum = 0.38
precondition(b.reduction(from: 0.40, baseline: 0.35, connecting: false) == 0.38)
a.paused = true
precondition(a.reduction(from: 1, baseline: 0.2, connecting: true) == nil)
precondition(b.reduction(from: .nan, baseline: 0.2, connecting: true) == nil)
for reading in 0...100 {
    for baseline in 0...100 {
        for reconnect in [false, true] {
            let v = Float(reading) / 100
            if let next = b.reduction(from: v, baseline: Float(baseline)/100, connecting: reconnect) {
                precondition(next >= 0 && next < v && next <= b.maximum)
            }
        }
    }
}
print("Profiles and 20,402 downward-only checks passed")
precondition(waveformLevel(start: 0.2, requested: 1, limit: 1, draggedThumb: false) < 0.226)
precondition(waveformLevel(start: 0.2, requested: 1, limit: 0.32, draggedThumb: true) == 0.32)
precondition(waveformLevel(start: 0.2, requested: -0.1, limit: 1, draggedThumb: false) == 0)
