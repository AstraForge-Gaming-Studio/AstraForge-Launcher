package com.mio.controlconverter

import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * PojavLauncher / MojoLauncher / Zalith v1 -> Fold Craft Launcher control layout converter.
 *
 * The Pojav lineage stores controls as `mControlDataList`, `mDrawerDataList` and
 * `mJoystickDataList`, with dynamic position expressions (`${screen_width}`, `${margin}`, ...)
 * in dp units and Android KeyEvent / negative special keycodes. FCL instead uses `viewGroups`
 * with 0..1000 per-mille coordinates, `buttonList` / `directionList`, Linux-style keycodes and
 * 1000-series mouse/scroll keycodes.
 *
 * This converter is pure Kotlin + Gson (no Android SDK dependency) so it can run on any ABI
 * and be unit-tested on the JVM. Semantics follow MojoLauncher `ControlData`, `CustomControls`,
 * `ControlDrawerData`, `ControlJoystickData` and `LayoutConverter` (LGPL-3.0), and FCL's
 * `com.mio.controlconverter` conventions.
 */
object CcPojavToFcl {

    /** Reference landscape viewport in dp used to evaluate dynamic position expressions. */
    private const val REF_W = 960.0
    private const val REF_H = 540.0

    /** Mojo `ControlInterface.getMarginDistance()` default margin in dp. */
    private const val MARGIN = 10.0

    private const val MAIN_GROUP_NAME = "Main"

    /** Drawer orientation values from Mojo `ControlDrawerData.Orientation`. */
    private const val ORIENT_DOWN = 0
    private const val ORIENT_LEFT = 1
    private const val ORIENT_UP = 2
    private const val ORIENT_RIGHT = 3
    private const val ORIENT_FREE = 4

    fun isPojavLayout(data: JsonObject): Boolean =
        data.optArr("mControlDataList") != null ||
            data.optArr("mDrawerDataList") != null ||
            data.optArr("mJoystickDataList") != null

    fun isPojavLayout(jsonText: String): Boolean = runCatching {
        isPojavLayout(CcJson.loadJson(jsonText))
    }.getOrDefault(false)

