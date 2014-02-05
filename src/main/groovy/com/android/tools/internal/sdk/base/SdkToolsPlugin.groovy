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

package com.android.tools.internal.sdk.base

import com.google.common.collect.Lists
import org.gradle.api.NamedDomainObjectSet
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.Task
import org.gradle.api.tasks.bundling.Zip

public class SdkToolsPlugin implements Plugin<Project> {

    Project project

    @Override
    void apply(Project project) {
        if (!project.equals(project.rootProject)) {
            throw new RuntimeException("sdk-tools plugin must be applied to root project only")
        }

        this.project = project

        // prepare folders per platforms
        setupPlatform("linux")
        setupPlatform("mac")
        setupPlatform("win")
    }

    private void setupPlatform(String platformName) {
        File root = new File(project.buildDir, platformName);

        File sdkRoot = new File(root, "tools")

        // main task
        Task packageTask = project.tasks.create("package${platformName.capitalize()}SdkTools")

        Task cleanFolder = project.tasks.create("clean${platformName.capitalize()}SdkToolsFolder")
        cleanFolder.doFirst {
            sdkRoot.deleteDir()
            sdkRoot.mkdirs()
        }

        Task copyFiles = project.tasks.create("copy${platformName.capitalize()}SdkToolsFiles")
        copyFiles.mustRunAfter cleanFolder

        Zip zipFiles = project.tasks.create("zip${platformName.capitalize()}SdkToolsFolder", Zip)
        zipFiles.from(sdkRoot)
        zipFiles.into(new File(root, "$platformName-tools.zip"))
        zipFiles.mustRunAfter copyFiles

        packageTask.description = "Packages the ${platformName.capitalize()} SDK Tools"
        packageTask.group = "Android SDK"
        packageTask.dependsOn cleanFolder, copyFiles, zipFiles

        final String nameCheck = "copy${platformName.capitalize()}SdkToolsFiles"

        project.afterEvaluate {
            List<Task> copyTasks = Lists.newArrayList()


            project.subprojects.each { p ->
                NamedDomainObjectSet<Task> matches = p.tasks.matching { t ->
                    nameCheck.equals(t.name)
                }
                copyTasks.addAll(matches)
            }

            copyFiles.dependsOn copyTasks
        }

    }
}
