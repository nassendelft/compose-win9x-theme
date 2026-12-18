package nl.ncaj.compose.plugin.resource.ico

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.tasks.TaskProvider
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.findByType
import org.gradle.kotlin.dsl.register
import org.jetbrains.compose.ComposeExtension
import org.jetbrains.compose.resources.ResourcesExtension
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

class IcoResourcePlugin : Plugin<Project> {
    override fun apply(project: Project) {
        project.plugins.withId(KOTLIN_MULTIPLATFORM_PLUGIN_ID) {
            val generateTask = configureKotlinMultiplatform(project)

            // Registering afterEvaluate inside withId("org.jetbrains.compose") guarantees it runs
            // after Compose Multiplatform's own afterEvaluate has created its resource tasks
            // and after any compose.resources { ... } block has been configured.
            project.plugins.withId(COMPOSE_PLUGIN_ID) {
                project.afterEvaluate {
                    ComposeResourcesWiring.wire(project, generateTask)
                }
            }
        }

        project.afterEvaluate {
            if (!project.plugins.hasPlugin(KOTLIN_MULTIPLATFORM_PLUGIN_ID)) {
                project.logger.warn("Kotlin multiplatform plugin is not applied; skipping ICO resource generation.")
            }
        }
    }

    private fun configureKotlinMultiplatform(project: Project): TaskProvider<GenerateIcoResourcesTask> {
        val outputDir = project.layout.buildDirectory.dir(
            "generated/compose/icoResourceGenerator/kotlin/commonMain",
        )

        val generateTask = project.tasks.register<GenerateIcoResourcesTask>("generateIcoResources") {
            outputLocation.set(outputDir)
            resClassName.convention("Res")
            makeAccessorsPublic.convention(false)
        }

        // Compute fallback package/packagingDir conventions after project.group is configured.
        project.afterEvaluate {
            val defaultPkg = defaultResPackageName(project.group.toString(), project.name)
            generateTask.configure {
                packageName.convention(defaultPkg)
                packagingDir.convention("composeResources/$defaultPkg")
            }

            if (PREPARE_KOTLIN_IDEA_IMPORT_TASK in project.tasks.names) {
                project.tasks.named(PREPARE_KOTLIN_IDEA_IMPORT_TASK).configure {
                    dependsOn(generateTask)
                }
            }
        }

        project.extensions.configure<KotlinMultiplatformExtension> {
            sourceSets.commonMain.configure {
                kotlin.srcDir(generateTask.flatMap { it.outputLocation })
            }
        }

        return generateTask
    }

    internal companion object {
        private const val KOTLIN_MULTIPLATFORM_PLUGIN_ID = "org.jetbrains.kotlin.multiplatform"
        private const val COMPOSE_PLUGIN_ID = "org.jetbrains.compose"
        private const val PREPARE_KOTLIN_IDEA_IMPORT_TASK = "prepareKotlinIdeaImport"

        internal fun defaultResPackageName(group: String, projectName: String): String {
            val sanitizedProject = sanitizePackageSegment(projectName)
            val sanitizedGroup = group
                .splitToSequence('.')
                .map { sanitizePackageSegment(it) }
                .filter { it.isNotEmpty() }
                .joinToString(".")
            return if (sanitizedGroup.isEmpty()) {
                "$sanitizedProject.generated.resources"
            } else {
                "$sanitizedGroup.$sanitizedProject.generated.resources"
            }
        }

        private fun sanitizePackageSegment(segment: String): String {
            if (segment.isBlank()) return ""
            val cleaned = segment
                .lowercase()
                .map { if ((it.isLetterOrDigit()) || (it == '_')) it else '_' }
                .joinToString("")
            return if (cleaned.firstOrNull()?.isDigit() == true) "_$cleaned" else cleaned
        }
    }
}

private object ComposeResourcesWiring {
    private const val PREPARE_COMPOSE_RESOURCES_TASK = "prepareComposeResourcesTaskForCommonMain"
    private const val GENERATE_RESOURCE_ACCESSORS_TASK = "generateResourceAccessorsForCommonMain"

    fun wire(
        project: Project,
        generateTask: TaskProvider<GenerateIcoResourcesTask>,
    ) {
        val resourcesExtension = project.extensions
            .findByType<ComposeExtension>()
            ?.extensions
            ?.findByType<ResourcesExtension>()

        val defaultPkg = IcoResourcePlugin.defaultResPackageName(
            group = project.group.toString(),
            projectName = project.name,
        )
        val resolvedPkg = resourcesExtension?.packageOfResClass?.takeIf { it.isNotBlank() } ?: defaultPkg
        val resolvedResName = resourcesExtension?.nameOfResClass?.takeIf { it.isNotBlank() } ?: "Res"
        val resolvedPublic = resourcesExtension?.publicResClass ?: false

        val taskNames = project.tasks.names
        val layout = project.layout

        generateTask.configure {
            packageName.set(resolvedPkg)
            resClassName.set(resolvedResName)
            packagingDir.set("composeResources/$resolvedPkg")
            makeAccessorsPublic.set(resolvedPublic)

            if (PREPARE_COMPOSE_RESOURCES_TASK in taskNames) {
                val prepareProvider = project.tasks.named(PREPARE_COMPOSE_RESOURCES_TASK)
                dependsOn(prepareProvider)
                resourcesLocation.set(
                    layout.dir(
                        prepareProvider.flatMap { it.outputs.files.elements }.map { it.single().asFile },
                    ),
                )
            }
        }

        if (GENERATE_RESOURCE_ACCESSORS_TASK in taskNames) {
            project.tasks.named(GENERATE_RESOURCE_ACCESSORS_TASK).configure {
                finalizedBy(generateTask)
            }
        }
    }
}
