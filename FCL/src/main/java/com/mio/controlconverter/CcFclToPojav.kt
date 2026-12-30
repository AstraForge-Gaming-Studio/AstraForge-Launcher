package com.mio.controlconverter

import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import kotlin.math.roundToInt

/**
 * Fold Craft Launcher -> PojavLauncher / MojoLauncher control layout converter.
 *
 * Inverse of [CcPojavToFcl]: translates FCL `viewGroups` / per-mille positions / Linux keycodes
 * back into Mojo v9 JSON (`mControlDataList`, `mDrawerDataList`, `mJoystickDataList`) with
 * dp sizes, `dynamicX`/`dynamicY` expressions and Android KeyEvent codes.
 *
 * Hidden FCL viewGroups are exported as Mojo drawers with `orientation = FREE` (the only Mojo
 * orientation where sub-buttons keep their own absolute coordinates).
 */
object CcFclToPojav {

    /** Inverse of [CcPojavKeycodes.ANDROID_TO_GLFW]: GLFW key name -> Android KeyEvent code. */
    private val GLFW_TO_ANDROID: Map<String, Int> =
        CcPojavKeycodes.ANDROID_TO_GLFW.entries.associate { (android, glfw) -> glfw to android }

    /** Inverse of the Mojo special-button table. */
    private val FCL_MOUSE_TO_SPECIAL: Map<Long, Int> =
        CcPojavKeycodes.SPECIAL_TO_FCL_MOUSE.entries.associate { (special, fcl) -> fcl to special }

    fun convert(ctx: CcContext, data: JsonObject, strict: Boolean = false): JsonObject {
        val mainButtons = JsonArray()
        val joysticks = JsonArray()
        val drawers = JsonArray()

        val styles = styleMap(data)
        val groups = data.optArr("viewGroups") ?: emptyList()

        for (groupElement in groups) {
            val group = groupElement.asObjOrNull() ?: continue
            val hidden = group.opt("visibility")?.asString in setOf("INVISIBLE", "GONE")
            val viewData = group.optObj("viewData") ?: continue
            val groupButtons = JsonArray()

            for (item in viewData.optArr("buttonList") ?: emptyList()) {
                val button = item.asObjOrNull() ?: continue
                val mojo = convertButton(ctx, button, styles, strict)
                if (mojo != null) groupButtons.add(mojo)
            }

            for (item in viewData.optArr("directionList") ?: emptyList()) {
                val dir = item.asObjOrNull() ?: continue
                val mojo = convertDirection(ctx, dir, strict)
                // Mojo drawers only hold buttons; joysticks always live in mJoystickDataList.
                if (mojo != null) joysticks.add(mojo)
            }

            if (!hidden) {
                mainButtons.addAll(groupButtons)
            } else if (groupButtons.size() > 0) {
                val groupName = truthyStr(group.opt("name")) ?: "Drawer"
                val anchor = groupButtons[0].asJsonObject
                val properties = CcJson.obj(
                    "name" to CcJson.str(groupName),
                    "keycodes" to JsonArray(),
                    "width" to (anchor.opt("width")?.deepCopy() ?: CcJson.pyNum(50.0)),
                    "height" to (anchor.opt("height")?.deepCopy() ?: CcJson.pyNum(50.0)),
                    "dynamicX" to (anchor.opt("dynamicX")?.deepCopy() ?: CcJson.str("0")),
                    "dynamicY" to (anchor.opt("dynamicY")?.deepCopy() ?: CcJson.str("0")),
                    "opacity" to CcJson.pyNum(1.0),
                    "isToggle" to CcJson.bool(true),
                    "displayInGame" to CcJson.bool(true),
                    "displayInMenu" to CcJson.bool(true),
                )
                drawers.add(
                    CcJson.obj(
                        "orientation" to CcJson.str("FREE"),
                        "properties" to properties,
                        "buttonProperties" to groupButtons,
                    )
                )
                ctx.warn(
                    "FCL viewGroup \"$groupName\" exported as a FREE-orientation Mojo drawer",
                    strict,
                    once = true,
                )
            }
        }

        return CcJson.obj(
            "version" to CcJson.inum(9L),
            "scaledAt" to CcJson.pyNum(100.0),
            "mControlDataList" to mainButtons,
            "mDrawerDataList" to drawers,
            "mJoystickDataList" to joysticks,
        )
    }

