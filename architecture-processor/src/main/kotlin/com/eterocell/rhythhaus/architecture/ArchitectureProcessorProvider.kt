package com.eterocell.rhythhaus.architecture

import com.google.devtools.ksp.processing.Resolver
import com.google.devtools.ksp.processing.SymbolProcessor
import com.google.devtools.ksp.processing.SymbolProcessorEnvironment
import com.google.devtools.ksp.processing.SymbolProcessorProvider
import com.google.devtools.ksp.symbol.FileLocation
import com.google.devtools.ksp.symbol.KSAnnotated
import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.google.devtools.ksp.symbol.KSDeclaration
import com.google.devtools.ksp.symbol.KSFile
import com.google.devtools.ksp.symbol.KSFunctionDeclaration
import com.google.devtools.ksp.symbol.KSNode
import com.google.devtools.ksp.symbol.Modifier
import com.google.devtools.ksp.symbol.Origin
import java.io.File
import java.nio.file.Path

public class ArchitectureProcessorProvider : SymbolProcessorProvider {
    override fun create(
        environment: SymbolProcessorEnvironment
    ): SymbolProcessor {
        val modulePath = environment.requiredOption("architecture.module")
        // An explicitly empty root list is meaningful: nothing is allowed, so
        // every production
        // file reports ARCH-PACKAGE. A missing option is a configuration error.
        val packageRoots =
            environment
                .option("architecture.packageRoots")
                ?.split(',')
                ?.map(String::trim)
                ?.filter(String::isNotBlank)
                .orEmpty()
        val sourceRoots =
            environment
                .requiredOption("architecture.sourceRoots")
                .split(File.pathSeparator)
                .map(String::trim)
                .filter(String::isNotBlank)
                .map(::File)
        require(sourceRoots.isNotEmpty()) {
            "The architecture processor received no source roots; the architecture check would " +
                "silently validate nothing."
        }
        return ArchitectureProcessor(
            modulePath = modulePath,
            packageRoots = packageRoots,
            sourceRoots = sourceRoots,
            environment = environment,
        )
    }
}

private fun SymbolProcessorEnvironment.option(name: String): String? =
    options[name]

private fun SymbolProcessorEnvironment.requiredOption(name: String): String =
    options[name]?.takeIf(String::isNotBlank)
        ?: throw IllegalArgumentException(
            "Missing required KSP option '$name'; the architecture convention plugin must pass it.",
        )

