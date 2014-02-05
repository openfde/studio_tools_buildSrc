package com.android.tools.internal.sdk.base
import com.google.common.collect.Lists
import org.gradle.api.Action
import org.gradle.api.internal.file.FileResolver
/**
 * Created by xav on 2/4/14.
 */
class PlatformConfig {

    private final String name
    private final FileResolver fileResolver
    private final List<ToolItem> items = Lists.newArrayList()

    PlatformConfig(String name, FileResolver fileResolver) {
        this.name = name
        this.fileResolver = fileResolver
    }

    String getName() {
        return name
    }

    void file(String f) {
        getToolItem(f)
    }

    void file(File f) {
        getToolItem(f)
    }

    void file(String f, Action<ToolItem> config) {
        ToolItem item = getToolItem(f)
        config.execute(item)
    }

    void file(File f, Action<ToolItem> config) {
        ToolItem item = getToolItem(f)
        config.execute(item)
    }

    private getToolItem(String f) {
        return getToolItem(fileResolver.resolve(f))
    }

    private getToolItem(File f) {
        ToolItem item = new ToolItem(f)
        items.add(item)
        return item
    }

    List<ToolItem> getItems() {
        return items
    }

    List<Object> getBuiltBy() {
        List<Object> objects = Lists.newArrayListWithExpectedSize(items.size())
        for (ToolItem item : items) {
            objects.addAll(item.getBuiltByTasks())
        }

        return objects
    }
}