    // -----------------------------------------------------------------------

    private fun convertButton(
        ctx: CcContext,
        button: JsonObject,
        styles: Map<String, JsonObject>,
        strict: Boolean,
    ): JsonObject? {
        val label = truthyStr(button.opt("text")) ?: "button"
        val base = button.optObj("baseInfo") ?: return null
        val width = sizeDp(ctx, base.opt("percentageWidth"), base.opt("absoluteWidth"), base.opt("sizeType"), true)
        val height = sizeDp(ctx, base.opt("percentageHeight"), base.opt("absoluteHeight"), base.opt("sizeType"), false)
        val visibility = base.opt("visibilityType")?.asString
        val (xExpr, yExpr) = positionExpressions(base)

        val keycodes = JsonArray()
        var hasAction = false
        for (eventName in listOf("pressEvent", "clickEvent", "doubleClickEvent", "longPressEvent")) {
            val event = button.optObj("event")?.optObj(eventName) ?: continue
            val flags = listOf(
                "input" to CcPojavKeycodes.SPECIAL_KEYBOARD,
                "switchTouchMode" to CcPojavKeycodes.SPECIAL_TOGGLECTRL,
                "switchMouseMode" to CcPojavKeycodes.SPECIAL_VIRTUALMOUSE,
                "openMenu" to CcPojavKeycodes.SPECIAL_MENU,
            )
            for ((flag, special) in flags) {
                if (boolOr(event.opt(flag), false)) {
                    addUnique(keycodes, special)
                    hasAction = true
                }
            }
            for (raw in event.optArr("outputKeycodes") ?: emptyList()) {
                val code = numOrNull(raw)?.roundToInt() ?: continue
                val special = FCL_MOUSE_TO_SPECIAL[code.toLong()]
                if (special != null) {
                    addUnique(keycodes, special)
                    hasAction = true
                    continue
                }
                val glfw = CcConstants.FCL_TO_GLFW[code.toLong()]
                val android = glfw?.let { GLFW_TO_ANDROID[it] }
                if (android != null) {
                    addUnique(keycodes, android)
                    hasAction = true
                } else {
                    ctx.warn("FCL keycode $code on \"$label\" has no Mojo/Android equivalent", strict, once = true)
                }
            }
            if ((event.optArr("bindViewGroup")?.size() ?: 0) > 0) {
                ctx.warn(
                    "FCL bindViewGroup on \"$label\" cannot keep its exact target in Mojo format",
                    strict,
                    once = true,
                )
            }
            if (hasAction) break
        }
        while (keycodes.size() < 4) keycodes.add(CcJson.inum(0L))

        val style = styles[truthyStr(button.opt("style"))]
        val bg = style?.opt("fillColor")?.asLong ?: 0x4D000000L
        val stroke = style?.opt("strokeColor")?.asLong ?: -1L
        val strokeWidthDp = (style?.opt("strokeWidth")?.asDouble ?: 0.0) / 10.0
        val cornerDp = (style?.opt("cornerRadius")?.asDouble ?: 0.0) / 10.0
        val minDim = minOf(width, height)
        val cornerPercent = if (minDim > 0) (cornerDp / (minDim / 2.0) * 100.0).coerceIn(0.0, 100.0) else 0.0
        val alpha = ((bg.toInt() ushr 24) and 0xFF) / 255.0

        return CcJson.obj(
            "name" to CcJson.str(label),
            "keycodes" to keycodes,
            "width" to CcJson.pyNum(width),
            "height" to CcJson.pyNum(height),
            "dynamicX" to CcJson.str(xExpr),
            "dynamicY" to CcJson.str(yExpr),
            "opacity" to CcJson.pyNum(alpha.coerceIn(0.05, 1.0)),
            "bgColor" to CcJson.inum(bg),
            "strokeColor" to CcJson.inum(stroke),
            "strokeWidth" to CcJson.pyNum(strokeWidthDp),
            "cornerRadius" to CcJson.pyNum(cornerPercent),
            "isToggle" to CcJson.bool(
                boolOr(button.optObj("event")?.optObj("pressEvent")?.opt("autoKeep"), false),
            ),
            "isSwipeable" to CcJson.bool(boolOr(button.optObj("event")?.opt("swipable"), false)),
            "passThruEnabled" to CcJson.bool(false),
            "displayInGame" to CcJson.bool(visibility != "MENU"),
            "displayInMenu" to CcJson.bool(visibility != "IN_GAME"),
        )
    }

