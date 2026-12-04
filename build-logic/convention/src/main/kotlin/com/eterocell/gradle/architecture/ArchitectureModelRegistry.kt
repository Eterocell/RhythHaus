package com.eterocell.gradle.architecture

import java.io.File
import org.gradle.api.Project
import org.gradle.api.artifacts.Configuration
import org.gradle.api.provider.Provider
import org.gradle.api.provider.ProviderFactory

public class ArchitectureModelRegistry private constructor(
    private val providers: ProviderFactory,
) {
    private val resourceProviders: MutableList<Provider<List<ResourceRecord>>> = mutableListOf()
    private val sqlDelightRoots: MutableSet<SqlDelightRootRecord> = sortedSetOf()
    private val sqlDelightOwners: MutableSet<String> = sortedSetOf()
    private val kspRegistrations: MutableSet<KspRegistration> = sortedSetOf()
    private val androidTestConfigurations: MutableSet<AndroidTestConfiguration> = sortedSetOf()

    public fun publishResources(records: Iterable<ResourceRecord>) {
        // Materialize now: a lazy/one-shot Iterable would otherwise be re-evaluated per read.
        publishResources(providers.provider { records.toList().distinct().sorted() })
    }

    public fun publishResources(records: Provider<out Iterable<ResourceRecord>>) {
        val distinctRecords = records.map { it.toList().distinct().sorted() }
        synchronized(this) { resourceProviders += distinctRecords }
    }

    public fun publishSqlDelight(
        owner: String,
        roots: Iterable<SqlDelightRootRecord>,
        isOwner: Boolean,
    ) {
        synchronized(this) {
            sqlDelightRoots += roots
            if (isOwner) sqlDelightOwners += owner
        }
    }

    public fun publishKspRegistration(registration: KspRegistration) {
        synchronized(this) { kspRegistrations += registration }
    }

    public fun publishAndroidTestConfiguration(project: Project, configuration: Configuration) {
        val published =
            AndroidTestConfiguration(
                module = project.path,
                configuration = configuration.name,
            )
        synchronized(this) { androidTestConfigurations += published }
    }

    public fun snapshot(): Snapshot {
        val publishedResources: List<Provider<List<ResourceRecord>>>
        val sqlDelightRootList: List<SqlDelightRootRecord>
        val sqlDelightOwnerSet: Set<String>
        val kspRegistrationSet: Set<KspRegistration>
        val androidTestConfigurationList: List<AndroidTestConfiguration>
        synchronized(this) {
            publishedResources = resourceProviders.toList()
            sqlDelightRootList = sqlDelightRoots.toList()
            sqlDelightOwnerSet = sqlDelightOwners.toSet()
            kspRegistrationSet = kspRegistrations.toSet()
            androidTestConfigurationList = androidTestConfigurations.toList()
        }
        // One merge provider instead of a nested zip chain: each published list is resolved once.
        val resources =
            providers.provider {
                publishedResources.flatMap { it.get() }.distinct().sorted()
            }
        return Snapshot(
            resources = resources,
            sqlDelightRoots = sqlDelightRootList,
            sqlDelightOwners = sqlDelightOwnerSet,
            kspRegistrations = kspRegistrationSet,
            androidTestConfigurations = androidTestConfigurationList,
        )
    }

    public data class ResourceRecord(
        val module: String,
        val sourceSet: String,
        val kind: String,
        val root: File,
        val namespace: String,
    ) : Comparable<ResourceRecord> {
        override fun compareTo(other: ResourceRecord): Int =
            compareValuesBy(
                this,
                other,
                ResourceRecord::module,
                ResourceRecord::sourceSet,
                ResourceRecord::kind,
                { it.root.path },
                ResourceRecord::namespace,
            )
    }

    public data class SqlDelightRootRecord(
        val module: String,
        val database: String,
        val root: File,
        val status: String,
    ) : Comparable<SqlDelightRootRecord> {
        override fun compareTo(other: SqlDelightRootRecord): Int =
            compareValuesBy(
                this,
                other,
                SqlDelightRootRecord::module,
                SqlDelightRootRecord::database,
                { it.root.path },
                SqlDelightRootRecord::status,
            )
    }

    public data class KspRegistration(
        val module: String,
        val configuration: String,
        val processor: String,
    ) : Comparable<KspRegistration> {
        override fun compareTo(other: KspRegistration): Int =
            compareValuesBy(
                this,
                other,
                KspRegistration::module,
                KspRegistration::configuration,
                KspRegistration::processor,
            )
    }

    public data class AndroidTestConfiguration(
        val module: String,
        val configuration: String,
    ) : Comparable<AndroidTestConfiguration> {
        override fun compareTo(other: AndroidTestConfiguration): Int =
            compareValuesBy(
                this,
                other,
                AndroidTestConfiguration::module,
                AndroidTestConfiguration::configuration,
            )
    }

    public data class Snapshot(
        val resources: Provider<List<ResourceRecord>>,
        val sqlDelightRoots: List<SqlDelightRootRecord>,
        val sqlDelightOwners: Set<String>,
        val kspRegistrations: Set<KspRegistration>,
        val androidTestConfigurations: List<AndroidTestConfiguration>,
    ) {
        public fun suppressesAndroidSyntheticSelfDependency(
            consumerPath: String,
            configurationName: String,
            providerPath: String,
            directSelfDependencyCount: Int,
        ): Boolean =
            providerPath == consumerPath &&
                directSelfDependencyCount == 1 &&
                (consumerPath to configurationName) in androidTestConfigurationKeys

        private val androidTestConfigurationKeys: Set<Pair<String, String>> =
            androidTestConfigurations.mapTo(mutableSetOf()) { it.module to it.configuration }
    }

    public companion object {
        private const val KEY: String = "com.eterocell.architectureModelRegistry"

        public fun forRoot(project: Project): ArchitectureModelRegistry {
            val root = project.rootProject
            val properties = root.extensions.extraProperties
            // Convention plugins publish concurrently under parallel project configuration; the
            // check-then-set below must be atomic or a freshly created registry silently wins.
            synchronized(properties) {
                (properties.properties[KEY] as? ArchitectureModelRegistry)?.let { return it }
                return ArchitectureModelRegistry(project.providers).also { properties.set(KEY, it) }
            }
        }
    }
}
