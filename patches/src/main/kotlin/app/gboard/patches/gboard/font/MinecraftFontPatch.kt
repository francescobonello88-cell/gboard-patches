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

private fun resourceText(path: String) =
    String(resourceFile(path, false).readBytes(), Charsets.ISO_8859_1)

private fun topLevelResourceXml() = listApkEntries("res/").filter { entry ->
    entry.startsWith("res/") && entry.endsWith(".xml") && entry.drop(4).count { it == '/' } == 0
}

@Suppress("unused")
val minecraftFontPatch = patch(
    name = "Minecraft font",
    description = "Shows the keyboard and its suggestions in the Minecraftia pixel font instead of " +
        "Google Sans Text."
) {
    compatibleWith(GBOARD)

    execute {
        val entries = topLevelResourceXml()

        // The font family Gboard already ships with, the one that points at a font file in the APK.
        val bundledFamily = entries.firstOrNull { entry ->
            val text = resourceText(entry)
            text.contains(FONT_FAMILY) && !text.contains(FONT_PROVIDER)
        } ?: throw PatchException(
            "No bundled font family found in this Gboard version, so the Minecraft font cannot be " +
                "applied. Please report the Gboard version."
        )

        val familyBytes = resourceFile(bundledFamily, false).readBytes()

        // Every family that asks the Google Fonts provider for Google Sans Text.
        val targets = entries.filter { entry ->
            entry != bundledFamily && resourceText(entry).contains(GOOGLE_SANS_TEXT)
        }

        if (targets.isEmpty()) {
            throw PatchException(
                "No Google Sans Text font family found in this Gboard version. Please report the " +
                    "Gboard version."
            )
        }

        targets.forEach { resourceFile(it, false).writeBytes(familyBytes) }

        // The font file those families now point at.
        val fontFiles = listApkEntries("res/").filter {
            it.endsWith(".ttf", ignoreCase = true) || it.endsWith(".otf", ignoreCase = true)
        }

        if (fontFiles.isEmpty()) {
            throw PatchException("No bundled font file found in this Gboard version.")
        }

        val minecraftBytes = FontAsset::class.java.classLoader
            .getResourceAsStream(FONT_ASSET)
            ?.use { it.readBytes() }
            ?: throw PatchException("$FONT_ASSET is missing from the patches bundle.")

        fontFiles.forEach { resourceFile(it, false).writeBytes(minecraftBytes) }
    }
}
