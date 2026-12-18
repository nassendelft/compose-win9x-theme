package nl.ncaj.compose.plugin.resource.ico

import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.FileSpec
import com.squareup.kotlinpoet.FunSpec
import com.squareup.kotlinpoet.KModifier
import com.squareup.kotlinpoet.PropertySpec
import com.squareup.kotlinpoet.TypeSpec
import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import java.io.File

@CacheableTask
abstract class GenerateIcoResourcesTask : DefaultTask() {

    @get:InputDirectory
    @get:Optional
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val resourcesLocation: DirectoryProperty

    @get:OutputDirectory
    abstract val outputLocation: DirectoryProperty

    @get:Input
    abstract val packageName: Property<String>

    @get:Input
    abstract val resClassName: Property<String>

    @get:Input
    abstract val packagingDir: Property<String>

    @get:Input
    abstract val makeAccessorsPublic: Property<Boolean>

    @TaskAction
    fun execute() {
        val outputDir = outputLocation.get().asFile
        if (outputDir.exists()) {
            outputDir.deleteRecursively()
        }
        outputDir.mkdirs()

        val pkg = packageName.get()
        val resClass = ClassName(pkg, resClassName.get())
        val pkgDir = packagingDir.get().trimEnd('/')
        val visibility = if (makeAccessorsPublic.get()) KModifier.PUBLIC else KModifier.INTERNAL
        val icoResourceClass = ClassName("nl.ncaj.compose.resource.ico", "IcoResource")

        val filesDir = resourcesLocation.orNull?.asFile?.let { File(it, "files") }
        val discoveredFiles = if (filesDir != null && filesDir.isDirectory) {
            filesDir.walkTopDown()
                .filter { it.isFile }
                .sortedBy { it.relativeTo(filesDir).invariantSeparatorsPath }
                .toList()
        } else {
            emptyList()
        }

        val icoFiles = discoveredFiles.filter { it.extension.equals("ico", ignoreCase = true) }
        val curFiles = discoveredFiles.filter { it.extension.equals("cur", ignoreCase = true) }

        val icoResourcesClass = ClassName(pkg, "IcoResources")
        val icoResourcesTypeSpec = buildResourceObject(
            objectClass = icoResourcesClass,
            resourceTypeClass = icoResourceClass,
            visibility = visibility,
            filesDir = filesDir,
            files = icoFiles,
            idPrefix = "ico",
            packagingDir = pkgDir,
        )

        val fileSpecBuilder = FileSpec.builder(pkg, "Ico")
            .addType(icoResourcesTypeSpec)
            .addProperty(
                PropertySpec.builder("ico", icoResourcesClass, visibility)
                    .receiver(resClass)
                    .getter(
                        FunSpec.getterBuilder()
                            .addCode("return %T", icoResourcesClass)
                            .build()
                    )
                    .build()
            )

        if (curFiles.isNotEmpty()) {
            val curResourcesClass = ClassName(pkg, "CurResources")
            val curResourcesTypeSpec = buildResourceObject(
                objectClass = curResourcesClass,
                resourceTypeClass = icoResourceClass,
                visibility = visibility,
                filesDir = filesDir,
                files = curFiles,
                idPrefix = "cur",
                packagingDir = pkgDir,
            )
            fileSpecBuilder
                .addType(curResourcesTypeSpec)
                .addProperty(
                    PropertySpec.builder("cur", curResourcesClass, visibility)
                        .receiver(resClass)
                        .getter(
                            FunSpec.getterBuilder()
                                .addCode("return %T", curResourcesClass)
                                .build()
                        )
                        .build()
                )
        }

        fileSpecBuilder.build().writeTo(outputDir)
    }

    private fun buildResourceObject(
        objectClass: ClassName,
        resourceTypeClass: ClassName,
        visibility: KModifier,
        filesDir: File?,
        files: List<File>,
        idPrefix: String,
        packagingDir: String,
    ): TypeSpec {
        val builder = TypeSpec.objectBuilder(objectClass)
            .addModifiers(visibility)

        val seenPropertyNames = mutableMapOf<String, String>()
        files.forEach { file ->
            val relativePath = if (filesDir != null) {
                file.relativeTo(filesDir).invariantSeparatorsPath
            } else {
                file.name
            }
            val relativeWithoutExt = relativePath.substringBeforeLast('.')
            val propertyName = toKotlinPropertyName(relativeWithoutExt)

            val previousPath = seenPropertyNames.put(propertyName, relativePath)
            check(previousPath == null) {
                "Duplicate $idPrefix resource property name '$propertyName' for files '$previousPath' and '$relativePath'"
            }

            val resourcePath = "$packagingDir/files/$relativePath"
            builder.addProperty(
                PropertySpec.builder(propertyName, resourceTypeClass)
                    .addModifiers(KModifier.PUBLIC)
                    .delegate(
                        CodeBlock.of(
                            "lazy { %T(%S, %S) }",
                            resourceTypeClass,
                            "$idPrefix:$relativePath",
                            resourcePath,
                        )
                    )
                    .build()
            )
        }
        return builder.build()
    }

    internal companion object {
        internal fun toKotlinPropertyName(relativePathWithoutExtension: String): String {
            val sanitized = buildString(relativePathWithoutExtension.length) {
                for (ch in relativePathWithoutExtension) {
                    if (ch.isLetterOrDigit() || ch == '_') {
                        append(ch)
                    } else {
                        append('_')
                    }
                }
            }
            return when {
                sanitized.isEmpty() -> "_"
                sanitized[0].isDigit() -> "_$sanitized"
                else -> sanitized
            }
        }
    }
}
