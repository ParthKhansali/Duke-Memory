import Foundation

struct Profile: Codable, Equatable, Identifiable {
    let id: String
    var name: String
    var target: Float
    var pinned = false
    var paused = false
    var maximum: Float = 1

    // Never raise an output, even if it connected below the user's saved target.
    func reduction(from level: Float, baseline: Float, connecting: Bool) -> Float? {
        guard !paused, (0...1).contains(level), (0...1).contains(baseline),
              (0...1).contains(target), (0...1).contains(maximum) else { return nil }
        let reference = connecting ? target : baseline
        let delta = level - reference
        let spike = delta > 0.0041 && (connecting || delta >= 0.1499 || (level >= 0.86 && delta > 0.0801))
        let goal = min(maximum, spike ? reference : level)
        return goal < level - 0.0001 ? goal : nil
    }

    mutating func learn(_ level: Float) {
        guard !paused, !pinned, level > 0, level <= maximum else { return }
        target = level
    }
}

// A stray click anywhere on the track can raise by at most one small step.
// Larger increases require dragging the thumb from its actual starting point.
func waveformLevel(start: Float, requested: Float, limit: Float, draggedThumb: Bool) -> Float {
    min(limit, max(0, requested), draggedThumb ? 1 : start + 0.025)
}