    fun convert(ctx: CcContext, data: JsonObject, strict: Boolean = false): JsonObject {
        if (!isPojavLayout(data)) {
            throw IllegalArgumentException("not a Pojav/Mojo control layout")
        }

        val allCodes = collectKeycodes(data)
        val glfwMode = detectGlfwKeycodes(allCodes)
        if (glfwMode) {
            ctx.warn("layout uses GLFW keycodes; mapped through the GLFW table", strict, once = true)
        }

        val styles = LinkedHashMap<String, JsonObject>()
        styles["Default"] = CcConstants.defaultFclStyle("Default")

        val mainButtons = JsonArray()
        val mainDirections = JsonArray()
        val viewGroups = JsonArray()

        for (item in data.optArr("mControlDataList") ?: emptyList()) {
            val button = item.asObjOrNull() ?: continue
            convertButton(ctx, button, styles, glfwMode, strict, null)?.let { mainButtons.add(it) }
        }

        // Mojo drawers become hidden FCL viewGroups toggled by a button in the main group.
        for ((drawerIndex, item) in (data.optArr("mDrawerDataList") ?: emptyList()).withIndex()) {
            val drawer = item.asObjOrNull() ?: continue
            val properties = drawer.optObj("properties") ?: continue
            val drawerGroupId = ctx.fclId()
            val width = num(properties.opt("width"), 50.0)
            val height = num(properties.opt("height"), 50.0)
            val orientation = drawerOrientation(drawer.opt("orientation"))

            ctx.warn(
                "Mojo drawer #${drawerIndex + 1} converted to a toggleable FCL viewGroup; " +
                    "animation/orientation is not preserved",
                strict,
                once = true,
            )

            val toggle = convertButton(
                ctx, properties, styles, glfwMode, strict, listOf(drawerGroupId),
            )
            if (toggle != null) mainButtons.add(toggle)

            val drawerButtons = JsonArray()
            var subIndex = 0
            for (sub in drawer.optArr("buttonProperties") ?: emptyList()) {
                val subObj = sub.asObjOrNull() ?: continue
                val converted = if (orientation != ORIENT_FREE) {
                    convertDrawerSubButton(
                        ctx, subObj, properties, width, height, orientation, subIndex,
                        styles, glfwMode, strict,
                    )
                } else {
                    convertButton(ctx, subObj, styles, glfwMode, strict, null)
                }
                if (converted != null) {
                    drawerButtons.add(converted)
                    subIndex++
                }
            }
            val drawerName = truthyStr(properties.opt("name")) ?: "Drawer ${drawerIndex + 1}"
            viewGroups.add(
                CcJson.obj(
                    "id" to CcJson.str(drawerGroupId),
                    "name" to CcJson.str(drawerName),
                    "visibility" to CcJson.str("INVISIBLE"),
                    "viewData" to CcJson.obj(
                        "buttonList" to drawerButtons,
                        "directionList" to JsonArray(),
                    ),
                )
            )
        }

        // Mojo joysticks are always WASD with optional forward-lock / absolute positioning.
        for (item in data.optArr("mJoystickDataList") ?: emptyList()) {
            val joystick = item.asObjOrNull() ?: continue
            convertJoystick(ctx, joystick, strict)?.let { mainDirections.add(it) }
        }

        viewGroups.add(
            CcJson.obj(
                "id" to CcJson.str(ctx.fclId()),
                "name" to CcJson.str(MAIN_GROUP_NAME),
                "visibility" to CcJson.str("VISIBLE"),
                "viewData" to CcJson.obj(
                    "buttonList" to mainButtons,
                    "directionList" to mainDirections,
                ),
            )
        )

        val defaultDirectionStyle = CcConstants.defaultFclDirectionStyle()
        val mojoRocker = defaultDirectionStyle.deepCopy().asJsonObject.apply {
            addProperty("name", "Mojo Rocker")
            addProperty("styleType", "ROCKER")
        }

        val name = truthyStr(data.opt("name"))
            ?: truthyStr(data.opt("layoutName"))
            ?: "Mojo Controls"
        val result = CcJson.obj(
            "id" to CcJson.str(ctx.shortId().take(8)),
            "name" to CcJson.str(name),
            "version" to CcJson.str("1.0"),
            "versionCode" to CcJson.inum(1L),
            "author" to CcJson.str(""),
            "description" to CcJson.str("Converted from MojoLauncher/PojavLauncher layout"),
            "controllerVersion" to CcJson.inum(CcConstants.FCL_CONTROLLER_VERSION.toLong()),
            "buttonStyles" to JsonArray().also { arr -> styles.values.forEach { arr.add(it) } },
            "directionStyles" to carr(defaultDirectionStyle, mojoRocker),
            "viewGroups" to viewGroups,
        )
        return result
    }

    // -----------------------------------------------------------------------
    // Keycode convention detection & mapping
    // -----------------------------------------------------------------------

    private fun collectKeycodes(data: JsonObject): List<Int> {
        val codes = mutableListOf<Int>()
        for (list in listOf("mControlDataList", "mJoystickDataList")) {
            for (item in data.optArr(list) ?: emptyList()) {
                item.asObjOrNull()?.optArr("keycodes")?.forEach { codes.add(intOr(it)) }
            }
        }
        for (drawer in data.optArr("mDrawerDataList") ?: emptyList()) {
            val obj = drawer.asObjOrNull() ?: continue
            obj.optObj("properties")?.optArr("keycodes")?.forEach { codes.add(intOr(it)) }
            for (sub in obj.optArr("buttonProperties") ?: emptyList()) {
                sub.asObjOrNull()?.optArr("keycodes")?.forEach { codes.add(intOr(it)) }
            }
        }
        return codes
    }

