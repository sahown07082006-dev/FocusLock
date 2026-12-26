package com.shawon.focuslock.blocking

import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo

object SettingsTamperDetector {

    private const val MAX_NODES = 160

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

    fun isFocusLockUninstallProtectionScreen(
        rootInActiveWindow: AccessibilityNodeInfo?,
        windows: List<AccessibilityWindowInfo>?,
        allowedPackages: Set<String>? = null,
    ): Boolean {
        return evaluatePerWindow(rootInActiveWindow, windows, allowedPackages) { snap ->
            if (snap.anyContains("do you want to update") ||
                snap.anyContains("update this app") ||
                snap.anyContains("অ্যাপটি আপডেট") ||
                snap.anyContains("allow restricted settings") ||
                snap.anyContains("restricted setting")
            ) {
                return@evaluatePerWindow false
            }
            snap.hasFocusLockIdentity && (
                isDeviceAdminDeactivateScreen(snap) ||
                    isAppInfoOrUninstallDialog(snap) ||
                    isAccessibilityDetailScreen(snap)
                )
        }
    }

    fun isLauncherUninstallConfirmationScreen(
        rootInActiveWindow: AccessibilityNodeInfo?,
        windows: List<AccessibilityWindowInfo>?,
        allowedPackages: Set<String>? = null,
    ): Boolean {
        return evaluatePerWindow(rootInActiveWindow, windows, allowedPackages) { snap ->
            snap.hasFocusLockIdentity && isUninstallDialogOnly(snap)
        }
    }

    private inline fun evaluatePerWindow(
        rootInActiveWindow: AccessibilityNodeInfo?,
        windows: List<AccessibilityWindowInfo>?,
        allowedPackages: Set<String>? = null,
        predicate: (ScreenTextSnapshot) -> Boolean,
    ): Boolean {
        if (rootInActiveWindow != null) {
            val rootPkg = rootInActiveWindow.packageName?.toString()?.trim()
            if (allowedPackages == null || (rootPkg != null && rootPkg in allowedPackages)) {
                val activeSnap = collectTreeSnapshot(rootInActiveWindow)
                if (predicate(activeSnap)) return true
            }
        }
        if (windows != null) {
            for (window in windows) {
                val root = try { window.root } catch (_: Exception) { null } ?: continue
                if (root == rootInActiveWindow) continue
                val rootPkg = root.packageName?.toString()?.trim()
                if (allowedPackages != null && (rootPkg == null || rootPkg !in allowedPackages)) continue
                val winSnap = collectTreeSnapshot(root)
                if (predicate(winSnap)) return true
            }
        }
        return false
    }

    private fun isDeviceAdminDeactivateScreen(snap: ScreenTextSnapshot): Boolean {
        if (snap.anyContains("activate this device admin") ||
            snap.anyContains("activate device admin") ||
            snap.anyEquals("activate")
        ) {
            return false
        }
        val hasExplicitDeactivatePhrase = snap.anyContains("deactivate this device admin") ||
            snap.anyContains("deactivate device admin") ||
            snap.anyContains("deactivate & uninstall") ||
            snap.anyContains("deactivate and uninstall") ||
            snap.anyContains("remove active admin") ||
            snap.anyContains("revoke device admin") ||
            snap.anyContains("canceling this admin") ||
            snap.anyContains("নিষ্ক্রিয়")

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
            snap.anyContains("all app data will be deleted") ||
            snap.anyContains("আনইনস্টল করতে চান") ||
            snap.anyContains("এই অ্যাপটি আনইনস্টল")
        ) {
            return true
        }

        val looksLikeShortcutMenu = snap.anyContains("widgets") || snap.anyContains("app info")
        if (looksLikeShortcutMenu && !snap.anyEquals("cancel")) return false

        val hasUninstallAction = snap.anyEquals("uninstall") ||
            snap.actionMatches("uninstall") ||
            snap.anyEquals("আনইনস্টল")
        val hasDialogButton = snap.anyEquals("cancel") ||
            snap.actionMatches("cancel") ||
            snap.anyEquals("ok") ||
            snap.actionMatches("ok") ||
            snap.anyEquals("delete") ||
            snap.anyEquals("বাতিল")
        return hasUninstallAction && hasDialogButton
    }

    private fun isAppInfoOrUninstallDialog(snap: ScreenTextSnapshot): Boolean {
        if (isUninstallDialogOnly(snap)) return true

        var detailSignals = 0
        if (snap.anyEquals("uninstall") || snap.actionMatches("uninstall") || snap.anyEquals("আনইনস্টল")) detailSignals += 1
        if (snap.anyEquals("force stop") || snap.actionMatches("force stop") || snap.anyEquals("জোরপূর্বক বন্ধ")) detailSignals += 1
        if (snap.anyContains("clear storage") || snap.anyContains("clear data") || snap.anyContains("storage & cache")) detailSignals += 1
        if (snap.anyContains("open by default") || snap.anyContains("display over other apps")) detailSignals += 1
        if (snap.anyContains("app info") || snap.anyContains("app details")) detailSignals += 1
        if (snap.anyEquals("disable") && snap.anyEquals("force stop")) detailSignals += 1

        val hasDirectUninstallAndStop =
            (snap.anyEquals("uninstall") || snap.actionMatches("uninstall") || snap.anyEquals("আনইনস্টল")) &&
                (snap.anyEquals("force stop") || snap.actionMatches("force stop") || snap.anyEquals("জোরপূর্বক বন্ধ"))

        return hasDirectUninstallAndStop || detailSignals >= 2
    }

    private fun isAccessibilityDetailScreen(snap: ScreenTextSnapshot): Boolean {
        if (snap.anyContains("use focuslock") ||
            snap.anyContains("focuslock shortcut") ||
            snap.anyContains("stop focuslock") ||
            snap.anyContains("turn off focuslock") ||
            snap.anyContains("allow focuslock") ||
            snap.anyContains("detects which app is currently in the foreground") ||
            snap.anyContains("focuslock ব্যবহার") ||
            snap.anyContains("focuslock বন্ধ")
        ) {
            return true
        }

        if (snap.anyEquals("allow") && snap.anyEquals("deny")) return false
        val hasStopDialog = (snap.anyEquals("stop") || snap.anyEquals("turn off") || snap.anyEquals("বন্ধ করুন")) &&
            (snap.anyEquals("cancel") || snap.anyEquals("বাতিল"))
        if (hasStopDialog) return true

        val hasUseService = snap.anyContains("use service") ||
            snap.anyContains("turn off service") ||
            snap.anyContains("পরিষেবা ব্যবহার করুন")
        val hasShortcutOrControl = snap.anyContains("shortcut") ||
            snap.anyContains("full control") ||
            snap.anyContains("observe your actions") ||
            snap.anyContains("stop") ||
            snap.anyContains("settings") ||
            snap.anyContains("শর্টকাট")

        if (hasUseService && hasShortcutOrControl) return true

        val looksLikeListScreen = snap.anyContains("downloaded apps") ||
            snap.anyContains("installed services") ||
            snap.anyContains("downloaded services") ||
            snap.anyContains("installed apps")
        if (looksLikeListScreen) return false

        return hasUseService
    }

    private fun collectTreeSnapshot(root: AccessibilityNodeInfo): ScreenTextSnapshot {
        val allTexts = ArrayList<String>(36)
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
                val root = try { window.root } catch (_: Exception) { null }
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
