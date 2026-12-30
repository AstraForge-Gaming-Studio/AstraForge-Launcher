package com.mio.controlconverter

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.roundToInt

/** Regression tests for PojavLauncher / MojoLauncher -> FCL control layout import. */
class PojavControlConverterTest {

    private fun loadRes(name: String): String =
        javaClass.getResourceAsStream("/controlconverter/$name")!!
            .readBytes().toString(Charsets.UTF_8)

    private fun findButton(root: JsonObject, label: String): JsonObject? {
        for (group in root.optArr("viewGroups") ?: return null) {
            val buttons = group.asJsonObject.optObj("viewData")?.optArr("buttonList") ?: continue
            val match = buttons.map { it.asJsonObject }
                .firstOrNull { CcJson.toStringV(it.opt("text")) == label }
            if (match != null) return match
        }
        return null
    }

    private fun pressCodes(button: JsonObject): List<Long> =
        button.optObj("event")!!.optObj("pressEvent")!!.optArr("outputKeycodes")!!
            .map { it.asLong }

    private fun layoutWithDynamicPosition(dynamicX: String, dynamicY: String): JsonObject =
        CcJson.obj(
            "mControlDataList" to carr(
                CcJson.obj(
                    "name" to CcJson.str("PRI"),
                    "keycodes" to carr(CcJson.inum(51L)),
                    "width" to CcJson.pyNum(50.0),
                    "height" to CcJson.pyNum(50.0),
                    "dynamicX" to CcJson.str(dynamicX),
                    "dynamicY" to CcJson.str(dynamicY),
                )
            )
        )

    @Test
    fun detectsMojoLayout() {
        val text = loadRes("mojo_sample_layout.json")
        assertTrue(CcConverter.isPojavLayout(text))
        assertFalse(CcConverter.isZl2Layout(text))
        assertFalse(CcConverter.isFclLayout(text))
        assertEquals("pojav", CcConverter.detectFormat(CcJson.loadJson(text)))
    }

    @Test
    fun convertsAndroidKeycodesAndSpecialButtons() {
        val result = CcConverter.convertPojavToFcl(CcJson.loadJson(loadRes("mojo_sample_layout.json")))
        assertEquals(21L, result.opt("controllerVersion")?.asLong)

        // Android KeyEvent -> FCL Linux keycodes
        assertEquals(listOf(17L), pressCodes(findButton(result, "W")!!))      // KEYCODE_W (51)
        assertEquals(listOf(57L), pressCodes(findButton(result, "Jump")!!))   // KEYCODE_SPACE (62)
        assertEquals(listOf(42L), pressCodes(findButton(result, "Sneak")!!))  // KEYCODE_SHIFT_LEFT (59)
        assertEquals(listOf(61L), pressCodes(findButton(result, "Debug")!!))  // KEYCODE_F3 (133)

        // Sneak isToggle -> FCL autoKeep
        assertTrue(
            findButton(result, "Sneak")!!.optObj("event")!!.optObj("pressEvent")!!
                .opt("autoKeep")?.asBoolean == true
        )
        // W is in-game only
        assertEquals(
            "IN_GAME",
            findButton(result, "W")!!.optObj("baseInfo")!!.opt("visibilityType")?.asString,
        )

        // Special mouse buttons
        assertEquals(listOf(1000L), pressCodes(findButton(result, "PRI")!!))
        assertEquals(listOf(1002L), pressCodes(findButton(result, "SEC")!!))
        // Special launcher actions
        assertTrue(
            findButton(result, "Keyboard")!!.optObj("event")!!.optObj("pressEvent")!!
                .opt("input")?.asBoolean == true
        )
        assertTrue(
            findButton(result, "Menu")!!.optObj("event")!!.optObj("pressEvent")!!
                .opt("openMenu")?.asBoolean == true
        )
    }

    @Test
    fun evaluatesDynamicPositionsAndConvertsSizesToDp() {
        val result = CcConverter.convertPojavToFcl(CcJson.loadJson(loadRes("mojo_sample_layout.json")))
        val pri = findButton(result, "PRI")!!.optObj("baseInfo")!!
        assertEquals("ABSOLUTE", pri.opt("sizeType")?.asString)
        assertEquals(60L, pri.opt("absoluteWidth")?.asLong)
        assertEquals(60L, pri.opt("absoluteHeight")?.asLong)
        assertEquals(0L, pri.opt("xPosition")?.asLong)
        assertEquals(0L, pri.opt("yPosition")?.asLong)

        // SEC: dynamicX = 0.95*960 - 55 = 857, dynamicY = 0.9*540 - 55 = 431
        val sec = findButton(result, "SEC")!!.optObj("baseInfo")!!
        val expectedX = (857.0 / (960.0 - 55.0) * 1000.0).roundToInt().toLong()
        val expectedY = (431.0 / (540.0 - 55.0) * 1000.0).roundToInt().toLong()
        assertEquals(expectedX, sec.opt("xPosition")?.asLong)
        assertEquals(expectedY, sec.opt("yPosition")?.asLong)
    }

