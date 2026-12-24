package me.weishu.kernelsu.data.superuser

import me.weishu.kernelsu.Natives
import me.weishu.kernelsu.data.model.AppInfo
import me.weishu.kernelsu.data.model.GroupedApps
import me.weishu.kernelsu.data.repository.AppCatalog
import me.weishu.kernelsu.ksuApp
import java.text.Collator
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

private val PREFERRED_PKG_BY_SUID = mapOf(
    "android.uid.system" to "android",
    "android.uid.phone" to "com.android.phone",
    "android.uid.bluetooth" to "com.android.bluetooth",
    "android.uid.nfc" to "com.android.nfc",
)

fun pickPrimary(apps: List<AppInfo>): AppInfo {
    if (apps.isEmpty()) throw IllegalArgumentException("apps must not be empty")
    val labeled = apps.filter { it.packageInfo.sharedUserLabel != 0 }
    if (labeled.isNotEmpty()) {
        return labeled.minWith(compareBy({ it.packageName.length }, { it.packageName }))
    }
    val bySuid = apps.groupBy { it.packageInfo.sharedUserId ?: "" }
        .filterKeys { it.startsWith("android.uid.") }
    if (bySuid.isEmpty()) return apps.first()
    val suid = bySuid.keys.minOf { it }
    val group = bySuid[suid] ?: apps
    val preferredPkg = PREFERRED_PKG_BY_SUID[suid]
    preferredPkg?.let { pkg ->
        group.firstOrNull { it.packageName == pkg }?.let { return it }
    }
    return group.minWith(compareBy({ it.packageName.length }, { it.packageName }))
}

val ownerNameCache = ConcurrentHashMap<Int, String>()

fun ownerNameForUid(uid: Int, appSource: List<AppInfo>? = null): String {
    ownerNameCache[uid]?.let { return it.ifEmpty { uid.toString() } }
    val apps = appSource ?: AppCatalog.apps.filter { it.uid == uid }
    val labeledApp = apps.firstOrNull { it.packageInfo.sharedUserLabel != 0 }
    val name = if (labeledApp != null) {
        val pm = ksuApp.packageManager
        val resId = labeledApp.packageInfo.sharedUserLabel
        val text = runCatching { pm.getText(labeledApp.packageName, resId, labeledApp.packageInfo.applicationInfo) }.getOrNull()
        text?.toString() ?: ""
    } else {
        Natives.getUserName(uid) ?: ""
    }
    val appId = uid % 100000
    val isAppRange = appId in 10000..19999
    val isUA = name.matches(Regex("u\\d+_a\\d+"))
    val sharedUserId = apps.firstOrNull { !it.packageInfo.sharedUserId.isNullOrEmpty() }?.packageInfo?.sharedUserId
    val finalName = if (isAppRange && isUA && !sharedUserId.isNullOrEmpty()) {
        sharedUserId
    } else {
        name
    }
    ownerNameCache[uid] = finalName
    return finalName.ifEmpty { uid.toString() }
}

/**
 * Groups apps by UID for display. [umount] defaults to the kernel's per-UID decision.
 */
fun buildGroups(
    apps: List<AppInfo>,
    umount: (Int) -> Boolean = { Natives.uidShouldUmount(it) },
): List<GroupedApps> {
    val collator = Collator.getInstance(Locale.getDefault())
    val comparator = compareBy<AppInfo> {
        when {
            it.allowSu -> 0
            it.hasCustomProfile -> 1
            else -> 2
        }
    }.thenBy(collator) { it.label }
    return apps.groupBy { it.uid }.map { (uid, list) ->
        val sorted = list.sortedWith(comparator)
        val primary = pickPrimary(sorted)
        val shouldUmount = umount(uid)
        val ownerName = if (sorted.size > 1) ownerNameForUid(uid, sorted) else null

        GroupedApps(
            uid = uid,
            apps = sorted,
            primary = primary,
            anyAllowSu = sorted.any { it.allowSu },
            anyCustom = sorted.any { it.hasCustomProfile },
            shouldUmount = shouldUmount,
            ownerName = ownerName
        )
    }
}

/** Groups every app except this manager itself, used as the cross-screen cache. */
fun buildCachedGroups(apps: List<AppInfo>): List<GroupedApps> =
    buildGroups(apps.filter { it.packageName != ksuApp.packageName })
