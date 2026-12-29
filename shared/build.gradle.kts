import com.google.devtools.ksp.gradle.KspAATask
import io.gitlab.arturbosch.detekt.Detekt
import java.io.File
import org.gradle.api.DefaultTask
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.Directory
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Provider
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.process.CommandLineArgumentProvider
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.ksp)
    alias(libs.plugins.metro)
    alias(libs.plugins.detekt)
    alias(libs.plugins.ktlint)
}

kotlin {
    android {
        namespace = "software.mazur.qrezzy.shared"
        compileSdk = 36
        minSdk = 28
        withHostTest {}
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
    }

    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonMain.dependencies {
            api(libs.kotlinx.coroutines.core)
            api(libs.androidx.room.runtime)
            implementation(libs.androidx.sqlite.bundled)
        }

        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
            implementation(project(":shared-test"))
        }
    }
}

class RoomSchemaArgProvider(
    @get:OutputDirectory
    val schemaOutputDir: Provider<Directory>
) : CommandLineArgumentProvider {
    override fun asArguments(): Iterable<String> = listOf("room.schemaLocation=${schemaOutputDir.get().asFile.path}")
}

data class DeclaredRoomSchema(val databaseFqn: String, val version: Int) {
    val relativePath: String get() = "$databaseFqn/$version.json"

    companion object {
        fun resolve(databaseFile: File): DeclaredRoomSchema {
            val source = databaseFile.readText()
            val packageName = Regex("""^\s*package\s+([\w.]+)""", RegexOption.MULTILINE)
                .find(source)
                ?.groupValues
                ?.get(1)
                ?: error("Unable to determine package name in ${databaseFile.path}")
            val className = Regex("""\babstract\s+class\s+(\w+)\s*:\s*RoomDatabase\b""")
                .find(source)
                ?.groupValues
                ?.get(1)
                ?: error("Unable to determine RoomDatabase subclass name in ${databaseFile.path}")
            val databaseAnnotation = Regex("""@Database\s*\((.*?)\)""", RegexOption.DOT_MATCHES_ALL)
                .find(source)
                ?.groupValues
                ?.get(1)
                ?: error("Unable to find @Database annotation in ${databaseFile.path}")
            val versionExpr = Regex("""\bversion\s*=\s*([A-Za-z0-9_.]+)""")
                .find(databaseAnnotation)
                ?.groupValues
                ?.get(1)
                ?: error("Unable to find @Database(version = ...) in ${databaseFile.path}")
            val version = versionExpr.toIntOrNull() ?: run {
                val constantName = versionExpr.substringAfterLast('.')
                Regex("""\bconst\s+val\s+${Regex.escape(constantName)}(?:\s*:\s*Int)?\s*=\s*(\d+)""")
                    .find(source)
                    ?.groupValues
                    ?.get(1)
                    ?.toIntOrNull()
                    ?: error("Unable to resolve Room database version constant '$versionExpr' in ${databaseFile.path}")
            }
            return DeclaredRoomSchema(databaseFqn = "$packageName.$className", version = version)
        }
    }
}

abstract class VerifyRoomSchemasTask : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val databaseSourceFile: RegularFileProperty

    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val referenceSchemaDir: DirectoryProperty

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val targetSchemaDirs: ConfigurableFileCollection

    @get:OutputFile
    abstract val reportFile: RegularFileProperty

    @TaskAction
    fun verify() {
        val declaredSchema = DeclaredRoomSchema.resolve(databaseSourceFile.get().asFile)
        val expectedRelativePath = declaredSchema.relativePath
        val referenceFiles = readSchemaFiles(referenceSchemaDir.get().asFile)
        check(referenceFiles.isNotEmpty()) {
            "No reference Room schema JSON files found in ${referenceSchemaDir.get().asFile}"
        }

        val resolvedDirs = targetSchemaDirs.files.sortedBy { it.name }
        check(resolvedDirs.isNotEmpty()) { "No target Room schema directories configured" }

        val generatedByTarget = resolvedDirs.map { dir ->
            val generatedFile = dir.resolve(expectedRelativePath)
            check(generatedFile.isFile) {
                "Expected generated Room schema for ${dir.name} at $expectedRelativePath was not found in $dir"
            }
            dir.name to generatedFile.readText()
        }

        val (baselineTargetName, baselineContent) = generatedByTarget.first()
        generatedByTarget.drop(1).forEach { (targetName, content) ->
            check(content == baselineContent) {
                "Room schema content mismatch between $baselineTargetName and $targetName at $expectedRelativePath"
            }
        }

        val referenceContent = referenceFiles[expectedRelativePath]
        check(referenceContent != null) {
            "Missing versioned Room schema at $expectedRelativePath. Run :shared:exportRoomSchemas if intentional."
        }
        check(baselineContent == referenceContent) {
            "Room schema mismatch at $expectedRelativePath. Run :shared:exportRoomSchemas if intentional."
        }

        val latestReferenceVersion = latestSchemaVersionForDatabase(referenceFiles.keys, declaredSchema.databaseFqn)
        check(latestReferenceVersion == declaredSchema.version) {
            "Latest versioned Room schema for ${declaredSchema.databaseFqn} is v$latestReferenceVersion, " +
                "but ${databaseSourceFile.get().asFile.name} declares v${declaredSchema.version}."
        }

        val summary = buildString {
            appendLine("Verified targets: ${resolvedDirs.joinToString { it.name }}")
            appendLine("Verified current schema: $expectedRelativePath")
            appendLine("Versioned schemas in repo: ${referenceFiles.keys.joinToString()}")
        }
        reportFile.get().asFile.apply {
            parentFile.mkdirs()
            writeText(summary)
        }
    }

    private fun latestSchemaVersionForDatabase(paths: Set<String>, databaseFqn: String): Int? = paths
        .mapNotNull { relativePath ->
            val separatorIndex = relativePath.lastIndexOf('/')
            val databaseDir = if (separatorIndex >= 0) relativePath.substring(0, separatorIndex) else ""
            if (databaseDir != databaseFqn) return@mapNotNull null
            relativePath.substring(separatorIndex + 1).removeSuffix(".json").toIntOrNull()
        }
        .maxOrNull()

    private fun readSchemaFiles(root: File): Map<String, String> {
        if (!root.exists()) return emptyMap()
        return root.walkTopDown()
            .filter { it.isFile && it.extension == "json" }
            .associate { file ->
                file.relativeTo(root).invariantSeparatorsPath to file.readText()
            }
            .toSortedMap()
    }
}

