package org.bakasu.bakasu.data.system

import android.content.Context
import com.topjohnwu.superuser.Shell
import com.topjohnwu.superuser.io.SuFile
import org.bakasu.bakasu.R
import org.bakasu.bakasu.ui.strings.appString

fun isSELinuxPermissive(): Boolean {
    val shell = Shell.Builder.create().build("sh")
    val stdoutList = ArrayList<String>()
    val result = shell.use {
        it.newJob().add("getenforce").to(stdoutList).exec()
    }
    return result.isSuccess && stdoutList.joinToString("").trim() == "Permissive"
}

fun getSELinuxStatus(context: Context) = SuFile("/sys/fs/selinux/enforce").run {
    when {
        !exists() -> context.appString(R.string.selinux_status_disabled)

        !isFile -> context.appString(R.string.unknown)

        !canRead() -> context.appString(R.string.selinux_status_enforcing)

        else -> when (
            runCatching { newInputStream() }.getOrNull()?.bufferedReader()
                ?.use { it.runCatching { readLine() }.getOrNull()?.trim()?.toIntOrNull() }
        ) {
            1 -> context.appString(R.string.selinux_status_enforcing)
            0 -> context.appString(R.string.selinux_status_permissive)
            else -> context.appString(R.string.unknown)
        }
    }
}
