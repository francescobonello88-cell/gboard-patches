package app.gboard.patches.gboard.font

import app.gboard.patches.shared.Constants.GBOARD
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.listApkEntries
import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.resourceFile

private const val FONT_ASSET = "minecraftia.ttf"
private const val GOOGLE_SANS_TEXT = "Google Sans Text"
private const val FONT_FAMILY = "font-family"
private const val FONT_PROVIDER = "fontProvider"

/** Holds the class loader the font asset is read with. */
private object FontAsset

@Suppress("unused")
val minecraftFontPatch = patch(
    name = "Minecraft font",
    description = "Shows the keyboard and its suggestions in the Minecraftia pixel font instead of " +
        "Google Sans Text.",
) {
    compatibleWith(GBOARD)

    execute {
        val families = mutableListOf<Pair<String, String>>()
        val fontFiles = mutableListOf<String>()

        listApkEntries("res/").forEach { entry ->
            when {
                entry.endsWith(".ttf", ignoreCase = true) || entry.endsWith(".otf", ignoreCase = true) ->
                    fontFiles += entry

                entry.endsWith(".xml") && !entry.drop(4).contains('/') -> {
                    val text = runCatching {
                        String(resourceFile(entry, false).readBytes(), Charsets.ISO_8859_1)
                    }.getOrNull()

                    if (text != null && text.contains(FONT_FAMILY)) families += entry to text
                }
            }
        }

        // The font family Gboard already ships with, the one that points at a font file in the APK.
        val bundledFamily = families.firstOrNull { !it.second.contains(FONT_PROVIDER) }?.first
            ?: throw PatchException(
                "No bundled font family found in this Gboard version, so the Minecraft font cannot " +
                    "be applied. Please report the Gboard version.",
            )

        val familyBytes = resourceFile(bundledFamily, false).readBytes()

        // Every family that asks the Google Fonts provider for Google Sans Text.
        val targets = families
            .filter { (entry, text) -> entry != bundledFamily && text.contains(GOOGLE_SANS_TEXT) }
            .map { it.first }

        if (targets.isEmpty()) {
            throw PatchException(
                "No Google Sans Text font family found in this Gboard version. Please report the " +
                    "Gboard version.",
            )
        }

        targets.forEach { resourceFile(it, false).writeBytes(familyBytes) }

        if (fontFiles.isEmpty()) {
            throw PatchException("No bundled font file found in this Gboard version.")
        }

        // The font file those families now point at.
        val minecraftBytes = FontAsset::class.java.classLoader
            .getResourceAsStream(FONT_ASSET)
            ?.use { it.readBytes() }
            ?: throw PatchException("$FONT_ASSET is missing from the patches bundle.")

        fontFiles.forEach { resourceFile(it, false).writeBytes(minecraftBytes) }
    }
}