private class ArchitectureProcessor(
    private val modulePath: String,
    private val packageRoots: List<String>,
    private val sourceRoots: List<File>,
    private val environment: SymbolProcessorEnvironment,
) : SymbolProcessor {
    private var processedInitialInput: Boolean = false

    override fun process(resolver: Resolver): List<KSAnnotated> {
        if (processedInitialInput) return emptyList()
        processedInitialInput = true
        val diagnostics: MutableMap<String, KSNode> = sortedMapOf()
        resolver
            .getNewFiles()
            .filter { it.origin == Origin.KOTLIN && it.isProductionSource() }
            .sortedBy(KSFile::filePath)
            .forEach { file ->
                validatePackage(file, diagnostics)
                file.declarations
                    .flatMap(KSDeclaration::allDeclarations)
                    .forEach {
                        validateKDoc(it, diagnostics)
                        validateLibraryPublicCallableContract(it, diagnostics)
                    }
            }
        diagnostics.forEach { (message, node) ->
            environment.logger.error(message, node)
        }
        return emptyList()
    }

    private fun validatePackage(
        file: KSFile,
        diagnostics: MutableMap<String, KSNode>
    ) {
        val packageName = file.packageName.asString()
        if (packageRoots.none {
            packageName == it || packageName.startsWith("$it.")
        }) {
            report(
                diagnostics,
                "ARCH-PACKAGE $modulePath:${relativePath(file)} ($packageName)",
                file)
        }
    }

    private fun validateKDoc(
        declaration: KSDeclaration,
        diagnostics: MutableMap<String, KSNode>
    ) {
        if (declaration.origin == Origin.SYNTHETIC) return
        // An override inherits the documentation contract of the declaration it
        // overrides
        // (`equals`/`hashCode`, interface members), so it is never asked for
        // its own KDoc.
        if (declaration.modifiers.any { it == Modifier.OVERRIDE }) return
        if (declaration.isPublicApi() &&
            declaration.qualifiedName != null &&
            declaration.docString.isNullOrBlank()) {
            report(
                diagnostics,
                "ARCH-KDOC $modulePath:${declaration.identity()}",
                declaration)
        }
    }

    @Suppress("ComplexCondition")
    private fun validateLibraryPublicCallableContract(
        declaration: KSDeclaration,
        diagnostics: MutableMap<String, KSNode>,
    ) {
        if (modulePath != ":feature:library:impl" ||
            declaration !is KSFunctionDeclaration ||
            declaration.origin == Origin.SYNTHETIC ||
            declaration.modifiers.any { it == Modifier.OVERRIDE } ||
            !declaration.isPublicApi() ||
            declaration.qualifiedName == null)
            return

        val docString = declaration.docString.orEmpty()
        declaration.parameters.forEach { parameter ->
            val name = parameter.name?.asString() ?: return@forEach
            // Kotlin identifiers may be backticked, so the name must be escaped
            // for the regex.
            if (!docString.contains(
                Regex("@param\\s+${Regex.escape(name)}(?:\\s|$)"))) {
                report(
                    diagnostics,
                    "ARCH-KDOC $modulePath:${declaration.identity()} missing @param $name",
                    declaration,
                )
            }
            if (parameter.hasDefault &&
                !isAllowedLibraryDefault(declaration, name)) {
                report(
                    diagnostics,
                    "ARCH-DEFAULT $modulePath:${declaration.identity()} ($name)",
                    declaration,
                )
            }
        }
    }

    private fun isAllowedLibraryDefault(
        declaration: KSFunctionDeclaration,
        parameterName: String
    ): Boolean {
        val owner = declaration.parentDeclaration?.qualifiedName?.asString()
        val callable = declaration.qualifiedName?.asString()
        return (owner == LIBRARY_SCAN_PROGRESS &&
            parameterName in SCAN_PROGRESS_DEFAULTS) ||
            (callable == LIBRARY_SCANNER_SCAN &&
                parameterName in SCANNER_DEFAULT_PARAMETERS) ||
            (owner == PLATFORM_FOLDER_PICK_FAILURE &&
                parameterName == "cause") ||
            (callable in COMPOSE_CALLBACK_TARGETS &&
                parameterName in EDIT_METADATA_CALLBACKS)
    }

    private fun report(
        diagnostics: MutableMap<String, KSNode>,
        message: String,
        node: KSNode
    ) {
        diagnostics.putIfAbsent(message, node)
    }

    private fun relativePath(file: KSFile): String {
        val sourceRoot = file.sourceRoot() ?: return "<unsupported>"
        val filePath = File(file.filePath).absoluteFile.toPath().normalize()
        return sourceRoot
            .relativize(filePath)
            .toString()
            .replace(File.separatorChar, '/')
    }

    private fun KSFile.isProductionSource(): Boolean =
        sourceRoot()?.let { !it.isGeneratedSourceRoot() } == true

    private fun KSFile.sourceRoot(): Path? {
        val filePath = File(filePath).absoluteFile.toPath().normalize()
        return sourceRoots
            .map { it.absoluteFile.toPath().normalize() }
            .filter { filePath.startsWith(it) }
            .maxByOrNull { it.nameCount }
    }

    private fun Path.isGeneratedSourceRoot(): Boolean =
        zipWithNext().any { (parent, child) ->
            parent.toString() == "build" && child.toString() == "generated"
        }

    private fun KSDeclaration.identity(): String {
        val file =
            containingFile
                ?: return "<unsupported>:?:? (${qualifiedName?.asString().orEmpty()})"
        val position = location as? FileLocation
        return "${relativePath(file)}:${position?.lineNumber ?: "?"} (${qualifiedName?.asString().orEmpty()})"
    }
}

private const val LIBRARY_PACKAGE = "com.eterocell.rhythhaus.library"
private const val LIBRARY_SCAN_PROGRESS = "$LIBRARY_PACKAGE.ScanProgress"
private const val LIBRARY_SCANNER_SCAN = "$LIBRARY_PACKAGE.LibraryScanner.scan"
private const val PLATFORM_FOLDER_PICK_FAILURE =
    "$LIBRARY_PACKAGE.PlatformFolderPickResult.Failure"
private val SCAN_PROGRESS_DEFAULTS = setOf("session", "latestItem")
private val SCANNER_DEFAULT_PARAMETERS = setOf("isCancelled", "onProgress")
private val EDIT_METADATA_CALLBACKS =
    setOf("onEditMetadata", "onEditTrackMetadata")
private val COMPOSE_CALLBACK_TARGETS =
    setOf(
        "$LIBRARY_PACKAGE.ui.TrackRow",
        "$LIBRARY_PACKAGE.ui.LibraryHomeContent",
        "$LIBRARY_PACKAGE.ui.DrillDownView",
    )

/**
 * Every module under this rule applies `explicitApi()`, so public API always
 * carries an explicit `public` modifier; requiring it keeps members of
 * internal/private containers and enum entries out of the check, which a "not
 * non-public" test cannot do.
 */
private fun KSDeclaration.isPublicApi(): Boolean = Modifier.PUBLIC in modifiers

private fun KSDeclaration.allDeclarations(): Sequence<KSDeclaration> =
    sequence {
        yield(this@allDeclarations)
        if (this@allDeclarations is KSClassDeclaration) {
            declarations.forEach { declaration ->
                yieldAll(declaration.allDeclarations())
            }
        }
    }
