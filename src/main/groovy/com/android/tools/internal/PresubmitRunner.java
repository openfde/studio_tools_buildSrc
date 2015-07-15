package com.android.tools.internal;

import com.google.common.base.Charsets;
import com.google.common.base.Joiner;
import com.google.common.base.Splitter;

import com.google.common.collect.ArrayListMultimap;
import com.google.common.collect.Lists;
import com.google.common.collect.Multimap;
import com.google.common.collect.Sets;
import com.google.common.io.Files;
import org.gradle.api.Action;
import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.Task;
import org.gradle.api.artifacts.Configuration;
import org.gradle.api.artifacts.Dependency;
import org.gradle.api.artifacts.ProjectDependency;
import org.gradle.api.logging.LogLevel;
import org.gradle.api.logging.Logger;

import java.io.File;
import java.io.IOException;
import java.util.Collection;
import java.util.List;
import java.util.Set;

/**
 * When passed a ":"-separated list of absolute paths of changed files
 * e.g. -Pcom.android.build.presubmitChangedFiles=/path/to/1:/other/path
 * creates a runPresubmitTests task that depends on the tests tasks of all the subprojects that have been changed,
 * and all subprojects that transitively depend on those subprojects
 */
public class PresubmitRunner implements Plugin<Project> {

    private static final String PRESUBMIT_FILES_PROPERTY = "com.android.build.presubmitChangedFiles";

    @Override
    public void apply(final Project project) {

        if (project.hasProperty(PRESUBMIT_FILES_PROPERTY)) {
            final Logger logger = project.getLogger();
            logger.info("Creating presubmit task.");

            final Task runPresubmitTestsTask = project.getTasks().create("runPresubmitTests");
            runPresubmitTestsTask.setGroup("verification");

            final Iterable<String> files;
            try {
                files = Files.readLines(new File((String) project.property(PRESUBMIT_FILES_PROPERTY)), Charsets.UTF_8);
            } catch (IOException e) {
                project.getLogger().error("Unable to read presubmit file", e);
                return;
            }

            project.subprojects(new Action<Project>() {
                @Override
                public void execute(final Project subProject) {
                    // Find projects that contain files that have changed.
                    String subProjectPath = subProject.getProjectDir().toString();
                    for (String file : files) {
                        if (file.startsWith(subProjectPath)) {
                            Object subProjectTestTask = subProject.getTasks().findByName("buildDependents");
                            if (subProjectTestTask != null) {
                                runPresubmitTestsTask.dependsOn(subProjectTestTask);
                            }
                            break;
                        }
                    }
                }
            });
        }
    }

}
