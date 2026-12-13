package cn.losfer.minis.sandbox

import android.content.Context
import android.util.Log
import java.io.File
import java.io.FileOutputStream

/**
 * [LOSFER-1.16-manual] The bundled Minis manual.
 *
 * Upstream 1.16 ships a read-only manual that the assistant can search at
 * `/var/minis/docs` before guessing how Minis' own config, providers, CLI
 * commands and error messages work. The source pages live in
 * `src/android/manual/` and are packed as app assets under `assets/manual/`.
 *
 * On first launch, and whenever the bundled [VERSION] stamp changes (i.e. an
 * app update), the whole directory is replaced — a page removed from the
 * bundle must not linger. The host directory is `filesDir/minis-global/docs`,
 * which [PRootKernel.registerGlobalBindMounts] binds to [LINUX_PATH].
 */
object MinisManual {
    private const val TAG = "MinisManual"

    /** Where the model sees the manual. */
    const val LINUX_PATH = "/var/minis/docs"

    const val ASSETS_DIR = "manual"
    const val VERSION_FILE = "VERSION"
    const val STAMP_FILE = ".losfer-manual-version"

    /**
     * The system prompt line that tells the agent the bundled manual exists.
     * It is deliberately placed right after the /var/minis directory list so
     * the model can search it before guessing how Minis itself works.
     */
    const val PROMPT_LINE =
        "Minis manual: /var/minis/docs/. For anything about Minis itself — config, providers, models, " +
            "image/voice, env vars, mounts, network, scheduled tasks, deeplinks, Minis CLI commands, or an " +
            "unclear tool error — search it before guessing: rg -il '<keyword>' /var/minis/docs ; " +
            "errors: rg -F '<text>' /var/minis/docs/errors"

    fun hostDir(context: Context): File = File(context.filesDir, "minis-global/docs")

    /** Copy the bundled manual into the global docs dir when its stamp changed. */
    fun syncFromAssets(context: Context) {
        val bundledVersion = try {
            context.assets.open("$ASSETS_DIR/$VERSION_FILE").use {
                it.readBytes().toString(Charsets.UTF_8).trim()
            }
        } catch (e: Exception) {
            Log.w(TAG, "no bundled manual: ${e.message}")
            return
        }
        if (bundledVersion.isEmpty()) return

        val target = hostDir(context)
        val stamp = File(target, STAMP_FILE)
        if (stamp.isFile && runCatching { stamp.readText().trim() }.getOrNull() == bundledVersion) {
            return
        }

        val parent = target.parentFile ?: return
        val staging = File(parent, ".docs.staging")
        try {
            parent.mkdirs()
            staging.deleteRecursively()
            if (!staging.mkdirs()) throw IllegalStateException("cannot create $staging")
            copyAssets(context, ASSETS_DIR, staging)
            File(staging, STAMP_FILE).writeText(bundledVersion)
            target.deleteRecursively()
            if (!staging.renameTo(target)) throw IllegalStateException("cannot move $staging to $target")
            Log.i(TAG, "installed manual $bundledVersion at ${target.absolutePath}")
        } catch (e: Exception) {
            Log.e(TAG, "manual install failed: ${e.message}")
            staging.deleteRecursively()
        }
    }

    private fun copyAssets(context: Context, assetPath: String, dest: File) {
        val entries = context.assets.list(assetPath) ?: emptyArray()
        for (entry in entries) {
            val childAsset = if (assetPath.isEmpty()) entry else "$assetPath/$entry"
            val childDest = File(dest, entry)
            val children = context.assets.list(childAsset)
            if (children.isNullOrEmpty()) {
                context.assets.open(childAsset).use { input ->
                    FileOutputStream(childDest).use { output -> input.copyTo(output) }
                }
            } else {
                childDest.mkdirs()
                copyAssets(context, childAsset, childDest)
            }
        }
    }
}
