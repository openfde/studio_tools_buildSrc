package com.android.tools.internal.sdk.base

import org.gradle.api.Project

/**
 * Created by xav on 5/8/14.
 */
class BaseSdkPlugin {

    Project project

    File sdkRoot

    protected void apply(Project project) {
        this.project = project

        //noinspection GrUnresolvedAccess
        //noinspection GroovyAssignabilityCheck
        sdkRoot = new File(project.rootProject.ext.androidHostOut, "sdk")
    }

    protected File getSdkRoot() {
        return sdkRoot
    }
}
