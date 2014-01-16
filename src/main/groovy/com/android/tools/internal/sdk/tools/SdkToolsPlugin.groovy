/*
 * Copyright (C) 2014 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.android.tools.internal.sdk.tools
import com.android.tools.internal.sdk.BaseSdkPlugin
import org.gradle.api.Project
import org.gradle.api.Task

public class SdkToolsPlugin extends BaseSdkPlugin {

    @Override
    void apply(Project project) {
        super.apply(project)

        // main task
        Task packageTask = project.tasks.create("packageSdkTools")

        packageTask.description = "Packages the SDK Tools"
        packageTask.group = "build"

        // under this:
        // - build task (depends on all the sub projects build task).
        // - copy task (mustRunAfter build task, or after the sub project task?)
        // - zip task.

    }
}
