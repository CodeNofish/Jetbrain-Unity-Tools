package cool.nofish.unitytools.actions

import com.intellij.openapi.actionSystem.ActionUpdateThread
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.diagnostic.logger
import com.intellij.openapi.ui.Messages
import cool.nofish.unitytools.UnityToolsMessageBundle
import cool.nofish.unitytools.settings.TyporaLocator
import cool.nofish.unitytools.settings.UnityToolsSettingsState

class OpenWithTyporaAction : AnAction() {
    override fun getActionUpdateThread(): ActionUpdateThread = ActionUpdateThread.BGT

    override fun update(e: AnActionEvent) {
        val files = e.getData(CommonDataKeys.VIRTUAL_FILE_ARRAY)
        e.presentation.isEnabledAndVisible = !files.isNullOrEmpty()
    }

    override fun actionPerformed(e: AnActionEvent) {
        val files = e.getData(CommonDataKeys.VIRTUAL_FILE_ARRAY) ?: return
        val executable = TyporaLocator.resolve(UnityToolsSettingsState.getInstance().typoraPath)
        if (executable == null) {
            Messages.showWarningDialog(
                e.project,
                UnityToolsMessageBundle.message("action.UnityTools.OpenWithTypora.notFound.message"),
                UnityToolsMessageBundle.message("action.UnityTools.OpenWithTypora.notFound.title")
            )
            return
        }

        try {
            ProcessBuilder(listOf(executable) + files.map { it.path }).start()
        } catch (ex: Exception) {
            LOG.warn("Failed to start Typora: $executable", ex)
            Messages.showErrorDialog(
                e.project,
                UnityToolsMessageBundle.message("action.UnityTools.OpenWithTypora.failed.message", ex.message ?: ""),
                UnityToolsMessageBundle.message("action.UnityTools.OpenWithTypora.failed.title")
            )
        }
    }

    companion object {
        private val LOG = logger<OpenWithTyporaAction>()
    }
}