    private fun convertDirection(
        ctx: CcContext,
        dir: JsonObject,
        strict: Boolean,
    ): JsonObject? {
        val base = dir.optObj("baseInfo") ?: return null
        val width = sizeDp(ctx, base.opt("percentageWidth"), base.opt("absoluteWidth"), base.opt("sizeType"), true)
            .coerceIn(60.0, 600.0)
        val height = sizeDp(ctx, base.opt("percentageHeight"), base.opt("absoluteHeight"), base.opt("sizeType"), false)
            .coerceIn(60.0, 600.0)
        val (xExpr, yExpr) = positionExpressions(base)
        val follow = dir.optObj("event")?.opt("followOption")?.asString
        if (follow == "FOLLOW" || follow == "CENTER_FOLLOW") {
            ctx.warn("FCL rocker followOption exported as absolute Mojo joystick", strict, once = true)
        }
        return CcJson.obj(
            "name" to CcJson.str("button"),
            "keycodes" to carr(CcJson.inum(0L), CcJson.inum(0L), CcJson.inum(0L), CcJson.inum(0L)),
            "width" to CcJson.pyNum(width),
            "height" to CcJson.pyNum(height),
            "dynamicX" to CcJson.str(xExpr),
            "dynamicY" to CcJson.str(yExpr),
            "opacity" to CcJson.pyNum(1.0),
            "forwardLock" to CcJson.bool(false),
            "absolute" to CcJson.bool(follow == "CENTER_FOLLOW" || follow == "FOLLOW"),
        )
    }

    private fun styleMap(data: JsonObject): Map<String, JsonObject> =
        (data.optArr("buttonStyles") ?: emptyList())
            .mapNotNull { it.asObjOrNull() }
            .mapNotNull { style -> truthyStr(style.opt("name"))?.let { it to style } }
            .toMap()

    private fun sizeDp(
        ctx: CcContext,
        percentage: JsonElement?,
        absolute: JsonElement?,
        sizeType: JsonElement?,
        isWidth: Boolean,
    ): Double {
        val defaultReference = if (isWidth) ctx.screenWidthPx / ctx.density else ctx.screenHeightPx / ctx.density
        return when (sizeType?.asString) {
            "ABSOLUTE" -> num(absolute, 50.0)
            else -> {
                val size = percentage?.asObjOrNull()?.opt("size")
                val reference = percentage?.asObjOrNull()?.opt("reference")?.asString
                val axis = when (reference) {
                    "SCREEN_WIDTH" -> ctx.screenWidthPx / ctx.density
                    "SCREEN_HEIGHT" -> ctx.screenHeightPx / ctx.density
                    else -> defaultReference
                }
                num(size, 100.0) / 1000.0 * axis
            }
        }.coerceIn(10.0, 1000.0)
    }

    private fun positionExpressions(base: JsonObject): Pair<String, String> {
        val x = num(base.opt("xPosition"), 0.0).coerceIn(0.0, 1000.0) / 1000.0
        val y = num(base.opt("yPosition"), 0.0).coerceIn(0.0, 1000.0) / 1000.0
        // Keep Mojo's width/height variables: they evaluate to pixels on the target device.
        val xExpr = "$x * (\${screen_width} - \${width})"
        val yExpr = "$y * (\${screen_height} - \${height})"
        return xExpr to yExpr
    }

    private fun addUnique(array: JsonArray, value: Int) {
        if (!array.toList().any { numOrNull(it)?.roundToInt() == value }) {
            array.add(CcJson.inum(value.toLong()))
        }
    }

    private fun truthyStr(value: JsonElement?): String? {
        val s = value?.takeIf { it.isJsonPrimitive }?.asString ?: return null
        return s.ifEmpty { null }
    }

    private fun num(value: JsonElement?, fallback: Double): Double = numOrNull(value) ?: fallback

    private fun numOrNull(value: JsonElement?): Double? {
        if (value == null || !value.isJsonPrimitive || !value.asJsonPrimitive.isNumber) return null
        return value.asDouble
    }

    private fun boolOr(value: JsonElement?, fallback: Boolean): Boolean {
        if (value == null || !value.isJsonPrimitive || !value.asJsonPrimitive.isBoolean) return fallback
        return value.asBoolean
    }
}