    @Test
    fun evaluatesBracedAndShortDynamicVariableSyntax() {
        val text = loadRes("mojo_sample_layout.json")
            .replace("${'$'}{screen_width}", "${'$'}screen_width")
            .replace("${'$'}{screen_height}", "${'$'}screen_height")
        val result = CcConverter.convertPojavToFcl(CcJson.loadJson(text))

        val pri = findButton(result, "PRI")!!.optObj("baseInfo")!!
        assertEquals(0L, pri.opt("xPosition")?.asLong)
        assertEquals(0L, pri.opt("yPosition")?.asLong)

        // The remaining ${...} expressions and the new $... forms must share one evaluator path.
        val sec = findButton(result, "SEC")!!.optObj("baseInfo")!!
        val expectedX = (857.0 / (960.0 - 55.0) * 1000.0).roundToInt().toLong()
        val expectedY = (431.0 / (540.0 - 55.0) * 1000.0).roundToInt().toLong()
        assertEquals(expectedX, sec.opt("xPosition")?.asLong)
        assertEquals(expectedY, sec.opt("yPosition")?.asLong)
    }

    @Test
    fun convertsDrawerToHiddenViewGroupWithToggleBinding() {
        val result = CcConverter.convertPojavToFcl(CcJson.loadJson(loadRes("mojo_sample_layout.json")))
        val groups = result.optArr("viewGroups")!!
        assertEquals(2, groups.size())
        val drawerGroup = groups[0].asJsonObject
        assertEquals("INVISIBLE", drawerGroup.opt("visibility")?.asString)
        val drawerId = drawerGroup.opt("id")?.asString
        assertNotNull(drawerId)

        val toggle = findButton(result, "Items")!!
        val binds = toggle.optObj("event")!!.optObj("pressEvent")!!.optArr("bindViewGroup")!!
        assertEquals(listOf(drawerId), binds.map { it.asString })

        // Sub-buttons: multi-key (E + right click) and RIGHT orientation offsets
        val subButtons = drawerGroup.optObj("viewData")!!.optArr("buttonList")!!.map { it.asJsonObject }
        assertEquals(2, subButtons.size)
        assertEquals(listOf(18L, 1002L), pressCodes(subButtons[0]))
        assertEquals(listOf(16L, 1002L), pressCodes(subButtons[1]))
        assertTrue(
            subButtons[0].optObj("event")!!.opt("swipable")?.asBoolean == true
        )
        // Mojo's current margin is 2dp: first offset = 480 + (50 + 2) = 532dp.
        val expectedX = (532.0 / (960.0 - 50.0) * 1000.0).roundToInt().toLong()
        assertEquals(expectedX, subButtons[0].optObj("baseInfo")!!.opt("xPosition")?.asLong)
    }

    @Test
    fun convertsJoystickToFclRocker() {
        val result = CcConverter.convertPojavToFcl(CcJson.loadJson(loadRes("mojo_sample_layout.json")))
        val mainGroup = result.optArr("viewGroups")!![1].asJsonObject
        val directions = mainGroup.optObj("viewData")!!.optArr("directionList")!!
        assertEquals(1, directions.size())
        val dir = directions[0].asJsonObject
        assertEquals("Mojo Rocker", dir.opt("style")?.asString)
        assertEquals(listOf(17L), dir.optObj("event")!!.optArr("upKeycode")!!.map { it.asLong })
        assertEquals(listOf(31L), dir.optObj("event")!!.optArr("downKeycode")!!.map { it.asLong })
        assertEquals(listOf(30L), dir.optObj("event")!!.optArr("leftKeycode")!!.map { it.asLong })
        assertEquals(listOf(32L), dir.optObj("event")!!.optArr("rightKeycode")!!.map { it.asLong })
        assertEquals("FIXED", dir.optObj("event")!!.opt("followOption")?.asString)

        val styles = result.optArr("directionStyles")!!.map { it.asJsonObject }
        assertTrue(styles.any {
            it.opt("name")?.asString == "Mojo Rocker" && it.opt("styleType")?.asString == "ROCKER"
        })
    }

    @Test
    fun usesDeviceMetricsForDynamicPositions() {
        val layout = layoutWithDynamicPosition(
            "${'$'}{margin}",
            "${'$'}{screen_height} - ${'$'}{margin} * 3 - ${'$'}{height} * 3",
        )
        val result = CcConverter.convertPojavToFcl(
            layout,
            screenWidthPx = 1920.0,
            screenHeightPx = 1080.0,
            density = 3.0,
        )
        val base = findButton(result, "PRI")!!.optObj("baseInfo")!!

        // 2dp margin = 6px; y = 1080 - 6*3 - 150*3 = 612px.
        assertEquals(3L, base.opt("xPosition")?.asLong)
        assertEquals(658L, base.opt("yPosition")?.asLong)
    }

    @Test
    fun evaluatesMojoPixelAndDpFunctions() {
        val layout = layoutWithDynamicPosition("dp(px(10))", "px(5)")
        val result = CcConverter.convertPojavToFcl(
            layout,
            screenWidthPx = 1920.0,
            screenHeightPx = 1080.0,
            density = 3.0,
        )
        val base = findButton(result, "PRI")!!.optObj("baseInfo")!!

        // px(10)=30px, dp(30)=10; px(5)=15px.
        assertEquals(6L, base.opt("xPosition")?.asLong)
        assertEquals(16L, base.opt("yPosition")?.asLong)
    }

