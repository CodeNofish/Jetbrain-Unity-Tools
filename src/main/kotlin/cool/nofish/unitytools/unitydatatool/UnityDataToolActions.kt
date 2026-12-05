package cool.nofish.unitytools.unitydatatool

import com.intellij.icons.AllIcons
import com.intellij.openapi.actionSystem.ActionUpdateThread
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.progress.ProcessCanceledException
import com.intellij.openapi.progress.ProgressIndicator
import com.intellij.openapi.progress.ProgressManager
import com.intellij.openapi.progress.Task
import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.Messages
import com.intellij.openapi.vfs.VirtualFile
import cool.nofish.unitytools.UnityToolsMessageBundle

private fun msg(key: String): String = UnityToolsMessageBundle.message(key)

abstract class UnityDataToolAction : AnAction() {
    protected open val requiresSelection: Boolean = true
    protected open val filesOnly: Boolean = false

    protected data class CommandSpec(val title: String, val args: List<String>)

    protected abstract fun buildCommand(project: Project, files: List<VirtualFile>): CommandSpec?

    override fun getActionUpdateThread(): ActionUpdateThread = ActionUpdateThread.BGT

    override fun update(e: AnActionEvent) {
        val files = e.getData(CommonDataKeys.VIRTUAL_FILE_ARRAY)
        val visible = !requiresSelection || (
            !files.isNullOrEmpty() && (!filesOnly || files.all { !it.isDirectory })
            )
        e.presentation.isEnabledAndVisible = visible
        if (visible) e.presentation.icon = AllIcons.Actions.Execute
    }

    override fun actionPerformed(e: AnActionEvent) {
        val project = e.project ?: return
        val files = e.getData(CommonDataKeys.VIRTUAL_FILE_ARRAY)?.toList().orEmpty()
        val spec = buildCommand(project, files) ?: return
        try {
            val result = ProgressManager.getInstance().run(object : Task.WithResult<CommandResult, Exception>(
                project,
                msg("unitydatatool.progress"),
                true
            ) {
                override fun compute(indicator: ProgressIndicator): CommandResult {
                    val manager = UnityDataToolManager.getInstance()
                    val executable = manager.ensureExecutable(indicator)
                    return manager.execute(executable, spec.args, indicator)
                }
            })
            UnityDataToolResultDialog(project, spec.title, result).show()
        } catch (_: ProcessCanceledException) {
            Unit
        } catch (ex: Exception) {
            Messages.showErrorDialog(project, ex.message ?: ex.toString(), msg("unitydatatool.error.title"))
        }
    }
}

class UnityDataToolAnalyzeAction : UnityDataToolAction() {
    override fun buildCommand(project: Project, files: List<VirtualFile>): CommandSpec? {
        val options = UnityDataToolAnalyzeDialog(project, files).options() ?: return null
        return CommandSpec(
            msg("action.UnityTools.UnityDataTools.Analyze.text"),
            UnityDataToolCommands.analyze(files.map { it.path }, options)
        )
    }
}

class UnityDataToolDumpAction : UnityDataToolAction() {
    override val filesOnly: Boolean get() = true

    override fun buildCommand(project: Project, files: List<VirtualFile>): CommandSpec =
        CommandSpec(
            msg("action.UnityTools.UnityDataTools.Dump.text"),
            UnityDataToolCommands.dump(files.first().path)
        )
}

class UnityDataToolArchiveInfoAction : UnityDataToolAction() {
    override val filesOnly: Boolean get() = true

    override fun buildCommand(project: Project, files: List<VirtualFile>): CommandSpec =
        CommandSpec(
            msg("action.UnityTools.UnityDataTools.ArchiveInfo.text"),
            UnityDataToolCommands.archiveInfo(files.first().path)
        )
}

class UnityDataToolArchiveListAction : UnityDataToolAction() {
    override val filesOnly: Boolean get() = true

    override fun buildCommand(project: Project, files: List<VirtualFile>): CommandSpec =
        CommandSpec(
            msg("action.UnityTools.UnityDataTools.ArchiveList.text"),
            UnityDataToolCommands.archiveList(files.first().path)
        )
}

class UnityDataToolSerializedFileAction : UnityDataToolAction() {
    override val filesOnly: Boolean get() = true

    override fun buildCommand(project: Project, files: List<VirtualFile>): CommandSpec? {
        val (command, format, entry) = UnityDataToolSerializedFileDialog(project).selection() ?: return null
        return CommandSpec(
            msg("action.UnityTools.UnityDataTools.SerializedFile.text"),
            UnityDataToolCommands.serializedFile(command, files.first().path, format, entry)
        )
    }
}

class UnityDataToolFindRefsAction : UnityDataToolAction() {
    override val requiresSelection: Boolean get() = false

    override fun buildCommand(project: Project, files: List<VirtualFile>): CommandSpec? {
        val args = UnityDataToolFindRefsDialog(project).selection() ?: return null
        return CommandSpec(
            msg("action.UnityTools.UnityDataTools.FindRefs.text"),
            UnityDataToolCommands.findRefs(args.database, args.name, args.type, args.objectId, args.all)
        )
    }
}
