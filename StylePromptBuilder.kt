package com.videomimic.app.domain

enum class Platform(val label: String, val pacing: String, val hook: String) {
    TIKTOK("TikTok", "fast cuts every 1-2s, beat-synced transitions, punchy energy",
        "pattern-interrupt in the first second: sudden zoom or bold on-screen motion"),
    REELS("Reels", "polished rhythm, smooth match cuts every 2-3s, aesthetic grading",
        "visually striking reveal within the first 1.5s"),
    SHORTS("Shorts", "dense storytelling, quick jump cuts, clear payoff before loop",
        "question or tension set up in the first 2s, resolved at the end"),
}

enum class Camera(val label: String, val desc: String) {
    HANDHELD("Handheld", "handheld POV with natural micro-shake"),
    DOLLY("Dolly", "smooth dolly-in and parallax tracking"),
    DRONE("Drone", "sweeping aerial orbit then push-in"),
    STATIC("Static", "locked-off tripod framing with snap zooms"),
    WHIP("Whip pans", "whip-pan transitions between shots"),
}

data class MimicInput(
    val reference: String,      // shared URL and/or description of the reference video
    val newSubject: String,     // what the new video should be about
    val platform: Platform,
    val camera: Camera,
    val seconds: Int,
)

object StylePromptBuilder {
    /**
     * Rebuilds the *structure* (pacing, hook, camera language) of a reference
     * while forcing new subject, setting, palette and characters to avoid copying.
     */
    fun build(i: MimicInput): String {
        val shots = (i.seconds / 2).coerceIn(3, 8)
        return buildString {
            appendLine("Vertical 9:16 ${i.platform.label}-style video, ${i.seconds} seconds, $shots shots.")
            appendLine("SUBJECT: ${i.newSubject.ifBlank { "an original everyday scene" }}.")
            appendLine("HOOK (0-2s): ${i.platform.hook}.")
            appendLine("PACING: ${i.platform.pacing}.")
            appendLine("CAMERA: ${i.camera.desc}.")
            if (i.reference.isNotBlank()) {
                appendLine("STYLE REFERENCE (structure only): ${i.reference.take(400)}.")
                appendLine("Mirror only its rhythm, hook timing and camera grammar.")
            }
            appendLine("ORIGINALITY: use a different setting, characters, wardrobe, color palette and props than the reference; no logos, watermarks, text overlays or recognizable people.")
            append("ENDING: satisfying payoff shot that loops cleanly into the opening.")
        }
    }
}