    /** Heuristic: GLFW-only codes (87, 340, ...) vs Android-only codes (51, 59, 133, ...). */
    private fun detectGlfwKeycodes(codes: List<Int>): Boolean {
        var androidOnly = 0
        var glfwOnly = 0
        for (code in codes) {
            if (code <= 0) continue
            val inAndroid = CcPojavKeycodes.ANDROID_TO_FCL.containsKey(code)
            val inGlfw = CcPojavKeycodes.GLFW_CODE_TO_FCL.containsKey(code)
            if (inAndroid && !inGlfw) androidOnly++
            else if (inGlfw && !inAndroid) glfwOnly++
        }
        return glfwOnly > androidOnly
    }

    private fun mapKeycode(
        code: Int, glfwMode: Boolean, ctx: CcContext, strict: Boolean, label: String,
    ): Long? {
        val primary = if (glfwMode) CcPojavKeycodes.GLFW_CODE_TO_FCL else CcPojavKeycodes.ANDROID_TO_FCL
        val fallback = if (glfwMode) CcPojavKeycodes.ANDROID_TO_FCL else CcPojavKeycodes.GLFW_CODE_TO_FCL
        val mapped = primary[code] ?: fallback[code]
        if (mapped == null) {
            ctx.warn("unmapped keycode $code on control \"$label\"; skipped", strict, once = true)
        }
        return mapped
    }

    // -----------------------------------------------------------------------
    // Button / event / style conversion
    // -----------------------------------------------------------------------

    private fun convertButton(
        ctx: CcContext,
        button: JsonObject,
        styles: MutableMap<String, JsonObject>,
        glfwMode: Boolean,
        strict: Boolean,
        bindViewGroups: List<String>?,
    ): JsonObject? {
        val label = truthyStr(button.opt("name")) ?: "button"
        val width = num(button.opt("width"), 50.0).coerceIn(10.0, 1000.0)
        val height = num(button.opt("height"), 50.0).coerceIn(10.0, 1000.0)

        val event = CcConstants.fclButtonEvent()
        val press = event.optObj("pressEvent") ?: return null
        val output = press.optArr("outputKeycodes") ?: return null

        var hasAction = false
        for (raw in button.optArr("keycodes") ?: emptyList()) {
            val code = numOrNull(raw)?.roundToInt() ?: continue
            if (code == 0) continue
            val specialMouse = CcPojavKeycodes.SPECIAL_TO_FCL_MOUSE[code]
            if (specialMouse != null) {
                output.add(CcJson.inum(specialMouse))
                hasAction = true
                continue
            }
            val specialFlag = CcPojavKeycodes.SPECIAL_TO_FCL_FLAG[code]
            if (specialFlag != null) {
                when (specialFlag) {
                    "input" -> press.addProperty("input", true)
                    "switchTouchMode" -> press.addProperty("switchTouchMode", true)
                    "switchMouseMode" -> press.addProperty("switchMouseMode", true)
                    "openMenu" -> press.addProperty("openMenu", true)
                }
                hasAction = true
                continue
            }
            val fclCode = mapKeycode(code, glfwMode, ctx, strict, label)
            if (fclCode != null) {
                output.add(CcJson.inum(fclCode))
                hasAction = true
            }
        }

        if (boolOr(button.opt("isToggle"), false) && bindViewGroups == null) {
            press.addProperty("autoKeep", true)
            hasAction = true
        }
        if (boolOr(button.opt("isSwipeable"), false)) {
            event.addProperty("swipable", true)
        }
        if (boolOr(button.opt("passThruEnabled"), false)) {
            ctx.warn(
                "Mojo passThruEnabled on \"$label\" has no FCL equivalent",
                strict,
                once = true,
            )
        }
        if (bindViewGroups != null && bindViewGroups.isNotEmpty()) {
            val arr = press.optArr("bindViewGroup") ?: return null
            for (groupId in bindViewGroups) arr.add(CcJson.str(groupId))
            hasAction = true
        }
        if (!hasAction) return null

        val styleName = styleFor(button, width, height, styles)
        return CcJson.obj(
            "id" to CcJson.str(ctx.fclId()),
            "text" to CcJson.str(label),
            "style" to CcJson.str(styleName),
            "baseInfo" to makeBaseInfoFromDynamic(button, width, height),
            "event" to event,
        )
    }

