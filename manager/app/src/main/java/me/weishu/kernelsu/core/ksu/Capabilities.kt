package me.weishu.kernelsu.core.ksu

import me.weishu.kernelsu.Natives

/** Whether the kernel, manager and root shell are all available. */
fun isFullFeatured(): Boolean {
    return Natives.isManager && Natives.kernelUAPIVersion == Natives.managerUAPIVersion && rootAvailable()
}
