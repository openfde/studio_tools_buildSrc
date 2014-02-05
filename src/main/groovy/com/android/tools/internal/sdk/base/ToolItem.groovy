package com.android.tools.internal.sdk.base

import com.google.common.collect.Lists


/**
 * Created by xav on 2/4/14.
 */
class ToolItem {
    private final File file

    private String path
    private boolean flatten = false

    private List<Object> builtByTasks

    ToolItem(File file) {
        this.file = file
    }

    void into(String path) {
        this.path = path
    }

    void flatten(boolean flatten) {
        this.flatten = flatten
    }

    void builtBy(Object... tasks) {
        if (builtByTasks == null) {
            builtByTasks = Lists.newArrayListWithExpectedSize(tasks.length)
        }

        Collections.addAll(builtByTasks, tasks)
    }

    File getFile() {
        return file
    }

    String getPath() {
        return path
    }

    boolean getFlatten() {
        return flatten
    }

    List<Object> getBuiltByTasks() {
        if (builtByTasks == null) {
            return Collections.emptyList()
        }
        return builtByTasks
    }
}