    /** Reconstruct absolute position of a sub-button inside a non-FREE Mojo drawer. */
    private fun convertDrawerSubButton(
        ctx: CcContext,
        sub: JsonObject,
        drawerProps: JsonObject,
        drawerW: Double,
        drawerH: Double,
        orientation: Int,
        index: Int,
        styles: MutableMap<String, JsonObject>,
        glfwMode: Boolean,
        strict: Boolean,
    ): JsonObject? {
        val converted = convertButton(ctx, sub, styles, glfwMode, strict, null) ?: return null
        val drawerX = evaluateDynamic(drawerProps.opt("dynamicX"), drawerProps.opt("x"), drawerW, drawerH, true) ?: 0.0
        val drawerY = evaluateDynamic(drawerProps.opt("dynamicY"), drawerProps.opt("y"), drawerW, drawerH, false) ?: 0.0
        val step = index + 1
        val offsetX = when (orientation) {
            ORIENT_LEFT -> -(drawerW + MARGIN) * step
            ORIENT_RIGHT -> (drawerW + MARGIN) * step
            else -> 0.0
        }
        val offsetY = when (orientation) {
            ORIENT_UP -> -(drawerH + MARGIN) * step
            ORIENT_DOWN -> (drawerH + MARGIN) * step
            else -> 0.0
        }
        val visibility = visibilityOf(sub)
        converted.add(
            "baseInfo",
            makeBaseInfoFromPixels(
                drawerX + offsetX, drawerY + offsetY, drawerW, drawerH, visibility,
            ),
        )
        return converted
    }

    private fun convertJoystick(ctx: CcContext, joystick: JsonObject, strict: Boolean): JsonObject? {
        val width = num(joystick.opt("width"), 160.0).coerceIn(60.0, 600.0)
        val height = num(joystick.opt("height"), 160.0).coerceIn(60.0, 600.0)
        if (boolOr(joystick.opt("forwardLock"), false)) {
            ctx.warn(
                "Mojo joystick forwardLock has no exact FCL equivalent; use FCL rocker sneak setting",
                strict,
                once = true,
            )
        }
        return CcJson.obj(
            "id" to CcJson.str(ctx.fclId()),
            "baseInfo" to makeBaseInfoFromDynamic(joystick, width, height).apply {
                addProperty("visibilityType", "IN_GAME")
            },
            "event" to CcJson.obj(
                "upKeycode" to carr(CcJson.inum(17L)),      // FCL KEY_W
                "downKeycode" to carr(CcJson.inum(31L)),    // FCL KEY_S
                "leftKeycode" to carr(CcJson.inum(30L)),    // FCL KEY_A
                "rightKeycode" to carr(CcJson.inum(32L)),   // FCL KEY_D
                "followOption" to CcJson.str(
                    if (boolOr(joystick.opt("absolute"), false)) "CENTER_FOLLOW" else "FIXED",
                ),
                "sneak" to CcJson.bool(true),
                "sneakKeycode" to CcJson.inum(42L),         // FCL KEY_LEFTSHIFT
            ),
            "style" to CcJson.str("Mojo Rocker"),
        )
    }

    private fun styleFor(
        button: JsonObject,
        width: Double,
        height: Double,
        styles: MutableMap<String, JsonObject>,
    ): String {
        val bg = intOr(button.opt("bgColor"), 0x4D000000.toInt())
        val stroke = intOr(button.opt("strokeColor"), -1)
        val strokeWidthDp = num(button.opt("strokeWidth"), 0.0)
        val radiusPercent = num(button.opt("cornerRadius"), 0.0)
        val opacity = num(button.opt("opacity"), 1.0).coerceIn(0.0, 1.0)

        val fill = applyAlpha(bg, opacity)
        val strokeColor = applyAlpha(stroke, opacity)
        // FCL divides strokeWidth and cornerRadius by 10 to obtain dp.
        val fclStroke = (strokeWidthDp * 10.0).roundToInt().coerceIn(0, 200)
        val fclRadius = (min(width, height) / 2.0 * (radiusPercent / 100.0) * 10.0)
            .roundToInt().coerceIn(0, 1000)
        val signature = "$fill:$strokeColor:$fclStroke:$fclRadius"
        val name = "Mojo_" + Integer.toHexString(signature.hashCode())
        if (!styles.containsKey(name)) {
            styles[name] = CcConstants.defaultFclStyle(name).apply {
                addProperty("strokeColor", strokeColor)
                addProperty("strokeWidth", fclStroke)
                addProperty("cornerRadius", fclRadius)
                addProperty("fillColor", fill)
                addProperty("strokeColorPressed", strokeColor)
                addProperty("strokeWidthPressed", fclStroke)
                addProperty("cornerRadiusPressed", fclRadius)
                addProperty("fillColorPressed", fill)
            }
        }
        return name
    }

