package br.com.brunocarvalhs.howmuch.architecture

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Architecture rules for every module, in one place (replaces the per-module
 * FeatureStructureTest/CoreStructureTest copies). Lives in :app only because :app sees the
 * whole project; Konsist reads sources, not the classpath.
 *
 * Rules that the codebase doesn't meet yet carry an explicit list of known violations
 * (see .specs/ARCHITECTURE-AUDIT.md). A rule fails on a new violation AND on a listed one that
 * no longer happens, so the lists only ever shrink.
 */
class ArchitectureTest {

    private val production = Konsist.scopeFromProduction().files

    @Test
    fun `feature packages only contain the allowed layers`() {
        val violations = production
            .filter { it.packageName.startsWith("$ROOT.feature.") }
            .filterNot { file ->
                val layer = file.packageName.removePrefix("$ROOT.feature.").substringAfter(".", "")
                if (layer.isEmpty()) file.name.endsWith("NavGraph") else layer.substringBefore(".") in FEATURE_LAYERS
            }
            .map { it.path() }
            .toSet()

        assertKnown("feature layers", violations, known = emptySet())
    }

    @Test
    fun `core packages only contain the allowed layers`() {
        val violations = production
            .filter { it.packageName.startsWith("$ROOT.core.") }
            .filterNot { file ->
                val layer = file.packageName.removePrefix("$ROOT.core.").substringAfter(".", "")
                layer.isEmpty() || layer.substringBefore(".") in CORE_LAYERS
            }
            .map { it.path() }
            .toSet()

        assertKnown("core layers", violations, known = emptySet())
    }

    @Test
    fun `domain does not depend on data or presentation`() {
        val violations = production
            .filter { ".domain" in it.packageName }
            .flatMap { file ->
                file.imports
                    .filter { it.name.startsWith(ROOT) && (".data." in it.name || ".presentation." in it.name) }
                    .map { "${file.path()} -> ${it.name.removePrefix("$ROOT.")}" }
            }
            .toSet()

        assertKnown("domain -> data/presentation", violations, known = emptySet())
    }

    @Test
    fun `domain does not depend on Android, Compose or Firebase`() {
        val violations = production
            .filter { ".domain" in it.packageName }
            .flatMap { file ->
                val imported = file.imports
                    .filter { import -> PLATFORM_PREFIXES.any { import.name.startsWith(it) } }
                    .map { it.name }
                // Fully qualified uses (e.g. `fun f(b: android.graphics.Bitmap)`) never show up as imports.
                val qualified = file.text.lineSequence()
                    .map { it.trim() }
                    .filterNot { line -> NON_CODE_PREFIXES.any { line.startsWith(it) } }
                    .flatMap { line -> PLATFORM_QUALIFIED_NAME.findAll(line).map { it.value } }
                (imported + qualified).map { "${file.path()} -> $it" }
            }
            .toSet()

        assertKnown("domain -> platform", violations, known = emptySet())
    }

    @Test
    fun `features do not depend on other features except their navigation`() {
        val violations = production
            .filter { it.packageName.startsWith("$ROOT.feature.") }
            .flatMap { file ->
                val own = file.packageName.removePrefix("$ROOT.feature.").substringBefore(".")
                file.imports
                    .filter { it.name.startsWith("$ROOT.feature.") }
                    .filterNot { it.name.removePrefix("$ROOT.feature.").substringBefore(".") == own }
                    .filterNot { it.name.removePrefix("$ROOT.feature.").substringAfter(".").startsWith("navigation.") }
                    .map { "${file.path()} -> ${it.name.removePrefix("$ROOT.")}" }
            }
            .toSet()

        assertKnown("feature -> feature", violations, KNOWN_FEATURE_TO_FEATURE)
    }

    @Test
    fun `classes live in the package their suffix implies`() {
        val violations = production
            .flatMap { it.classes() + it.interfaces() }
            .mapNotNull { declaration ->
                val expected = SUFFIX_PACKAGES.entries
                    .firstOrNull { (suffix, _) -> declaration.name.endsWith(suffix) }
                    ?.value
                    ?: return@mapNotNull null
                val pkg = declaration.packagee?.name.orEmpty()
                // ".presentation.viewmodel" also matches ".presentation.wear.viewmodel" (Wear screens).
                val (layer, leaf) = expected.removePrefix(".").split(".")
                val ok = ".$layer." in "$pkg." && pkg.endsWith(".$leaf")
                if (ok) null else "${declaration.name} in ${pkg.removePrefix("$ROOT.")}"
            }
            .toSet()

        assertKnown("suffix -> package", violations, KNOWN_SUFFIX_PACKAGE)
    }

    @Test
    fun `view models never report screen_view, the ScreenTracker does`() {
        val violations = production
            .filter { it.name.endsWith("ViewModel") && "trackScreenView(" in it.text }
            .map { it.path() }
            .toSet()

        assertKnown("ViewModel -> trackScreenView", violations, known = emptySet())
    }

