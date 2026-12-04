// Root project: declares every plugin once (apply false) so all modules share
// one classpath, merges coverage from every module for the gate's reports,
// and runs the dependency analysis over the whole build.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.hilt) apply false
    alias(libs.plugins.detekt) apply false
    alias(libs.plugins.roborazzi) apply false
    alias(libs.plugins.kover)
    alias(libs.plugins.dependency.analysis)
}

// Every module's coverage goes into one report (build/reports/kover/report.xml),
// which scripts/diff-coverage.py reads. A new module is picked up automatically.
dependencies {
    subprojects.filter { it.buildFile.exists() }.forEach { kover(project(it.path)) }
}

kover {
    reports {
        filters {
            excludes {
                // Generated code only. Never add hand-written classes here.
                annotatedBy("dagger.internal.DaggerGenerated", "javax.annotation.processing.Generated")
                classes(
                    "*.BuildConfig",
                    "*Hilt_*",
                    "*_*Factory",
                    "*_*Factory\$*",
                    "*_HiltModules*",
                    "*_MembersInjector",
                    "*_GeneratedInjector",
                    "*_Impl",
                    "*_Impl\$*",
                    "hilt_aggregated_deps.*",
                    "dagger.hilt.internal.aggregatedroot.codegen.*",
                    "*ComposableSingletons*",
                    "*.R",
                    "*.R\$*",
                )
            }
        }
        verify {
            rule("Whole-project coverage") {
                bound {
                    minValue = 95
                    coverageUnits = kotlinx.kover.gradle.plugin.dsl.CoverageUnit.LINE
                }
                bound {
                    minValue = 75
                    coverageUnits = kotlinx.kover.gradle.plugin.dsl.CoverageUnit.BRANCH
                }
            }
        }
    }
}

// Unused, misplaced and mis-scoped dependencies fail the gate (the Gradle
// counterpart of WiredFE's knip). Advice to re-declare transitive
// dependencies is off: it churns with every library's internals.
dependencyAnalysis {
    issues {
        all {
            onUnusedDependencies { severity("fail") }
            onIncorrectConfiguration { severity("fail") }
            onCompileOnly { severity("fail") }
            onRuntimeOnly { severity("fail") }
            onUnusedAnnotationProcessors { severity("fail") }
            onRedundantPlugins { severity("fail") }
            onUsedTransitiveDependencies { severity("ignore") }
        }
    }
}
