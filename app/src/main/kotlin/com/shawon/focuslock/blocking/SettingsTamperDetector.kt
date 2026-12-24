package com.shawon.focuslock.blocking

import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo

object SettingsTamperDetector {

    private const val MAX_NODES = 120

    private data class ScreenTextSnapshot(
        val allTexts: List<String>,
        val actionTexts: List<String>,
    ) {
        val hasFocusLockIdentity: Boolean = allTexts.any {
            it.contains("focuslock") || it.contains("com.shawon.focuslock")
        }

        fun anyContains(phrase: String): Boolean = allTexts.any { it.contains(phrase) }
        fun anyEquals(phrase: String): Boolean = allTexts.any { it == phrase }
        fun actionMatches(phrase: String): Boolean = actionTexts.any { it == phrase || it.contains(phrase) }
    }

    fun isFocusLockTamperScreen(
        rootInActiveWindow: AccessibilityNodeInfo?,
        windows: List<AccessibilityWindowInfo>?,
    ): Boolean {
        return scanWindows(rootInActiveWindow, windows) { text ->
            text.contains("focuslock", ignoreCase = true) ||
                text.contains("com.shawon.focuslock", ignoreCase = true)
        }
    }

    fun isPowerMenuDialogVisible(
        rootInActiveWindow: AccessibilityNodeInfo?,
        windows: List<AccessibilityWindowInfo>?,
    ): Boolean {
        return scanWindows(rootInActiveWindow, windows) { text ->
            val lower = text.lowercase()
            lower == "power off" ||
                lower == "restart" ||
                lower == "reboot" ||
                lower == "shut down" ||
                lower.contains("slide to power off") ||
                lower.contains("tap to power off")
        }
    }

    /**
     * Evaluates each window independently so split-screen / overlay notifications
     * can never cross-contaminate another app's App Info screen.
     */
    fun isFocusLockUninstallProtectionScreen(
        rootInActiveWindow: AccessibilityNodeInfo?,
        windows: List<AccessibilityWindowInfo>?,
    ): Boolean {
        return evaluatePerWindow(rootInActiveWindow, windows) { snap ->
            snap.hasFocusLockIdentity && (
                isDeviceAdminDeactivateScreen(snap) ||
                    isAppInfoOrUninstallDialog(snap) ||
                    isAccessibilityDetailScreen(snap)
                )
        }
    }

    /**
     * Detects launcher-hosted uninstall confirmation dialogs inside the same window.
     */
    fun isLauncherUninstallConfirmationScreen(
        rootInActiveWindow: AccessibilityNodeInfo?,
        windows: List<AccessibilityWindowInfo>?,
    ): Boolean {
        return evaluatePerWindow(rootInActiveWindow, windows) { snap ->
            snap.hasFocusLockIdentity && isUninstallDialogOnly(snap)
        }
    }

    private inline fun evaluatePerWindow(
        rootInActiveWindow: AccessibilityNodeInfo?,
        windows: List<AccessibilityWindowInfo>?,
        predicate: (ScreenTextSnapshot) -> Boolean,
    ): Boolean {
        if (rootInActiveWindow != null) {
            val activeSnap = collectTreeSnapshot(rootInActiveWindow)
            if (predicate(activeSnap)) return true
        }
        if (windows != null) {
            for (window in windows) {
                val root = try { window.root } catch (_: Exception) { null } ?: continue
                if (root == rootInActiveWindow) continue
                val winSnap = collectTreeSnapshot(root)
                if (predicate(winSnap)) return true
            }
        }
        return false
    }

    private fun isDeviceAdminDeactivateScreen(snap: ScreenTextSnapshot): Boolean {
        val hasExplicitDeactivatePhrase = snap.anyContains("deactivate this device admin") ||
            snap.anyContains("deactivate device admin") ||
            snap.anyContains("deactivate & uninstall") ||
            snap.anyContains("deactivate and uninstall") ||
            snap.anyContains("remove active admin") ||
            snap.anyContains("revoke device admin") ||
            snap.anyContains("canceling this admin") ||
            snap.anyContains("this admin app") ||
            snap.anyContains("allow this app to perform")

        if (hasExplicitDeactivatePhrase) return true

        val hasDeactivateButton = snap.actionMatches("deactivate") ||
            snap.anyEquals("deactivate") ||
            snap.anyEquals("deactivate & uninstall") ||
            snap.anyEquals("deactivate and uninstall")
        val hasAdminContext = snap.anyContains("device admin") ||
            snap.anyContains("active admin") ||
            snap.anyContains("lock the screen")

        return hasDeactivateButton && hasAdminContext
    }