    @Test
    fun `analytics events are named by constants, never string literals`() {
        val literalEvent = Regex("""\.trackEvent\(\s*"""")
        val violations = production
            .filterNot { it.packageName.startsWith("$ROOT.core.analytics") }
            .filter { literalEvent.containsMatchIn(it.text) }
            .map { it.path() }
            .toSet()

        assertKnown("trackEvent literal", violations, known = emptySet())
    }

    @Test
    fun `every composable or dialog route has a screen name for analytics`() {
        val destination = Regex("""\b(?:composable|dialog)<(\w+)>""")
        val mapped = Regex("""(\w+)::class\s+to\s+AnalyticsScreen""")
        val mobile = production.filterNot { ".wear" in it.packageName }
        val routes = mobile.flatMap { file -> destination.findAll(file.text).map { it.groupValues[1] } }.toSet()
        val screens = mobile.flatMap { file -> mapped.findAll(file.text).map { it.groupValues[1] } }.toSet()

        assertKnown("route without analytics screen", routes - screens, known = emptySet())
    }

    @Test
    fun `every intent callback is tracked by its view model or explicitly exempt`() {
        val field = Regex("""val\s+(on\w+)\s*:""")
        val viewModels = production.filter { it.name.endsWith("ViewModel") }

        /** Helpers next to the view models (e.g. BarcodeScanController) that track on their behalf. */
        val helpers = production.filter {
            !it.name.endsWith("ViewModel") && it.packageName.endsWith(".presentation.viewmodel")
        }
        val violations = production
            .filter { it.name.endsWith("Intent") && ".feature." in it.packageName }
            .filter { ".presentation." in it.packageName }
            .flatMap { file ->
                val helperText = helpers
                    .filter { it.featureName() == file.featureName() }
                    .joinToString(separator = "\n") { it.text }
                val sources = viewModels.filter { it.featureName() == file.featureName() }.map { it.text }
                field.findAll(file.text).map { it.groupValues[1] }
                    .filterNot { name -> sources.any { text -> isTracked(text + "\n" + helperText, name) } }
                    .map { "${file.name}.$it" }
            }
            .toSet()

        assertKnown("intent callback without analytics", violations, KNOWN_UNTRACKED_INTENTS)
    }

    private fun KoFileDeclaration.featureName() = packageName.removePrefix("$ROOT.feature.").substringBefore(".")

    private fun reportsAnalytics(code: String) = "track" in code || "telemetry." in code

    /** True if the lambda assigned to [name], or a function it calls, reports analytics. */
    private fun isTracked(viewModel: String, name: String): Boolean {
        val start = Regex("""\b$name\s*=""").find(viewModel)?.range?.last
        val body = start?.let { assignedCode(viewModel.substring(it)) }.orEmpty()
        return reportsAnalytics(body) || Regex("""(\w+)\(?""").findAll(body).map { it.groupValues[1] }.distinct()
            .any { called -> reportsAnalytics(functionBody(viewModel, called)) }
    }

    private fun assignedCode(fromAssignment: String): String {
        val lines = fromAssignment.lineSequence()
        val rest = lines.drop(1)
            .takeWhile { !Regex("""^\s{8}on\w+\s*=""").containsMatchIn(it) && !it.startsWith("    )") }
        return (sequenceOf(lines.first()) + rest).joinToString("\n")
    }

    private fun functionBody(viewModel: String, name: String): String {
        val declaration = Regex("""fun $name\(""").find(viewModel) ?: return ""
        return viewModel.substring(declaration.range.last)
            .split(Regex("""\n    (?:private |internal )?fun """)).first()
    }

    private fun assertKnown(rule: String, actual: Set<String>, known: Set<String>) {
        val new = (actual - known).sorted()
        val fixed = (known - actual).sorted()
        assertTrue(
            buildString {
                appendLine("Architecture rule '$rule' changed.")
                if (new.isNotEmpty()) appendLine("New violations:\n  " + new.joinToString("\n  "))
                if (fixed.isNotEmpty()) {
                    appendLine("Fixed, remove from the known list:\n  " + fixed.joinToString("\n  "))
                }
            },
            new.isEmpty() && fixed.isEmpty()
        )
    }

    private val KoFileDeclaration.packageName get() = packagee?.name.orEmpty()

    private fun KoFileDeclaration.path() = "${packageName.removePrefix("$ROOT.")}.$name"

    @Suppress("MaximumLineLength") // Known-violation lists are data, one entry per line.
    private companion object {
        const val ROOT = "br.com.brunocarvalhs.howmuch"

        val FEATURE_LAYERS = setOf("data", "di", "domain", "navigation", "presentation", "commons")

        val CORE_LAYERS = setOf(
            "annotation", "base", "budget", "cloud", "components", "contract", "di", "dragdrop", "entity",
            "exception", "extensions", "functions", "initializer", "mobile", "model", "modifiers", "network",
            "prompt", "registry", "repository", "retry", "security", "service", "services", "usecase",
            "util", "utils", "wear", "wearable",
        )

        val PLATFORM_PREFIXES = listOf("android.", "androidx.", "com.google.firebase.", "com.firebase.")

        val PLATFORM_QUALIFIED_NAME =
            Regex("""\b(?:android|androidx|com\.google\.firebase|com\.firebase)(?:\.[a-z_][A-Za-z0-9_]*)+\.[A-Z]\w*""")

        val NON_CODE_PREFIXES = listOf("import ", "package ", "//", "*", "/*")

        // sdd-011 / AD-013: Profile merges Settings' accordion inline instead of navigating to a
        // separate full-screen route, so it now resolves SettingsViewModel (and renders its
        // state/intent/composable) directly instead of through a NavKey. Deepens the
        // pre-existing feature:profile -> feature:settings Gradle dependency rather than
        // introducing a new one.
        /**
         * Callbacks that are not behavior worth reporting: back/close navigation, text-field
         * edits, refresh/retry, one-shot message acknowledgements, dialog confirmations already
         * reported by their own event, and the Wear screens (out of sdd-033 scope). Only shrinks.
         */
        val KNOWN_UNTRACKED_INTENTS = setOf(
            "AiChatIntent.onApprove",
            "AiChatIntent.onBack",
            "AiChatIntent.onClose",
            "AiChatIntent.onInputChange",
            "AiChatIntent.onSettings",
            "AiChatIntent.onStopVoiceInput",
            "AiChatIntent.onVoiceResultReceived",
            "AiChatIntent.onReject",
            "AiHistoryIntent.onBack",
            "AiSettingsIntent.onBack",
            "CartIntent.onRefresh",
            "DataSettingsIntent.onBack",
            "DataSettingsIntent.onMessageShown",
            "DataSettingsIntent.onReauthConfirmed",
            "DataSettingsIntent.onReauthDismissed",
            "HistoryIntent.onRetry",
            "ManageSubscriptionIntent.onBack",
            "NotificationSettingsIntent.onBack",
            "NotificationsIntent.onBack",
            "NotificationsIntent.onRefreshTimes",
            "PaywallIntent.onBack",
            "ProductFormIntent.onDuplicateWarningShown",
            "ProductFormIntent.onNameChange",
            "ProductFormIntent.onPriceChange",
            "ProductFormIntent.onQuantityChange",
            "ProductFormIntent.onSaveErrorShown",
            "ProductPhotoIntent.onAnalysisItemRemoved",
            "ProductPhotoIntent.onAnalysisItemUpdated",
            "ProductPhotoIntent.onBarcodeHintDismissed",
            "ProductPhotoIntent.onConfirmationMessageShown",
            "ProductPhotoIntent.onErrorMessageShown",
            "ProductPhotoIntent.onImageCaptured",
            "ProfileIntent.onManageSubscription",
            "SettingsIntent.onBack",
            "ShoppingDetailIntent.onBack",
            "ShoppingListIntent.onFetchAll",
            "ShoppingListIntent.onQueryChange",
            "ShoppingListIntent.onShowCreateSheet",
            "ShoppingSettingsIntent.onBack",
            "SpendingInsightsIntent.onBack",
            "SpendingInsightsIntent.onRetry",
            "ThemeSettingsIntent.onBack",
        )

        val KNOWN_FEATURE_TO_FEATURE = setOf(
            "feature.profile.navigation.ProfileGraph -> feature.settings.presentation.viewmodel.SettingsViewModel",
            "feature.profile.presentation.components.ProfileSettingsSection -> feature.settings.presentation.intent.SettingsIntent",
            "feature.profile.presentation.components.ProfileSettingsSection -> feature.settings.presentation.screen.SettingsSectionsList",
            "feature.profile.presentation.components.ProfileSettingsSection -> feature.settings.presentation.state.SettingsUiState",
            "feature.profile.presentation.screen.ProfileScreen -> feature.settings.presentation.intent.SettingsIntent",
            "feature.profile.presentation.screen.ProfileScreen -> feature.settings.presentation.state.SettingsUiState",
        )

        // Audit items 6/7 (phase 3): AD-011 port and AI base class outside domain.usecase; app root ViewModel.
        val KNOWN_SUFFIX_PACKAGE = setOf(
            "AgentActionUseCase in core.ai.base",
            "MainViewModel in br.com.brunocarvalhs.howmuch",
            "ShareShoppingUseCase in core.domain.services",
        )

        // Order matters: the first matching suffix wins ("RepositoryImpl" before "Repository").
        val SUFFIX_PACKAGES = linkedMapOf(
            "UseCase" to ".domain.usecase",
            "ViewModel" to ".presentation.viewmodel",
            "RepositoryImpl" to ".data.repository",
            "UiState" to ".presentation.state",
        )
    }
}
