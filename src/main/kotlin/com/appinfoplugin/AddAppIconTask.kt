package com.appinfoplugin

import org.gradle.api.DefaultTask
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.FileSystemOperations
import org.gradle.api.tasks.IgnoreEmptyDirectories
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault
import javax.inject.Inject


@DisableCachingByDefault(because = "Copying a single file is cheaper than using the build cache")
abstract class AddAppIconTask : DefaultTask() {

    /**
     * Every [APP_ICON_NAME] in the variant's source sets, highest priority first.
     *
     * Absolute paths matter: icons in different source sets can share the same relative path, and
     * which one is picked depends on the source set it belongs to.
     */
    @get:InputFiles
    @get:IgnoreEmptyDirectories
    @get:PathSensitive(PathSensitivity.ABSOLUTE)
    abstract val iconCandidates: ConfigurableFileCollection

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @get:Inject
    protected abstract val fileSystemOperations: FileSystemOperations

    @TaskAction
    fun addAppIcon() {
        val outputDirectory = outputDir.get().asFile

        // Remove any icon left by a previous run, so a deleted icon isn't packaged
        fileSystemOperations.delete { delete(outputDirectory) }
        outputDirectory.mkdirs()

        val icon = iconCandidates.files.firstOrNull()
        if (icon == null) {
            logger.lifecycle("${AppInfoPlugin.TAG} -> No $APP_ICON_NAME found in source directories.")
            return
        }

        logger.info("${AppInfoPlugin.TAG} -> Found appIcon at: ${icon.absolutePath}")
        icon.copyTo(outputDirectory.resolve(APP_ICON_NAME))
    }

    companion object {
        internal const val APP_ICON_NAME = "app_icon.png"
    }
}
