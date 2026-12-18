package nl.ncaj.compose.plugin.resource.ico

import org.gradle.testkit.runner.GradleRunner
import org.gradle.testkit.runner.TaskOutcome
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class IcoResourcePluginTest {

    @Test
    fun defaultResPackageNameHandlesGroupAndSanitization() {
        assertEquals(
            "nl.ncaj.theme.win9x.components_overview.generated.resources",
            IcoResourcePlugin.defaultResPackageName("nl.ncaj.theme.win9x", "components-overview"),
        )
        assertEquals(
            "my_app.generated.resources",
            IcoResourcePlugin.defaultResPackageName("", "my-app"),
        )
        assertEquals(
            "com.my_org._123app.generated.resources",
            IcoResourcePlugin.defaultResPackageName("com.my-org", "123App"),
        )
    }

    @Test
    fun toKotlinPropertyNameSanitizesSpecialCharactersAndLeadingDigits() {
        assertEquals("directory_open", GenerateIcoResourcesTask.toKotlinPropertyName("directory_open"))
        assertEquals("my_icon_name", GenerateIcoResourcesTask.toKotlinPropertyName("my-icon name"))
        assertEquals("icons_sub_folder", GenerateIcoResourcesTask.toKotlinPropertyName("icons/sub/folder"))
        assertEquals("_3d_cube", GenerateIcoResourcesTask.toKotlinPropertyName("3d-cube"))
        assertEquals("file_1_", GenerateIcoResourcesTask.toKotlinPropertyName("file(1)"))
    }

    @Test
    fun generateTaskHandlesIcoCurSubdirectoriesVisibilityAndConfigCache() {
        val projectDir = Files.createTempDirectory("ico-plugin-test").toFile()
        try {
            File(projectDir, "settings.gradle.kts").writeText(
                """
                rootProject.name = "sample-app"
                """.trimIndent()
            )
            File(projectDir, "build.gradle.kts").writeText(
                """
                import nl.ncaj.compose.plugin.resource.ico.GenerateIcoResourcesTask

                plugins {
                    id("nl.ncaj.resource.ico")
                }

                tasks.register<GenerateIcoResourcesTask>("testGenerateIco") {
                    resourcesLocation.set(layout.projectDirectory.dir("res"))
                    outputLocation.set(layout.buildDirectory.dir("generated/ico"))
                    packageName.set("com.example.custom.res")
                    resClassName.set("CustomRes")
                    packagingDir.set("composeResources/com.example.custom.res")
                    makeAccessorsPublic.set(true)
                }
                """.trimIndent()
            )

            val filesDir = File(projectDir, "res/files").apply { mkdirs() }
            File(filesDir, "directory_open.ico").writeBytes(byteArrayOf(0))
            File(filesDir, "3d-world.ico").writeBytes(byteArrayOf(0))
            File(filesDir, "nested").apply { mkdirs() }
                .resolve("my icon.ico").writeBytes(byteArrayOf(0))
            File(filesDir, "arrow.cur").writeBytes(byteArrayOf(0))
            File(filesDir, "ignored.txt").writeText("not an icon")

            val firstRun = GradleRunner.create()
                .withProjectDir(projectDir)
                .withPluginClasspath()
                .withArguments("testGenerateIco", "--configuration-cache")
                .build()

            assertEquals(TaskOutcome.SUCCESS, firstRun.task(":testGenerateIco")?.outcome)

            val generatedFile = File(projectDir, "build/generated/ico/com/example/custom/res/Ico.kt")
            assertTrue(generatedFile.exists(), "Expected generated Ico.kt at $generatedFile")

            val content = generatedFile.readText()
            assertTrue(content.contains("package com.example.custom.res"), content)
            assertTrue(content.contains("public object IcoResources"), content)
            assertTrue(content.contains("public val CustomRes.ico: IcoResources"), content)
            assertTrue(content.contains("public val directory_open: IcoResource by"), content)
            assertTrue(content.contains("public val _3d_world: IcoResource by"), content)
            assertTrue(content.contains("public val nested_my_icon: IcoResource by"), content)
            assertTrue(
                content.contains("""IcoResource("ico:nested/my icon.ico", "composeResources/com.example.custom.res/files/nested/my icon.ico")"""),
                content,
            )
            assertTrue(content.contains("public object CurResources"), content)
            assertTrue(content.contains("public val CustomRes.cur: CurResources"), content)
            assertTrue(
                content.contains("""IcoResource("cur:arrow.cur", "composeResources/com.example.custom.res/files/arrow.cur")"""),
                content,
            )
            assertFalse(content.contains("ignored"), content)

            // Second run verifies configuration cache reuse + UP-TO-DATE
            val secondRun = GradleRunner.create()
                .withProjectDir(projectDir)
                .withPluginClasspath()
                .withArguments("testGenerateIco", "--configuration-cache")
                .build()

            assertEquals(TaskOutcome.UP_TO_DATE, secondRun.task(":testGenerateIco")?.outcome)
            assertTrue(secondRun.output.contains("Reusing configuration cache"), secondRun.output)
        } finally {
            projectDir.deleteRecursively()
        }
    }

    @Test
    fun generateTaskFailsOnDuplicateSanitizedPropertyNames() {
        val projectDir = Files.createTempDirectory("ico-plugin-dup-test").toFile()
        try {
            File(projectDir, "settings.gradle.kts").writeText("""rootProject.name = "dup-app"""")
            File(projectDir, "build.gradle.kts").writeText(
                """
                import nl.ncaj.compose.plugin.resource.ico.GenerateIcoResourcesTask

                plugins {
                    id("nl.ncaj.resource.ico")
                }

                tasks.register<GenerateIcoResourcesTask>("testGenerateIco") {
                    resourcesLocation.set(layout.projectDirectory.dir("res"))
                    outputLocation.set(layout.buildDirectory.dir("generated/ico"))
                    packageName.set("com.example.res")
                    resClassName.set("Res")
                    packagingDir.set("composeResources/com.example.res")
                    makeAccessorsPublic.set(false)
                }
                """.trimIndent()
            )

            val filesDir = File(projectDir, "res/files").apply { mkdirs() }
            File(filesDir, "my-icon.ico").writeBytes(byteArrayOf(0))
            File(filesDir, "my_icon.ico").writeBytes(byteArrayOf(0))

            val result = GradleRunner.create()
                .withProjectDir(projectDir)
                .withPluginClasspath()
                .withArguments("testGenerateIco")
                .buildAndFail()

            assertTrue(
                result.output.contains("Duplicate ico resource property name 'my_icon'"),
                result.output,
            )
        } finally {
            projectDir.deleteRecursively()
        }
    }
}
