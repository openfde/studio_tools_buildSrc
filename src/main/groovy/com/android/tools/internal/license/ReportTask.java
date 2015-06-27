package com.android.tools.internal.license;

import com.android.tools.internal.artifacts.PomHandler;
import com.android.tools.internal.artifacts.PomHandler.License;
import com.google.common.collect.Lists;
import org.gradle.api.DefaultTask;
import org.gradle.api.Project;
import org.gradle.api.artifacts.Configuration;
import org.gradle.api.artifacts.ModuleVersionIdentifier;
import org.gradle.api.artifacts.ResolvedArtifact;
import org.gradle.api.artifacts.component.ComponentIdentifier;
import org.gradle.api.artifacts.component.ProjectComponentIdentifier;
import org.gradle.api.artifacts.result.DependencyResult;
import org.gradle.api.artifacts.result.ResolvedComponentResult;
import org.gradle.api.artifacts.result.ResolvedDependencyResult;
import org.gradle.api.tasks.TaskAction;

import java.io.File;
import java.io.IOException;
import java.util.*;

public class ReportTask extends DefaultTask {

    private File outputFolder;

    @TaskAction
    public void report() throws IOException {
        Project project = getProject();

        Configuration runtimeConfig = project.getConfigurations().getByName("runtime");

        Map<ModuleVersionIdentifier, List<ResolvedArtifact>> artifacts = collectArtifacts(runtimeConfig);

        Set<? extends DependencyResult> dependencyResultSet = runtimeConfig
                .getIncoming().getResolutionResult().getRoot().getDependencies();

        Set<File> pomFiles = new HashSet<File>();

        for (DependencyResult dependencyResult : dependencyResultSet) {
            if (dependencyResult instanceof ResolvedDependencyResult) {
                processConfig(
                        ((ResolvedDependencyResult) dependencyResult).getSelected(),
                        artifacts,
                        pomFiles);
            }
        }

        for (File pomFile : pomFiles) {
            PomHandler pomHandler = new PomHandler(pomFile);

            ModuleVersionIdentifier artifactName = pomHandler.getArtifactName();
            System.out.println(artifactName);

            List<License> licenses = pomHandler.getLicenses();

            if (!licenses.isEmpty()) {
                for (License license : licenses) {
                    System.out.println("  > " + license.getName());
                    if (license.getUrl() != null) {
                        System.out.println("    " + license.getUrl());
                    }
                    if (license.getComments() != null) {
                        System.out.println("    " + license.getComments());
                    }
                }
            } else {
                // get the parent pom
            }
        }
    }

    public void setOutputFolder(File outputFolder) {
        this.outputFolder = outputFolder;
    }

    public File getOutputFolder() {
        return outputFolder;
    }

    private static Map<ModuleVersionIdentifier, List<ResolvedArtifact>> collectArtifacts(Configuration configuration) {
        Map<ModuleVersionIdentifier, List<ResolvedArtifact>> artifacts = new HashMap<ModuleVersionIdentifier, List<ResolvedArtifact>>();

        Set<ResolvedArtifact> allArtifacts = configuration.getResolvedConfiguration().getResolvedArtifacts();

        for (ResolvedArtifact artifact : allArtifacts) {
            ModuleVersionIdentifier id = artifact.getModuleVersion().getId();
            List<ResolvedArtifact> moduleArtifacts = artifacts.get(id);

            if (moduleArtifacts == null) {
                moduleArtifacts = Lists.newArrayList();
                artifacts.put(id, moduleArtifacts);
            }

            if (!moduleArtifacts.contains(artifact)) {
                moduleArtifacts.add(artifact);
            }
        }

        return artifacts;
    }

    private static void processConfig(
            ResolvedComponentResult resolvedComponentResult,
            Map<ModuleVersionIdentifier, List<ResolvedArtifact>> artifacts,
            Set<File> pomFiles) {

        ModuleVersionIdentifier moduleVersion = resolvedComponentResult.getModuleVersion();

        ComponentIdentifier id = resolvedComponentResult.getId();
        if (!(id instanceof ProjectComponentIdentifier)) {

            List<ResolvedArtifact> moduleArtifacts = artifacts.get(moduleVersion);

            if (moduleArtifacts != null) {
                for (ResolvedArtifact artifact : moduleArtifacts) {
                    File artifactFile = artifact.getFile();
                    String filename = artifactFile.getName().replaceAll(".jar$", ".pom").replaceAll(".aar$", ".pom");

                    // rename the file to get the pom.
                    File pomFile = new File(artifactFile.getParentFile(), filename);

                    if (!pomFile.exists()) {
                        throw new RuntimeException("Missing Pom file for artifact: " + artifactFile);
                    }

                    pomFiles.add(pomFile);
                }
            }
        }

        // then recursively
        Set<? extends DependencyResult> dependencies = resolvedComponentResult.getDependencies();
        for (DependencyResult dependencyResult : dependencies) {
            if (dependencyResult instanceof ResolvedDependencyResult) {
                processConfig(
                        ((ResolvedDependencyResult) dependencyResult).getSelected(),
                        artifacts,
                        pomFiles);
            }
        }
    }

    private static void printIndent(int indent) {
        for (int i = 0 ; i < indent; i++) {
            System.out.print("  ");
        }
    }
}
