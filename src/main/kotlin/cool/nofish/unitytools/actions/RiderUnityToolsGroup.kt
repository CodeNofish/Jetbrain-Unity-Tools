package cool.nofish.unitytools.actions

import com.intellij.openapi.actionSystem.ActionGroup
import com.intellij.openapi.actionSystem.ActionManager
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent

class RiderUnityToolsGroup : ActionGroup() {
    override fun getChildren(e: AnActionEvent?): Array<AnAction> =
        ACTION_IDS.mapNotNull { ActionManager.getInstance().getAction(it) }.toTypedArray()

    private companion object {
        val ACTION_IDS = listOf(
            "UnityTools.RemoveMetaFile",
            "UnityTools.OpenWithTypora",
            "UnityTools.Cloc",
            "UnityTools.UnityDataTools"
        )
    }
}
