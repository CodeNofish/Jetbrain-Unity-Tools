package cool.nofish.unitytools.actions

import com.intellij.openapi.actionSystem.ActionGroup
import com.intellij.openapi.actionSystem.ActionManager
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent

class RiderUnityToolsGroup : ActionGroup() {
    override fun getChildren(e: AnActionEvent?): Array<AnAction> {
        val unityTools = ActionManager.getInstance().getAction("UnityTools") as? ActionGroup ?: return emptyArray()
        return unityTools.getChildren(e)
    }
}