    private fun isUninstallDialogOnly(snap: ScreenTextSnapshot): Boolean {
        if (snap.anyContains("do you want to uninstall") ||
            snap.anyContains("uninstall this app") ||
            snap.anyContains("want to uninstall this app") ||
            snap.anyContains("uninstall focuslock") ||
            snap.anyContains("uninstall \"focuslock\"") ||
            snap.anyContains("delete \"focuslock\"") ||
            snap.anyContains("all app data will be deleted")
        ) {
            return true
        }

        val looksLikeShortcutMenu = snap.anyContains("widgets") || snap.anyContains("app info")
        if (looksLikeShortcutMenu && !snap.anyEquals("cancel")) return false

        val hasUninstallAction = snap.anyEquals("uninstall") || snap.actionMatches("uninstall")
        val hasDialogButton = snap.anyEquals("cancel") ||
            snap.actionMatches("cancel") ||
            snap.anyEquals("ok") ||
            snap.actionMatches("ok") ||
            snap.anyEquals("delete")
        return hasUninstallAction && hasDialogButton
    }

    private fun isAppInfoOrUninstallDialog(snap: ScreenTextSnapshot): Boolean {
        if (isUninstallDialogOnly(snap)) return true

        var detailSignals = 0
        if (snap.anyEquals("uninstall") || snap.actionMatches("uninstall")) detailSignals += 1
        if (snap.anyEquals("force stop") || snap.actionMatches("force stop")) detailSignals += 1
        if (snap.anyContains("clear storage") || snap.anyContains("clear data") || snap.anyContains("storage & cache")) detailSignals += 1
        if (snap.anyContains("open by default") || snap.anyContains("display over other apps")) detailSignals += 1
        if (snap.anyContains("app info") || snap.anyContains("app details")) detailSignals += 1
        if (snap.anyEquals("disable") && snap.anyEquals("force stop")) detailSignals += 1

        val hasDirectUninstallAndStop =
            (snap.anyEquals("uninstall") || snap.actionMatches("uninstall")) &&
                (snap.anyEquals("force stop") || snap.actionMatches("force stop"))

        return hasDirectUninstallAndStop || detailSignals >= 2
    }

    private fun isAccessibilityDetailScreen(snap: ScreenTextSnapshot): Boolean {
        if (snap.anyContains("use focuslock") ||
            snap.anyContains("focuslock shortcut") ||
            snap.anyContains("stop focuslock") ||
            snap.anyContains("turn off focuslock") ||
            snap.anyContains("allow focuslock") ||
            snap.anyContains("detects which app is currently in the foreground")
        ) {
            return true
        }

        val looksLikeListScreen = snap.anyContains("downloaded apps") ||
            snap.anyContains("installed services") ||
            snap.anyContains("downloaded services")
        if (looksLikeListScreen) return false

        val hasUseService = snap.anyContains("use service") || snap.anyContains("turn off service")
        val hasShortcutOrControl = snap.anyContains("shortcut") ||
            snap.anyContains("full control") ||
            snap.anyContains("observe your actions") ||
            snap.anyContains("stop")
        return hasUseService && hasShortcutOrControl
    }

    private fun collectTreeSnapshot(root: AccessibilityNodeInfo): ScreenTextSnapshot {
        val allTexts = ArrayList<String>(32)
        val actionTexts = ArrayList<String>(16)
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        var visited = 0

        while (queue.isNotEmpty() && visited < MAX_NODES) {
            val node = queue.removeFirst()
            visited += 1

            val isButtonLike = node.isClickable ||
                node.className?.toString()?.contains("Button", ignoreCase = true) == true

            val text = node.text?.toString()?.trim()?.lowercase()
            if (!text.isNullOrEmpty()) {
                allTexts.add(text)
                if (isButtonLike) actionTexts.add(text)
            }

            val desc = node.contentDescription?.toString()?.trim()?.lowercase()
            if (!desc.isNullOrEmpty()) {
                allTexts.add(desc)
                if (isButtonLike) actionTexts.add(desc)
            }

            val childCount = try { node.childCount } catch (_: Exception) { 0 }
            for (i in 0 until childCount) {
                val child = try { node.getChild(i) } catch (_: Exception) { null } ?: continue
                queue.add(child)
            }
        }
        return ScreenTextSnapshot(allTexts, actionTexts)
    }

    private fun scanWindows(
        rootInActiveWindow: AccessibilityNodeInfo?,
        windows: List<AccessibilityWindowInfo>?,
        predicate: (String) -> Boolean,
    ): Boolean {
        if (scanTree(rootInActiveWindow, predicate)) return true
        if (windows != null) {
            for (window in windows) {
                val root = try {
                    window.root
                } catch (_: Exception) {
                    null
                }
                if (root != null && scanTree(root, predicate)) return true
            }
        }
        return false
    }

    private fun scanTree(root: AccessibilityNodeInfo?, predicate: (String) -> Boolean): Boolean {
        if (root == null) return false
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        var visited = 0

        while (queue.isNotEmpty() && visited < MAX_NODES) {
            val node = queue.removeFirst()
            visited += 1

            val text = node.text?.toString()
            if (!text.isNullOrEmpty() && predicate(text)) return true

            val desc = node.contentDescription?.toString()
            if (!desc.isNullOrEmpty() && predicate(desc)) return true

            val childCount = try { node.childCount } catch (_: Exception) { 0 }
            for (i in 0 until childCount) {
                val child = try { node.getChild(i) } catch (_: Exception) { null } ?: continue
                queue.add(child)
            }
        }
        return false
    }
}
