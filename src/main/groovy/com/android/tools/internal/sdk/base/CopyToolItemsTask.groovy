package com.android.tools.internal.sdk.base

import com.google.common.collect.Lists
import com.google.common.io.Files
import org.gradle.api.DefaultTask
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.TaskAction

/**
 * Created by xav on 2/4/14.
 */
class CopyToolItemsTask extends DefaultTask {

    List<ToolItem> items;

    @OutputDirectory
    File outputDir


    @InputFiles
    List<File> getInputFiles() {
        if (items == null) {
            return Collections.emptyList()
        }

        List<File> files = Lists.newArrayListWithExpectedSize(items.size())
        for (ToolItem item : items) {
            files.add(item.getFile())
        }

        return files;
    }

    @TaskAction
    void copy() {
        File outDir = getOutputDir()

        if (items != null) {
            for (ToolItem item : items) {
                File fromFile = item.getFile()

                if (!fromFile.isFile()) {
                    // fix.
                    continue;
                }

                File dest = outDir
                if (item.getPath() != null) {
                    dest = new File(outDir, item.getPath())//.replace('/', File.separatorChar))
                    dest.mkdirs()
                }

                File toFile = new File(dest, fromFile.name);
                Files.copy(fromFile, toFile)
            }
        }
    }
}