    // -----------------------------------------------------------------------
    // Geometry & dynamic expressions
    // -----------------------------------------------------------------------

    private fun makeBaseInfoFromDynamic(button: JsonObject, width: Double, height: Double): JsonObject {
        val x = evaluateDynamic(button.opt("dynamicX"), button.opt("x"), width, height, true) ?: 0.0
        val y = evaluateDynamic(button.opt("dynamicY"), button.opt("y"), width, height, false) ?: 0.0
        return makeBaseInfoFromPixels(x, y, width, height, visibilityOf(button))
    }

    private fun makeBaseInfoFromPixels(
        x: Double, y: Double, width: Double, height: Double, visibility: String,
    ): JsonObject {
        val xPermille = (x / max(1.0, REF_W - width) * 1000.0).roundToInt().coerceIn(0, 1000)
        val yPermille = (y / max(1.0, REF_H - height) * 1000.0).roundToInt().coerceIn(0, 1000)
        val wInt = width.roundToInt().coerceIn(10, 1000)
        val hInt = height.roundToInt().coerceIn(10, 1000)
        return CcJson.obj(
            "visibilityType" to CcJson.str(visibility),
            "xPosition" to CcJson.inum(xPermille.toLong()),
            "yPosition" to CcJson.inum(yPermille.toLong()),
            "sizeType" to CcJson.str("ABSOLUTE"),
            "absoluteWidth" to CcJson.inum(wInt.toLong()),
            "absoluteHeight" to CcJson.inum(hInt.toLong()),
            "percentageWidth" to CcJson.obj(
                "reference" to CcJson.str("SCREEN_WIDTH"),
                "size" to CcJson.inum((width / REF_W * 1000.0).roundToInt().coerceIn(10, 1000).toLong()),
            ),
            "percentageHeight" to CcJson.obj(
                "reference" to CcJson.str("SCREEN_HEIGHT"),
                "size" to CcJson.inum((height / REF_H * 1000.0).roundToInt().coerceIn(10, 1000).toLong()),
            ),
        )
    }

    private fun visibilityOf(button: JsonObject): String {
        val inGame = boolOr(button.opt("displayInGame"), true)
        val inMenu = boolOr(button.opt("displayInMenu"), true)
        return when {
            inGame && inMenu -> "ALWAYS"
            inGame -> "IN_GAME"
            inMenu -> "MENU"
            else -> "IN_GAME"
        }
    }

    private fun evaluateDynamic(
        dynamic: JsonElement?,
        legacyRatio: JsonElement?,
        width: Double,
        height: Double,
        isX: Boolean,
    ): Double? {
        val expr = dynamic?.takeIf { it.isJsonPrimitive }?.asString
        if (!expr.isNullOrBlank()) {
            val vars = mapOf(
                "screen_width" to REF_W,
                "screen_height" to REF_H,
                "width" to width,
                "height" to height,
                "margin" to MARGIN,
                "right" to REF_W - width,
                "bottom" to REF_H - height,
                "top" to 0.0,
                "left" to 0.0,
                "preferred_scale" to 100.0,
            )
            val value = ExprEvaluator(expr, vars).evaluate()
            if (value != null && value.isFinite()) return value
        }
        val ratio = numOrNull(legacyRatio) ?: return null
        return ratio * (if (isX) REF_W else REF_H)
    }

    /** Small recursive-descent evaluator for Mojo `dynamicX` / `dynamicY` expressions. */
    private class ExprEvaluator(private val source: String, vars: Map<String, Double>) {
        private val text: String
        private var pos = 0

