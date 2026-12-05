package cool.nofish.unitytools.actions

import com.intellij.notification.NotificationGroupManager
import com.intellij.notification.NotificationType
import com.intellij.openapi.actionSystem.ActionUpdateThread
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.application.runWriteAction
import com.intellij.openapi.ui.Messages
import com.intellij.openapi.vfs.VfsUtil
import com.intellij.openapi.vfs.VirtualFile
import cool.nofish.unitytools.UnityToolsMessageBundle
import cool.nofish.unitytools.settings.UnityToolsSettingsState

class RemoveMetaFileAction : AnAction() {
    override fun getActionUpdateThread(): ActionUpdateThread = ActionUpdateThread.BGT

    override fun update(e: AnActionEvent) {
        val files = e.getData(CommonDataKeys.VIRTUAL_FILE_ARRAY)
        e.presentation.isEnabledAndVisible =
            UnityToolsSettingsState.getInstance().removeMetaActionEnabled && !files.isNullOrEmpty()
    }

    override fun actionPerformed(e: AnActionEvent) {
        val files = e.getData(CommonDataKeys.VIRTUAL_FILE_ARRAY) ?: return
        val metaFiles = collectMetaFiles(files)

        if (metaFiles.isEmpty()) {
            Messages.showInfoMessage(
                e.project,
                UnityToolsMessageBundle.message("action.UnityTools.RemoveMetaFile.noMeta.message"),
                UnityToolsMessageBundle.message("action.UnityTools.RemoveMetaFile.noMeta.title")
            )
            return
        }

        val preview = metaFiles.take(20).joinToString("\n") { it.path }
        val detailedPreview = if (metaFiles.size > 20) "$preview\n..." else preview
        val confirmed = Messages.showYesNoDialog(
            e.project,
            UnityToolsMessageBundle.message(
                "action.UnityTools.RemoveMetaFile.confirm.message",
                metaFiles.size,
                detailedPreview
            ),
            UnityToolsMessageBundle.message("action.UnityTools.RemoveMetaFile.confirm.title"),
            Messages.getQuestionIcon()
        ) == Messages.YES
        if (!confirmed) return

        var deleted = 0
        runWriteAction {
            for (meta in metaFiles) {
                if (meta.exists()) {
                    meta.delete(this)
                    deleted++
                }
            }
        }

        NotificationGroupManager.getInstance()
            .getNotificationGroup("Unity Tools")
            .createNotification(
                UnityToolsMessageBundle.message("action.UnityTools.RemoveMetaFile.done.title"),
                UnityToolsMessageBundle.message("action.UnityTools.RemoveMetaFile.done.message", deleted),
                NotificationType.INFORMATION
            )
            .notify(e.project)
    }

    private fun collectMetaFiles(files: Array<VirtualFile>): List<VirtualFile> {
        val result = LinkedHashSet<VirtualFile>()
        for (file in files) {
            if (file.isDirectory) {
                for (child in VfsUtil.collectChildrenRecursively(file)) {
                    if (!child.isDirectory && child.extension == "meta") {
                        result.add(child)
                    }
                }
            } else {
                file.parent?.findChild("${file.name}.meta")?.let { meta ->
                    if (!meta.isDirectory) {
                        result.add(meta)
                    }
                }
            }
        }
        return result.toList()
    }
}
