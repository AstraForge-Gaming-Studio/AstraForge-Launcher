package com.tungsten.fcl.ui.controller

import android.content.Context
import android.content.Intent
import android.graphics.RectF
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.core.content.FileProvider
import com.google.gson.GsonBuilder
import com.mio.util.LayoutConverter
import com.mio.util.getScreenHeight
import com.mio.util.getScreenWidth
import com.mio.util.showErrorDialog
import com.mio.util.showItemSelectionDialog
import com.tungsten.fcl.R
import com.tungsten.fcl.activity.ControllerActivity
import com.tungsten.fcl.activity.MainActivity
import com.tungsten.fcl.control.EditViewDialog
import com.tungsten.fcl.control.data.BaseInfoData
import com.tungsten.fcl.control.data.ButtonStyles
import com.tungsten.fcl.control.data.ControlButtonData
import com.tungsten.fcl.control.data.ControlViewGroup
import com.tungsten.fcl.control.data.CustomControl
import com.tungsten.fcl.databinding.PageControllerManagerBinding
import com.tungsten.fcl.setting.Controller
import com.tungsten.fcl.setting.Controllers
import com.tungsten.fcl.ui.UIManager
import com.tungsten.fclauncher.utils.FCLPath
import com.tungsten.fclcore.task.Schedulers
import com.tungsten.fclcore.task.Task
import com.tungsten.fclcore.util.Logging
import com.tungsten.fclcore.util.function.ExceptionalConsumer
import com.tungsten.fclcore.util.function.ExceptionalRunnable
import com.tungsten.fclcore.util.io.FileUtils
import com.tungsten.fcllibrary.component.ui.FCLPage
import com.tungsten.fcllibrary.ui.ProgressDialog
import com.tungsten.fcllibrary.util.ConvertUtils
import java.io.File
import java.io.IOException
import java.util.UUID
import java.util.logging.Level
import com.mio.util.getMimeType

/**
 * 控制布局管理页：左侧布局列表 + 右侧布局信息。
 * 列表选择、信息修改均通过回调直接刷新右侧信息与列表，不使用 fakefx property。
 */
