package app.gboard.patches.gboard.theme

import app.gboard.patches.shared.Constants.GBOARD
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.decode
import app.morphe.patcher.patch.document
import app.morphe.patcher.patch.listApkEntries
import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.stringOption
import org.w3c.dom.Element

private val HEX_COLOR = Regex("#(?:[0-9A-Fa-f]{2})?[0-9A-Fa-f]{6}")
private val DP_VALUE = Regex("[0-9]{1,3}(?:\\.[0-9]{1,2})?dp")

/**
 * The keyboard surfaces of Gboard 15.5.8: the keyboard background and the floating keyboard
 * background. They are shape drawables made of a solid fill, a border and rounded corners.
 */
private val KEYBOARD_SURFACES = listOf(
    "res/Gj5.xml",
    "res/iE1.xml",
)

private fun setAttribute(document: org.w3c.dom.Document, tag: String, attribute: String, value: String) {
    val elements = document.getElementsByTagName(tag)
    for (index in 0 until elements.length) {
        (elements.item(index) as? Element)?.setAttribute(attribute, value)
    }
}

@Suppress("unused")
val liquidGlassPatch = patch(
    name = "Liquid glass keyboard",
    description = "Turns the keyboard background into frosted glass: a see-through surface with a " +
        "hairline border and rounder corners, so the app behind the keyboard shows through.",
) {
    compatibleWith(GBOARD)

    val glassTint by stringOption(
        key = "glassTint",
        default = "#59FFFFFF",
        title = "Glass tint",
        description = "Fill of the keyboard surface. #59FFFFFF is frosted white, #59000000 frosted " +
            "black, #33FFFFFF nearly clear.",
        validator = { it == null || HEX_COLOR.matches(it.trim()) },
        required = true,
    )

    val glassBorder by stringOption(
        key = "glassBorder",
        default = "#8AFFFFFF",
        title = "Glass border",
        description = "Hairline border of the keyboard surface.",
        validator = { it == null || HEX_COLOR.matches(it.trim()) },
        required = true,
    )

    val glassCorner by stringOption(
        key = "glassCorner",
        default = "24.0dp",
        title = "Corner radius",
        description = "Roundness of the keyboard surface.",
        validator = { it == null || DP_VALUE.matches(it.trim()) },
        required = true,
    )

    execute {
        val available = listApkEntries("res/").toSet()
        val surfaces = KEYBOARD_SURFACES.filter { it in available }

        if (surfaces.isEmpty()) {
            throw PatchException(
                "The keyboard surfaces of this Gboard version are not known yet, so the glass look " +
                    "cannot be applied. Please report the Gboard version."
            )
        }

        decode(*surfaces.toTypedArray())

        surfaces.forEach { surface ->
            document(surface).use { keyboardSurface ->
                setAttribute(keyboardSurface, "solid", "android:color", glassTint!!.trim())
                setAttribute(keyboardSurface, "stroke", "android:color", glassBorder!!.trim())
                setAttribute(keyboardSurface, "stroke", "android:width", "1.0dp")
                setAttribute(keyboardSurface, "corners", "android:radius", glassCorner!!.trim())
            }
        }
    }
}