    @Test
    fun reverseExportUsesDeviceMetricsAndPixelVariables() {
        val fcl = CcJson.obj(
            "viewGroups" to carr(
                CcJson.obj(
                    "visibility" to CcJson.str("VISIBLE"),
                    "viewData" to CcJson.obj(
                        "buttonList" to carr(
                            CcJson.obj(
                                "text" to CcJson.str("Percentage"),
                                "baseInfo" to CcJson.obj(
                                    "sizeType" to CcJson.str("PERCENTAGE"),
                                    "xPosition" to CcJson.inum(500L),
                                    "yPosition" to CcJson.inum(500L),
                                    "percentageWidth" to CcJson.obj(
                                        "reference" to CcJson.str("SCREEN_WIDTH"),
                                        "size" to CcJson.inum(100L),
                                    ),
                                    "percentageHeight" to CcJson.obj(
                                        "reference" to CcJson.str("SCREEN_HEIGHT"),
                                        "size" to CcJson.inum(500L),
                                    ),
                                ),
                            )
                        )
                    ),
                )
            )
        )
        val mojo = CcConverter.convertFclToPojav(
            fcl,
            screenWidthPx = 1920.0,
            screenHeightPx = 1080.0,
            density = 3.0,
        )
        val button = mojo.optArr("mControlDataList")!![0].asJsonObject

        // 1920px / 3 * 10% = 64dp; 1080px / 3 * 50% = 180dp.
        assertEquals(64.0, button.opt("width")!!.asDouble, 0.0)
        assertEquals(180.0, button.opt("height")!!.asDouble, 0.0)
        assertTrue(button.opt("dynamicX")!!.asString.contains("\${width}"))
        assertTrue(button.opt("dynamicY")!!.asString.contains("\${height}"))
        assertFalse(button.opt("dynamicX")!!.asString.contains("960"))
        assertFalse(button.opt("dynamicY")!!.asString.contains("540"))
    }

    @Test
    fun roundTripFclToPojavPreservesKeycodesAndJoystick() {
        val original = CcJson.loadJson(loadRes("mojo_sample_layout.json"))
        val fcl = CcConverter.convertPojavToFcl(original)
        val mojo = CcConverter.convertFclToPojav(fcl)

        assertEquals(9L, mojo.opt("version")?.asLong)
        val mainButtons = mojo.optArr("mControlDataList")!!.map { it.asJsonObject }
        fun codes(label: String): List<Int> = mainButtons
            .first { it.opt("name")?.asString == label }
            .optArr("keycodes")!!.map { it.asInt }

        assertEquals(listOf(51, 0, 0, 0), codes("W"))
        assertEquals(listOf(59, 0, 0, 0), codes("Sneak"))
        assertEquals(listOf(62, 0, 0, 0), codes("Jump"))
        assertEquals(listOf(133, 0, 0, 0), codes("Debug"))
        assertEquals(listOf(-3, 0, 0, 0), codes("PRI"))
        assertEquals(listOf(-4, 0, 0, 0), codes("SEC"))
        assertEquals(listOf(-1, 0, 0, 0), codes("Keyboard"))
        assertEquals(1, mojo.optArr("mJoystickDataList")!!.size())
        assertEquals(1, mojo.optArr("mDrawerDataList")!!.size())
    }

    @Test
    fun supportsRawGlfwKeycodeLayouts() {
        val glfwLayout = CcJson.obj(
            "version" to CcJson.inum(8L),
            "mControlDataList" to carr(
                CcJson.obj(
                    "name" to CcJson.str("GLFW Jump"),
                    "keycodes" to carr(CcJson.inum(32L), CcJson.inum(0L), CcJson.inum(0L), CcJson.inum(0L)),
                    "width" to CcJson.pyNum(50.0),
                    "height" to CcJson.pyNum(50.0),
                    "dynamicX" to CcJson.str("0.5 * ${'$'}{screen_width}"),
                    "dynamicY" to CcJson.str("0.5 * ${'$'}{screen_height}"),
                ),
                CcJson.obj(
                    "name" to CcJson.str("GLFW Sneak"),
                    "keycodes" to carr(CcJson.inum(340L), CcJson.inum(0L), CcJson.inum(0L), CcJson.inum(0L)),
                    "width" to CcJson.pyNum(50.0),
                    "height" to CcJson.pyNum(50.0),
                    "dynamicX" to CcJson.str("0.5 * ${'$'}{screen_width}"),
                    "dynamicY" to CcJson.str("0.5 * ${'$'}{screen_height}"),
                ),
            ),
        )
        val result = CcConverter.convertPojavToFcl(glfwLayout)
        assertEquals(listOf(57L), pressCodes(findButton(result, "GLFW Jump")!!))
        assertEquals(listOf(42L), pressCodes(findButton(result, "GLFW Sneak")!!))
    }
}