class ControllerManagePage(context: Context, id: Int) :
    FCLPage(context, id, R.layout.page_controller_manager), View.OnClickListener {

    /** 当前选中的布局 */
    var selectedController: Controller? = null
        private set

    private var binding: PageControllerManagerBinding =
        PageControllerManagerBinding.bind(contentView)
    private lateinit var adapter: EditableControllerListAdapter

    init {
        Controllers.addCallback(::setup)
    }

    private fun setup() {
        // 校验选中项：列表为空则清空，不在列表中则选第一个
        val controllers = Controllers.getControllers()
        selectedController = when {
            controllers.isEmpty() -> null
            controllers.contains(selectedController) -> selectedController
            else -> controllers[0]
        }

        binding.importController.setOnClickListener(this)
        binding.createController.setOnClickListener(this)
        binding.downloadController.setOnClickListener(this)
        binding.upload.setOnClickListener(this)
        binding.share.setOnClickListener(this)
        binding.copyController.setOnClickListener(this)
        binding.editInfo.setOnClickListener(this)
        binding.addButton.setOnClickListener(this)
        binding.editController.setOnClickListener(this)

        adapter = EditableControllerListAdapter(
            context,
            controllers,
            getSelected = { selectedController },
            onSelect = { controller ->
                selectedController = controller
                refreshInfo()
                adapter.notifyDataSetChanged()
            },
            onDelete = ::removeController
        )
        binding.controllerList.adapter = adapter

        refreshInfo()

        binding.progress.visibility = View.GONE
    }

    /** 用选中布局的信息刷新右侧显示 */
    private fun refreshInfo() {
        val controller = selectedController
        binding.infoLayout.visibility = if (controller == null) View.GONE else View.VISIBLE
        binding.name.text = controller?.name.orEmpty()
        binding.version.text = controller?.version.orEmpty()
        binding.author.text = controller?.author.orEmpty()
        binding.description.text = controller?.description.orEmpty()
    }

    fun addController(controller: Controller) {
        Schedulers.androidUIThread().execute {
            Controllers.addController(controller)
            selectedController = controller
            refreshInfo()
            adapter.notifyDataSetChanged()
        }
    }

    fun removeController(controller: Controller) {
        Schedulers.androidUIThread().execute {
            Controllers.removeControllers(controller)
            if (controller == selectedController) {
                selectedController = null
            }
            refreshInfo()
            adapter.notifyDataSetChanged()
        }
    }

    fun changeControllerInfo(old: Controller, newValue: Controller) {
        old.name = newValue.name
        old.version = newValue.version
        old.versionCode = newValue.versionCode
        old.author = newValue.author
        old.description = newValue.description
        if (old.id != newValue.id) {
            try {
                old.changeId(newValue.id)
            } catch (e: IOException) {
                Logging.LOG.log(Level.SEVERE, "Failed to change controller id!", e.message)
            }
        }
        old.saveToDisk()
        refreshInfo()
        adapter.notifyDataSetChanged()
    }

    /** 复制当前布局：补全按键数据后克隆（自带随机新 id），弹信息编辑框确认后加入列表 */
    private fun copyController() {
        val source = selectedController ?: return
        // 轻量对象按键数据未加载，clone 只能带走内存数据且副本没有源文件可补，须先补全
        Task.runAsync(Schedulers.io(), ExceptionalRunnable<Exception> { source.ensureAllLoaded() })
            .thenRunAsync(
                Schedulers.androidUIThread(),
                ExceptionalRunnable<Exception> {
                    val copy = source.clone()
                    ControllerInfoDialog(
                        context,
                        copy,
                        { info ->
                            copy.name = info.name
                            copy.version = info.version
                            copy.versionCode = info.versionCode
                            copy.author = info.author
                            copy.description = info.description
                            addController(copy)
                        },
                        R.string.control_copy
                    ).show()
                }
            ).start()
    }

    /** Main-page quick add: reuse the game editor, but save to the selected group directly. */
    private fun addButton() {
        val controller = selectedController ?: return
        val groups = controller.viewGroups()
        if (groups.isEmpty()) {
            Toast.makeText(context, R.string.controller_add_button_no_group, Toast.LENGTH_SHORT).show()
            return
        }
        if (!ButtonStyles.isInitialized()) {
            ButtonStyles.init()
        }
        if (groups.size == 1) {
            showNewButtonEditor(controller, groups[0])
        } else {
            showItemSelectionDialog(
                context,
                context.getString(R.string.controller_add_button_hint),
                groups.map { it.name },
                true
            ) { index, _ ->
                showNewButtonEditor(controller, groups[index])
            }
        }
    }

    private fun showNewButtonEditor(controller: Controller, group: ControlViewGroup) {
        fun showEditor() {
            val data = ControlButtonData(UUID.randomUUID().toString())
            val initial = findFreePosition(group, data.baseInfo)
            data.baseInfo.xPosition = initial.first
            data.baseInfo.yPosition = initial.second
            val editor = EditViewDialog(
                context,
                data,
                null,
                object : EditViewDialog.Callback {
                    override fun onPositive(view: CustomControl) {
                        val button = view as ControlButtonData
                        // If only the size changed, move the new button to a free slot too.
                        if (button.baseInfo.xPosition == initial.first &&
                            button.baseInfo.yPosition == initial.second
                        ) {
                            val free = findFreePosition(group, button.baseInfo)
                            button.baseInfo.xPosition = free.first
                            button.baseInfo.yPosition = free.second
                        }
                        group.viewData.addButton(button)
                        controller.saveToDisk()
                        Toast.makeText(
                            context,
                            R.string.controller_add_button_added,
                            Toast.LENGTH_LONG
                        ).show()
                    }

                    override fun onClone(view: CustomControl) {
                        // Quick add has no clone action; use the full editor for that.
                    }
                },
                false
            )
            editor.show()
        }

        if (group.isDataLoaded()) {
            showEditor()
            return
        }
        val progress = ProgressDialog(context)
        progress.show()
        Controllers.loadViewGroup(controller, group, object : Controllers.ViewGroupLoadCallback {
            override fun onLoaded(viewGroup: ControlViewGroup) {
                progress.dismiss()
                showEditor()
            }

            override fun onFailed(e: Throwable) {
                progress.dismiss()
                Logging.LOG.log(Level.WARNING, "Failed to load view group ${group.id}", e)
                Toast.makeText(context, R.string.edit_view_group_load_failed, Toast.LENGTH_SHORT).show()
            }
        })
    }

    /** Pick a nearby free position using the same pixel geometry as ControlButton/ControlDirection. */
    private fun findFreePosition(group: ControlViewGroup, base: BaseInfoData): Pair<Int, Int> {
        val existing = group.viewData.buttonList().map {
            controlRect(it.baseInfo, false, it.baseInfo.xPosition, it.baseInfo.yPosition)
        } + group.viewData.directionList().map {
            controlRect(it.baseInfo, true, it.baseInfo.xPosition, it.baseInfo.yPosition)
        }
        val candidates = (0..1000 step 100).flatMap { x ->
            (0..1000 step 100).map { y -> x to y }
        }.sortedBy { (x, y) ->
            val dx = x - 500
            val dy = y - 500
            dx * dx + dy * dy
        }
        for ((x, y) in candidates) {
            val candidate = controlRect(base, false, x, y)
            if (existing.none { overlapsWithGap(candidate, it) }) {
                return x to y
            }
        }
        // A very crowded layout may have no grid slot; retain the useful center default.
        return 500 to 500
    }

    private fun controlRect(
        base: BaseInfoData,
        direction: Boolean,
        xPosition: Int,
        yPosition: Int,
    ): RectF {
        val screenWidth = getScreenWidth()
        val screenHeight = getScreenHeight()
        val width: Int
        val height: Int
        if (base.sizeType == BaseInfoData.SizeType.ABSOLUTE) {
            width = ConvertUtils.dip2px(context, base.absoluteWidth.toFloat())
            height = if (direction) width else ConvertUtils.dip2px(context, base.absoluteHeight.toFloat())
        } else {
            val widthSize = base.percentageWidth
            width = percentagePixels(
                widthSize.size,
                widthSize.reference == BaseInfoData.PercentageSize.Reference.SCREEN_WIDTH,
                screenWidth,
                screenHeight,
            )
            height = if (direction) {
                width
            } else {
                val heightSize = base.percentageHeight
                percentagePixels(
                    heightSize.size,
                    heightSize.reference == BaseInfoData.PercentageSize.Reference.SCREEN_WIDTH,
                    screenWidth,
                    screenHeight,
                )
            }
        }
        val x = Math.round((screenWidth - width) * (xPosition / 1000f))
        val y = Math.round((screenHeight - height) * (yPosition / 1000f))
        return RectF(x.toFloat(), y.toFloat(), (x + width).toFloat(), (y + height).toFloat())
    }

    private fun percentagePixels(
        size: Int,
        useScreenWidth: Boolean,
        screenWidth: Int,
        screenHeight: Int,
    ): Int {
        val reference = if (useScreenWidth) screenWidth else screenHeight
        return (reference * (size / 1000f)).toInt()
    }

    private fun overlapsWithGap(a: RectF, b: RectF): Boolean {
        val gap = ConvertUtils.dip2px(context, 2f).toFloat()
        return a.left < b.right + gap && a.right > b.left - gap &&
            a.top < b.bottom + gap && a.bottom > b.top - gap
    }

    override fun onClick(view: View) {
        when (view) {
            binding.importController -> importController()
            binding.createController -> ControllerInfoDialog(
                context,
                true,
                Controller(""),
                ::addController
            ).show()

            binding.downloadController -> UIManager.instance.controllerUI.showPage(1)
            binding.upload -> {
                val page = ControllerUploadPage(
                    context,
                    PAGE_ID_TEMP,
                    selectedController!!
                )
                UIManager.instance.controllerUI.showTempPage(page)
            }

            binding.share -> shareController()
            binding.copyController -> copyController()
            binding.addButton -> addButton()
            binding.editInfo -> ControllerInfoDialog(
                context,
                false,
                selectedController
            ) { controller ->
                changeControllerInfo(selectedController!!, controller)
            }.show()

            binding.editController -> {
                val intent = Intent(context, ControllerActivity::class.java)
                val bundle = Bundle()
                bundle.putString("controller", selectedController!!.id)
                intent.putExtras(bundle)
                activity.startActivity(intent)
            }
        }
    }

    /** 外部布局转换失败：错误弹窗用转换失败文案并携带转换器错误串 */
    private class LayoutConvertFailedException(val error: String) : Exception(error)

    private enum class ImportedFormat { FCL, ZL2, POJAV }

    private fun importController() {
        MainActivity.getInstance().fileLauncher.launchSingleSelection(
            null,
            arrayListOf(".json")
        ) { files ->
            if (files == null) return@launchSingleSelection
            // Match the renderer's screen dimensions (including DisplayUtil root-size overrides).
            val displayMetrics = context.resources.displayMetrics
            // 导入含拷贝/外部布局转换/解析等耗时步骤，弹进度框提示，结束时在 whenComplete 关闭
            val dialog = ProgressDialog(context)
            // 拷贝/识别转换/完整解析都在后台执行，回调本身在主线程，大文件导入不能阻塞主线程（ANR）
            Task.supplyAsync {
                var content = FileUtils.readText(files[0].toFile(activity, File(FCLPath.CACHE_DIR)))
                // 导入时自动识别 ZalithLauncher2 / PojavLauncher / MojoLauncher 布局并转换为 FCL 格式
                var format = ImportedFormat.FCL
                val isZl2 = LayoutConverter.isZl2Layout(content)
                val isPojav = !isZl2 && LayoutConverter.isPojavLayout(content)
                if (isZl2 || isPojav) {
                    val tag = if (isZl2) "zl2" else "pojav"
                    val input = File(FCLPath.CACHE_DIR, "import_${tag}_" + System.currentTimeMillis() + ".json")
                    val output = File(FCLPath.CACHE_DIR, "import_${tag}_converted.json")
                    try {
                        input.writeText(content, Charsets.UTF_8)
                        val error = if (isZl2) {
                            LayoutConverter.convertZl2ToFcl(input, output)
                        } else {
                            LayoutConverter.convertPojavToFcl(
                                input,
                                output,
                                getScreenWidth().toDouble(),
                                getScreenHeight().toDouble(),
                                displayMetrics.density.toDouble(),
                            )
                        }
                        if (error != null) {
                            throw LayoutConvertFailedException(error)
                        }
                        content = FileUtils.readText(output)
                        format = if (isZl2) ImportedFormat.ZL2 else ImportedFormat.POJAV
                    } finally {
                        input.delete()
                        output.delete()
                    }
                }
                val controller = GsonBuilder().setPrettyPrinting().create()
                    .fromJson(content, Controller::class.java)
                Pair(controller, format)
            }.thenAcceptAsync(
                Schedulers.androidUIThread(),
                ExceptionalConsumer { result ->
                    val (controller, format) = result
                    if (controller.name == "Error") {
                        Toast.makeText(
                            context,
                            context.getString(R.string.control_import_failed),
                            Toast.LENGTH_SHORT
                        ).show()
                    } else {
                        addController(controller)
                        val messageRes = when (format) {
                            ImportedFormat.ZL2 -> R.string.control_import_zl2_converted
                            ImportedFormat.POJAV -> R.string.control_import_pojav_converted
                            ImportedFormat.FCL -> 0
                        }
                        if (messageRes != 0) {
                            Toast.makeText(
                                context,
                                context.getString(messageRes),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
            ).whenComplete(
                Schedulers.androidUIThread()
            ) { exception ->
                dialog.dismiss()
                if (exception is LayoutConvertFailedException) {
                    showErrorDialog(
                        context,
                        context.getString(R.string.control_convert_failed) + "\n" + exception.error
                    )
                } else if (exception != null) {
                    showErrorDialog(
                        context,
                        context.getString(R.string.control_import_failed) + "\n" + exception.message
                    )
                    Logging.LOG.log(Level.SEVERE, "Failed to import controller", exception)
                }
            }.start()
        }
    }

    private fun shareController() {
        showItemSelectionDialog(
            context,
            context.getString(R.string.control_share_choose),
            listOf(
                context.getString(R.string.control_share_direct),
                context.getString(R.string.control_share_zl2),
                context.getString(R.string.control_share_pojav)
            ),
            true
        ) { _: Int, selected: String ->
            when (selected) {
                context.getString(R.string.control_share_direct) -> shareDirect()
                context.getString(R.string.control_share_zl2) -> shareAsZl2()
                context.getString(R.string.control_share_pojav) -> shareAsPojav()
            }
        }
    }

    /** 直接分享原始 FCL 控制布局 JSON 文件 */
    private fun shareDirect() {
        val file = File(FCLPath.CONTROLLER_DIR, selectedController!!.fileName)
        shareFile(file, R.string.control_share, getMimeType(file.absolutePath))
    }

    /** 转换为 ZL2 格式后分享 */
    private fun shareAsZl2() {
        if (!LayoutConverter.isSupported()) {
            Toast.makeText(context, R.string.control_convert_unsupported, Toast.LENGTH_LONG).show()
            return
        }
        val dialog = ProgressDialog(context)
        dialog.show()
        val controller = selectedController!!
        val input = File(FCLPath.CONTROLLER_DIR, controller.fileName)
        // 输出到公共目录 AFL/share/，便于文件管理器定位
        val output = File(FCLPath.SHARE_DIR, controller.id + "_zl2.json")
        output.delete()
        Task.supplyAsync {
            LayoutConverter.convertFclToZl2(input, output)
        }.thenAcceptAsync(
            Schedulers.androidUIThread(),
            ExceptionalConsumer { error ->
                if (error == null) {
                    shareFile(output, R.string.control_share_zl2_title, "application/json")
                } else {
                    showErrorDialog(
                        context,
                        context.getString(R.string.control_convert_failed) + "\n" + error
                    )
                }
            }
        ).whenComplete(
            Schedulers.androidUIThread()
        ) { exception ->
            dialog.dismiss()
            if (exception != null) {
                Logging.LOG.log(Level.SEVERE, "Failed to convert controller to ZL2", exception)
                showErrorDialog(
                    context,
                    context.getString(R.string.control_convert_failed) + "\n" + exception.message
                )
            }
        }.start()
    }

    /** 转换为 Mojo/Pojav 格式后分享 */
    private fun shareAsPojav() {
        val dialog = ProgressDialog(context)
        dialog.show()
        val controller = selectedController!!
        val input = File(FCLPath.CONTROLLER_DIR, controller.fileName)
        val output = File(FCLPath.SHARE_DIR, controller.id + "_mojo.json")
        val displayMetrics = context.resources.displayMetrics
        output.delete()
        Task.supplyAsync {
            LayoutConverter.convertFclToPojav(
                input,
                output,
                getScreenWidth().toDouble(),
                getScreenHeight().toDouble(),
                displayMetrics.density.toDouble(),
            )
        }.thenAcceptAsync(
            Schedulers.androidUIThread(),
            ExceptionalConsumer { error ->
                if (error == null) {
                    shareFile(output, R.string.control_share_pojav_title, "application/json")
                } else {
                    showErrorDialog(
                        context,
                        context.getString(R.string.control_convert_failed) + "\n" + error
                    )
                }
            }
        ).whenComplete(
            Schedulers.androidUIThread()
        ) { exception ->
            dialog.dismiss()
            if (exception != null) {
                Logging.LOG.log(Level.SEVERE, "Failed to convert controller to Mojo", exception)
                showErrorDialog(
                    context,
                    context.getString(R.string.control_convert_failed) + "\n" + exception.message
                )
            }
        }.start()
    }

    /** 通过系统分享面板分享指定文件 */
    private fun shareFile(file: File, chooserTitleRes: Int, mimeType: String) {
        val intent = Intent(Intent.ACTION_SEND)
        val uri = FileProvider.getUriForFile(
            context,
            context.getString(R.string.file_browser_provider),
            file
        )
        intent.type = mimeType
        intent.putExtra(Intent.EXTRA_STREAM, uri)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        intent.addCategory(Intent.CATEGORY_DEFAULT)
        activity.startActivity(Intent.createChooser(intent, context.getString(chooserTitleRes)))
    }
}
