package cool.nofish.unitytools.actions

import com.intellij.openapi.actionSystem.ActionUpdateThread
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.progress.ProcessCanceledException
import com.intellij.openapi.progress.ProgressIndicator
import com.intellij.openapi.progress.ProgressManager
import com.intellij.openapi.progress.Task
import com.intellij.openapi.ui.Messages
import cool.nofish.unitytools.UnityToolsMessageBundle
import cool.nofish.unitytools.cloc.ClocAnalyzer
import cool.nofish.unitytools.cloc.ClocResult
import cool.nofish.unitytools.settings.UnityToolsSettingsState
import cool.nofish.unitytools.ui.ClocResultDialog

class ClocAction : AnAction() {
    override fun getActionUpdateThread(): ActionUpdateThread = ActionUpdateThread.BGT

    override fun update(e: AnActionEvent) {
        val files = e.getData(CommonDataKeys.VIRTUAL_FILE_ARRAY)
        e.presentation.isEnabledAndVisible =
            UnityToolsSettingsState.getInstance().clocActionEnabled && !files.isNullOrEmpty()
    }

    override fun actionPerformed(e: AnActionEvent) {
        val files = e.getData(CommonDataKeys.VIRTUAL_FILE_ARRAY)?.toList() ?: return
        val project = e.project ?: return

        val result = ProgressManager.getInstance().run(object : Task.WithResult<ClocResult?, Exception>(
            project,
            UnityToolsMessageBundle.message("cloc.progress"),
            true
        ) {
            override fun compute(indicator: ProgressIndicator): ClocResult? =
                try {
                    ClocAnalyzer(indicator).analyze(files)
                } catch (_: ProcessCanceledException) {
                    null
                }
        })

        if (result == null) return
        if (result.totalFiles == 0) {
            Messages.showInfoMessage(
                project,
                UnityToolsMessageBundle.message("cloc.empty"),
                UnityToolsMessageBundle.message("cloc.dialog.title")
            )
        } else {
            ClocResultDialog(project, result).show()
        }
    }
}
