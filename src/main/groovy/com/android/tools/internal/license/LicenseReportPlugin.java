package com.android.tools.internal.license;

import org.gradle.api.Plugin;
import org.gradle.api.Project;

import java.io.File;

/**
 */
public class LicenseReportPlugin implements Plugin<Project> {
    @Override
    public void apply(Project project) {

        ReportTask licenseReport = project.getTasks().create("licenseReport", ReportTask.class);
        licenseReport.setOutputFolder(new File(project.getBuildDir(), "reports/license"));

        licenseReport.dependsOn(project.getConfigurations());
    }
}