abstract class ExportRoomSchemaTask : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val databaseSourceFile: RegularFileProperty

    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val sourceSchemaDir: DirectoryProperty

    @get:OutputDirectory
    abstract val targetSchemaDir: DirectoryProperty

    @TaskAction
    fun export() {
        val declaredSchema = DeclaredRoomSchema.resolve(databaseSourceFile.get().asFile)
        val sourceFile = sourceSchemaDir.get().asFile.resolve(declaredSchema.relativePath)
        check(sourceFile.isFile) {
            "Generated Room schema ${declaredSchema.relativePath} was not found in ${sourceSchemaDir.get().asFile}"
        }
        val targetFile = targetSchemaDir.get().asFile.resolve(declaredSchema.relativePath)
        targetFile.parentFile.mkdirs()
        sourceFile.copyTo(targetFile, overwrite = true)
    }
}

val roomSchemaTargetTasks = listOf("kspAndroidMain", "kspKotlinIosArm64", "kspKotlinIosSimulatorArm64")
val roomSchemaDirsByTask = roomSchemaTargetTasks.associateWith { taskName ->
    layout.buildDirectory.dir("intermediates/room/schemas/$taskName")
}

tasks.withType<KspAATask>().configureEach {
    val schemaOutputDir = roomSchemaDirsByTask[name]
    if (schemaOutputDir != null) {
        commandLineArgumentProviders.add(RoomSchemaArgProvider(schemaOutputDir))
    }
}

val versionedSchemasDir = layout.projectDirectory.dir("schemas")
val databaseDeclarationFile = layout.projectDirectory.file(
    "src/commonMain/kotlin/software/mazur/qrezzy/data/database/QrezzyDatabase.kt"
)

tasks.register<VerifyRoomSchemasTask>("verifyAndroidRoomSchemas") {
    group = "verification"
    description = "Verifies Android Room schema export matches versioned shared/schemas."
    dependsOn("kspAndroidMain")
    databaseSourceFile.set(databaseDeclarationFile)
    referenceSchemaDir.set(versionedSchemasDir)
    targetSchemaDirs.from(roomSchemaDirsByTask.getValue("kspAndroidMain"))
    reportFile.set(layout.buildDirectory.file("reports/room/verify-android-schemas.txt"))
}

tasks.register<VerifyRoomSchemasTask>("verifyRoomSchemas") {
    group = "verification"
    description = "Verifies Android, iosArm64, and iosSimulatorArm64 Room schema exports are identical and match shared/schemas."
    dependsOn(roomSchemaTargetTasks)
    databaseSourceFile.set(databaseDeclarationFile)
    referenceSchemaDir.set(versionedSchemasDir)
    roomSchemaDirsByTask.values.forEach { dirProvider ->
        targetSchemaDirs.from(dirProvider)
    }
    reportFile.set(layout.buildDirectory.file("reports/room/verify-all-schemas.txt"))
}

tasks.register<ExportRoomSchemaTask>("exportRoomSchemas") {
    group = "verification"
    description = "Exports the current Android Room schema into versioned shared/schemas while preserving history."
    dependsOn("kspAndroidMain")
    databaseSourceFile.set(databaseDeclarationFile)
    sourceSchemaDir.set(roomSchemaDirsByTask.getValue("kspAndroidMain"))
    targetSchemaDir.set(versionedSchemasDir)
}

dependencies {
    add("kspAndroid", libs.androidx.room.compiler)
    add("kspIosArm64", libs.androidx.room.compiler)
    add("kspIosSimulatorArm64", libs.androidx.room.compiler)
}

detekt {
    buildUponDefaultConfig = true
    allRules = false
    source.setFrom(layout.projectDirectory.dir("src"))
    config.setFrom("$rootDir/config/detekt/detekt.yml")
}

tasks.withType<Detekt>().configureEach {
    jvmTarget = JvmTarget.JVM_17.target
}

ktlint {
    android.set(true)
    ignoreFailures.set(false)
    filter {
        exclude { it.file.path.replace('\\', '/').contains("/build/generated/") }
    }
}
