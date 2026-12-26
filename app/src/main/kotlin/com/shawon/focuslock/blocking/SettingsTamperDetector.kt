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
        allowedPackages: Set<String> = BlockDecisionEngine.SETTINGS_PACKAGES,
        isDeviceAdminActive: Boolean = true,
    ): Boolean {
        return isFocusLockUninstallProtectionScreen(
            rootInActiveWindow = rootInActiveWindow,
            windows = windows,
            allowedPackages = allowedPackages,
            isDeviceAdminActive = isDeviceAdminActive,
        )
    }

    fun isPowerMenuDialogVisible(
        rootInActiveWindow: AccessibilityNodeInfo?,
        windows: List<AccessibilityWindowInfo>?,
    ): Boolean {
        val systemPkgs = setOf("com.android.systemui", "android")
        return scanWindows(rootInActiveWindow, windows, systemPkgs) { text ->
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
        allowedPackages: Set<String>? = BlockDecisionEngine.SETTINGS_PACKAGES,
        isDeviceAdminActive: Boolean = true,
    ): Boolean {
        return evaluatePerWindow(rootInActiveWindow, windows, allowedPackages) { snap ->
            if (isUpdateOrRestrictedSettingsScreen(snap)) return@evaluatePerWindow false
            snap.hasFocusLockIdentity && (
                isDeviceAdminDeactivateScreen(snap, isDeviceAdminActive) ||
                    isAppInfoOrUninstallDialog(snap) ||
                    isAccessibilityDetailScreen(snap)
                )
        }
    }

    fun isLauncherUninstallConfirmationScreen(
        rootInActiveWindow: AccessibilityNodeInfo?,
        windows: List<AccessibilityWindowInfo>?,
        allowedPackages: Set<String>?,
    ): Boolean {
        return evaluatePerWindow(rootInActiveWindow, windows, allowedPackages) { snap ->
            if (isUpdateOrRestrictedSettingsScreen(snap)) return@evaluatePerWindow false
            snap.hasFocusLockIdentity && isLauncherUninstallDialogOnly(snap)
        }
    }

    private fun isUpdateOrRestrictedSettingsScreen(snap: ScreenTextSnapshot): Boolean {
        return snap.anyContains("do you want to update") ||
            snap.anyContains("update this app") ||
            snap.anyContains("update focuslock") ||
            snap.anyContains("an update to this") ||
            snap.anyContains("অ্যাপটি আপডেট") ||
            snap.anyContains("আপডেট করতে চান") ||
            snap.anyContains("allow restricted settings") ||
            snap.anyContains("restricted setting")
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

    private fun isDeviceAdminDeactivateScreen(
        snap: ScreenTextSnapshot,
        isDeviceAdminActive: Boolean,
    ): Boolean {
        if (!isDeviceAdminActive) return false

        val activeStatusCount = snap.allTexts.count { it == "active" || it == "inactive" || it == "সক্রিয়" }
        val looksLikeAdminList = snap.anyEquals("device admin apps") ||
            snap.anyEquals("device administrators") ||
            snap.anyEquals("phone administrators") ||
            snap.anyContains("ডিভাইস অ্যাডমিন অ্যাপ") ||
            snap.anyContains("ডিভাইস অ্যাডমিনিস্ট্রেটর") ||
            activeStatusCount >= 2 ||
            snap.anyContains("find my device") ||
            snap.anyContains("erase all data")
        if (looksLikeAdminList) return false

        val hasDeactivatePhrase = snap.anyContains("deactivate this device admin") ||
            snap.anyContains("deactivate device admin") ||
            snap.anyContains("deactivate & uninstall") ||
            snap.anyContains("deactivate and uninstall") ||
            snap.anyContains("remove active admin") ||
            snap.anyContains("revoke device admin") ||
            snap.anyContains("canceling this admin") ||
            snap.anyContains("this admin app") ||
            snap.anyContains("this device admin") ||
            snap.anyContains("নিষ্ক্রিয়") ||
            snap.anyContains("অ্যাডমিন বন্ধ") ||
            snap.anyContains("অ্যাডমিন সরান")

        if (hasDeactivatePhrase) return true

        val hasDeactivateAction = snap.actionMatches("deactivate") ||
            snap.anyEquals("deactivate") ||
            snap.anyEquals("deactivate & uninstall") ||
            snap.anyEquals("deactivate and uninstall") ||
            snap.anyEquals("remove") ||
            snap.actionMatches("disable") ||
            snap.anyEquals("বন্ধ করুন")

        val hasAdminContext = snap.anyContains("device admin") ||
            snap.anyContains("active admin") ||
            snap.anyContains("device administrator") ||
            snap.anyContains("ডিভাইস অ্যাডমিন")

        val hasFocusLockAdminPolicy = snap.anyContains("lock the screen") ||
            snap.anyContains("control how and when the screen locks") ||
            snap.anyContains("allow this app to perform") ||
            snap.anyContains("prevents accidental uninstall") ||
            snap.anyContains("স্ক্রিন লক")

        return hasAdminContext && (hasDeactivateAction || hasFocusLockAdminPolicy)
    }

    private fun isUninstallConfirmationMessage(snap: ScreenTextSnapshot): Boolean {
        return snap.anyContains("do you want to uninstall") ||
            snap.anyContains("uninstall this app") ||
            snap.anyContains("want to uninstall this app") ||
            snap.anyContains("uninstall focuslock") ||
            snap.anyContains("uninstall \"focuslock\"") ||
            snap.anyContains("delete \"focuslock\"") ||
            snap.anyContains("remove focuslock") ||
            snap.anyContains("all app data will be deleted") ||
            snap.anyContains("আনইনস্টল করতে চান") ||
            snap.anyContains("এই অ্যাপটি আনইনস্টল") ||
            snap.anyContains("focuslock আনইনস্টল")
    }

    private fun isLauncherUninstallDialogOnly(snap: ScreenTextSnapshot): Boolean {
        if (snap.allTexts.size > 14) return false
        if (snap.anyContains("widgets") ||
            snap.anyContains("wallpaper") ||
            snap.anyContains("home settings") ||
            snap.anyContains("app info") ||
            snap.anyContains("streak")
        ) {
            return false
        }

        val hasExplicitFocusLockUninstall = snap.anyContains("uninstall focuslock") ||
            snap.anyContains("uninstall \"focuslock\"") ||
            snap.anyContains("delete \"focuslock\"") ||
            snap.anyContains("remove focuslock") ||
            snap.anyContains("focuslock আনইনস্টল")
        if (hasExplicitFocusLockUninstall) return true

        if (!isUninstallConfirmationMessage(snap)) return false
        val hasDialogButton = snap.anyEquals("uninstall") ||
            snap.actionMatches("uninstall") ||
            snap.anyEquals("ok") ||
            snap.actionMatches("ok") ||
            snap.anyEquals("delete") ||
            snap.anyEquals("আনইনস্টল")
        val hasCancelButton = snap.anyEquals("cancel") ||
            snap.actionMatches("cancel") ||
            snap.anyEquals("বাতিল")
        return hasDialogButton && hasCancelButton
    }

    private fun isAppInfoOrUninstallDialog(snap: ScreenTextSnapshot): Boolean {
        if (isUninstallConfirmationMessage(snap)) return true

        val hasUninstallAction = snap.anyEquals("uninstall") ||
            snap.actionMatches("uninstall") ||
            snap.anyEquals("আনইনস্টল")
        val hasForceStop = snap.anyEquals("force stop") ||
            snap.actionMatches("force stop") ||
            snap.anyEquals("জোরপূর্বক বন্ধ") ||
            snap.anyEquals("জোর করে থামান")

        if (hasUninstallAction && hasForceStop) return true

        val looksLikeMultiAppList = !hasForceStop && !hasUninstallAction && (
            snap.anyContains("manage apps") ||
                snap.anyContains("all apps") ||
                snap.anyContains("search apps") ||
                snap.anyContains("apps list") ||
                snap.anyContains("special app access") ||
                snap.anyContains("display over other apps") ||
                snap.anyContains("usage access")
            )
        if (looksLikeMultiAppList) return false

        var detailSignals = 0
        if (hasUninstallAction) detailSignals += 1
        if (hasForceStop) detailSignals += 1
        if (snap.anyContains("clear storage") || snap.anyContains("clear data") || snap.anyContains("storage & cache")) detailSignals += 1
        if (snap.anyContains("app info") || snap.anyContains("application info")) detailSignals += 1
        if (snap.anyEquals("disable") && hasForceStop) detailSignals += 1

        return detailSignals >= 2
    }

    private fun isAccessibilityDetailScreen(snap: ScreenTextSnapshot): Boolean {
        val looksLikeListScreen = snap.anyContains("downloaded apps") ||
            snap.anyContains("downloaded services") ||
            snap.anyContains("installed services") ||
            snap.anyContains("installed apps") ||
            snap.anyContains("manage apps") ||
            snap.anyContains("all apps") ||
            snap.anyContains("battery usage") ||
            snap.anyContains("ডাউনলোড করা") ||
            snap.anyContains("ইনস্টল করা")

        if (snap.anyContains("use focuslock") ||
            snap.anyContains("focuslock shortcut") ||
            snap.anyContains("stop focuslock") ||
            snap.anyContains("turn off focuslock") ||
            snap.anyContains("allow focuslock") ||
            snap.anyContains("detects which app is currently in the foreground") ||
            snap.anyContains("ফোরগ্রাউন্ডে চলছে তা শনাক্ত করে") ||
            snap.anyContains("focuslock ব্যবহার") ||
            snap.anyContains("focuslock বন্ধ")
        ) {
            return !looksLikeListScreen
        }

        if (looksLikeListScreen) return false
        if (snap.anyEquals("allow") && snap.anyEquals("deny")) return false

        val hasAccessibilityContext = snap.anyContains("accessibility") ||
            snap.anyContains("use service") ||
            snap.anyContains("turn off service") ||
            snap.anyContains("পরিষেবা") ||
            snap.anyContains("অ্যাক্সেসিবিলিটি")

        val hasStopDialog = hasAccessibilityContext &&
            (snap.anyEquals("stop") || snap.anyEquals("turn off") || snap.anyEquals("বন্ধ করুন")) &&
            (snap.anyEquals("cancel") || snap.anyEquals("বাতিল"))
        if (hasStopDialog) return true

        val hasUseService = snap.anyContains("use service") ||
            snap.anyContains("turn off service") ||
            snap.anyContains("পরিষেবা ব্যবহার করুন")
        val hasShortcutOrControl = snap.anyContains("shortcut") ||
            snap.anyContains("full control") ||
            snap.anyContains("observe your actions") ||
            snap.anyContains("settings") ||
            snap.anyContains("শর্টকাট")

        return hasUseService && hasShortcutOrControl
    }

    private fun collectTreeSnapshot(root: AccessibilityNodeInfo): ScreenTextSnapshot {
        val allTexts = ArrayList<String>(32)
        val actionTexts = ArrayList<String>(14)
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
        allowedPackages: Set<String> = emptySet(),
        predicate: (String) -> Boolean,
    ): Boolean {
        if (rootInActiveWindow != null) {
            val rootPkg = rootInActiveWindow.packageName?.toString()?.trim()
            if ((allowedPackages.isEmpty() || rootPkg in allowedPackages) &&
                scanTree(rootInActiveWindow, predicate)
            ) {
                return true
            }
        }
        if (windows != null) {
            for (window in windows) {
                val root = try { window.root } catch (_: Exception) { null } ?: continue
                val rootPkg = root.packageName?.toString()?.trim()
                if (allowedPackages.isNotEmpty() && rootPkg !in allowedPackages) continue
                if (scanTree(root, predicate)) return true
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