        init {
            var expanded = source.trim()
            // Replace ${var} and $var with numeric literals. Unknown variables abort evaluation.
            // Escape both braces: Android's java.util.regex.Pattern rejects a bare closing brace.
            val pattern = Regex("\\$\\{([A-Za-z_][A-Za-z0-9_]*)\\}|\\$([A-Za-z_][A-Za-z0-9_]*)")
            val failure = BooleanArray(1)
            expanded = pattern.replace(expanded) { match ->
                val key = match.groupValues[1].ifEmpty { match.groupValues[2] }
                val value = vars[key]
                if (value == null) {
                    failure[0] = true
                    match.value
                } else {
                    value.toString()
                }
            }
            text = if (failure[0]) "" else expanded
        }

        fun evaluate(): Double? {
            if (text.isEmpty()) return null
            val value = parseExpression() ?: return null
            skipSpaces()
            return if (pos == text.length && value.isFinite()) value else null
        }

        private fun parseExpression(): Double? {
            var left = parseTerm() ?: return null
            while (true) {
                skipSpaces()
                val op = pos
                if (op >= text.length || (text[op] != '+' && text[op] != '-')) break
                pos++
                val right = parseTerm() ?: return null
                left = if (text[op] == '+') left + right else left - right
            }
            return left
        }

        private fun parseTerm(): Double? {
            var left = parseUnary() ?: return null
            while (true) {
                skipSpaces()
                val op = pos
                if (op >= text.length || (text[op] != '*' && text[op] != '/')) break
                pos++
                val right = parseUnary() ?: return null
                if (text[op] == '/' && right == 0.0) return null
                left = if (text[op] == '*') left * right else left / right
            }
            return left
        }

        private fun parseUnary(): Double? {
            skipSpaces()
            if (pos < text.length && text[pos] == '-') {
                pos++
                return parseUnary()?.let { -it }
            }
            if (pos < text.length && text[pos] == '+') {
                pos++
                return parseUnary()
            }
            return parsePrimary()
        }

        private fun parsePrimary(): Double? {
            skipSpaces()
            if (pos >= text.length) return null
            if (text[pos] == '(') {
                pos++
                val value = parseExpression() ?: return null
                skipSpaces()
                if (pos >= text.length || text[pos] != ')') return null
                pos++
                return value
            }
            val start = pos
            while (pos < text.length && (text[pos].isDigit() || text[pos] == '.')) pos++
            if (pos == start) return null
            return text.substring(start, pos).toDoubleOrNull()
        }

        private fun skipSpaces() {
            while (pos < text.length && text[pos].isWhitespace()) pos++
        }
    }

    // -----------------------------------------------------------------------
    // Small JSON helpers (independent of Android / CcUtils)
    // -----------------------------------------------------------------------

    private fun drawerOrientation(value: JsonElement?): Int {
        val s = value?.takeIf { it.isJsonPrimitive }?.asString
        return when (s) {
            "DOWN" -> ORIENT_DOWN
            "LEFT" -> ORIENT_LEFT
            "UP" -> ORIENT_UP
            "RIGHT" -> ORIENT_RIGHT
            "FREE" -> ORIENT_FREE
            else -> intOr(value) ?: ORIENT_LEFT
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

    private fun intOr(value: JsonElement?, fallback: Int = 0): Int = numOrNull(value)?.roundToInt() ?: fallback

    private fun boolOr(value: JsonElement?, fallback: Boolean): Boolean {
        if (value == null || !value.isJsonPrimitive || !value.asJsonPrimitive.isBoolean) return fallback
        return value.asBoolean
    }

    private fun applyAlpha(argb: Int, opacity: Double): Long {
        val alpha = ((argb ushr 24) and 0xFF)
        val scaled = (alpha * opacity).roundToInt().coerceIn(0, 255)
        val unsigned = ((argb and 0x00FFFFFF) or (scaled shl 24)).toLong() and 0xFFFFFFFFL
        return if (unsigned >= 0x80000000L) unsigned - 0x100000000L else unsigned
    }
}
