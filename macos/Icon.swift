// Run at build time to package the project's launcher artwork.
import AppKit
let source = NSImage(contentsOfFile: "docs/icon.png")!
let dir = CommandLine.arguments[1]
for n in [16, 32, 128, 256, 512] {
    for scale in [1, 2] {
        let side = n * scale
        let size = CGFloat(side)
        let bitmap = NSBitmapImageRep(bitmapDataPlanes: nil, pixelsWide: side, pixelsHigh: side, bitsPerSample: 8, samplesPerPixel: 4, hasAlpha: true, isPlanar: false, colorSpaceName: .deviceRGB, bytesPerRow: 0, bitsPerPixel: 0)!
        NSGraphicsContext.saveGraphicsState()
        NSGraphicsContext.current = NSGraphicsContext(bitmapImageRep: bitmap)
        let box = CGRect(x: size * 0.08, y: size * 0.08, width: size * 0.84, height: size * 0.84)
        NSBezierPath(roundedRect: box, xRadius: size * 0.185, yRadius: size * 0.185).addClip()
        NSGraphicsContext.current?.imageInterpolation = .high
        source.draw(in: box)
        NSGraphicsContext.restoreGraphicsState()
        let path = dir + "/icon_\(n)x\(n)" + (scale == 2 ? "@2x" : "") + ".png"
        try bitmap.representation(using: .png, properties: [:])!.write(to: URL(fileURLWithPath: path))
    }
}
