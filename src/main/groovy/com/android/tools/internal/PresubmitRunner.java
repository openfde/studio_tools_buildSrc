package com.android.tools.internal;

import com.google.common.base.Joiner;
import com.google.common.base.Splitter;

import com.google.common.collect.ArrayListMultimap;
import com.google.common.collect.Lists;
import com.google.common.collect.Multimap;
import com.google.common.collect.Sets;
import org.gradle.api.Action;
import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.Task;
import org.gradle.api.artifacts.Configuration;
import org.gradle.api.artifacts.Dependency;
import org.gradle.api.artifacts.ProjectDependency;
import org.gradle.api.logging.LogLevel;
import org.gradle.api.logging.Logger;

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

            final Iterable<String> files = Splitter.on(':').split((String) project.property(PRESUBMIT_FILES_PROPERTY));

            // multimap from a subproject path to a projects that depends on that project.
            final Multimap<String, Project> projectDepends = ArrayListMultimap.create();

            // list of projects that contain files that have changed
            final List<Project> subprojectsTouched = Lists.newArrayList();


            // This loop
            project.subprojects(new Action<Project>() {
                @Override
                public void execute(final Project subProject) {
                    // Create graph of dependencies,
                    Configuration compile = subProject.getConfigurations().getAsMap().get("compile");
                    if (compile != null) {
                        compile.getDependencies().all(new Action<Dependency>() {
                            @Override
                            public void execute(Dependency dependency) {
                                if (dependency instanceof ProjectDependency) {
                                    projectDepends.put(
                                            ((ProjectDependency) dependency).getDependencyProject().getPath(),
                                            subProject);
                                }
                            }
                        });
                    }

                    // Find projects that contain files that have changed.
                    String subProjectPath = subProject.getProjectDir().toString();
                    for (String file : files) {
                        if (file.startsWith(subProjectPath)) {
                            Object subProjectTestTask = subProject.getTasks().findByName("test");
                            if (subProjectTestTask != null) {
                                subprojectsTouched.add(subProject);
                                runPresubmitTestsTask.dependsOn(subProjectTestTask);
                            }
                            break;
                        }
                    }
                }
            });

            if (logger.isEnabled(LogLevel.INFO)) {
                logger.info("Subprojects touched" + Joiner.on(", ").join(subprojectsTouched));
            }

            Set<String> subprojectsToTest = Sets.newHashSet();

            addAllProjectsThatDependOnThese(subprojectsTouched, projectDepends, subprojectsToTest);

            if (logger.isEnabled(LogLevel.INFO)) {
                logger.info("Subprojects to test" + Joiner.on(", ").join(subprojectsToTest));
            }

            for (String subproject: subprojectsToTest) {
                runPresubmitTestsTask.dependsOn(subproject + ":test");
            }
        }
    }


    private void addAllProjectsThatDependOnThese(Collection<Project> touchedProjects,
                                                 Multimap<String, Project> depends,
                                                 Set<String> accumulator) {
        for (Project project: touchedProjects) {
            accumulator.add(project.getPath());
            addAllProjectsThatDependOnThese(depends.get(project.getPath()), depends, accumulator);
        }
    }
}
