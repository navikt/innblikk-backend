package no.nav.reops.dashboard

/** A dashboard-wide filter whose value is passed to template variables in the targeted chart queries. */
data class DashboardFilter(
    val id: String,
    val label: String,
    val kind: String,
    val type: String? = null,
    val multiple: Boolean? = null,
    val options: List<String>? = null,
    val default: List<String>? = null,
    val targets: List<DashboardFilterTarget> = emptyList(),
)

data class DashboardFilterTarget(
    val queryId: Long,
    val variable: String,
    /** Derived from the query on read; ignored on write. */
    val graphId: Long? = null,
)

private val KINDS = setOf("website", "period", "url_path", "variable")
private val TYPES = setOf("text", "number", "date", "select")
private val ID = Regex("^[a-zA-Z0-9_-]{1,64}$")
private val VARIABLE = Regex("^[a-zA-Z_][a-zA-Z0-9_]{0,127}$")
private const val MAX_FILTERS = 50
private const val MAX_TARGETS = 200
private const val MAX_VALUES = 500

fun validateDashboardFilters(filters: List<DashboardFilter>) {
    require(filters.size <= MAX_FILTERS) { "A dashboard can have at most $MAX_FILTERS filters" }
    require(filters.map { it.id }.toSet().size == filters.size) { "Dashboard filter ids must be unique" }
    filters.forEach { filter ->
        require(ID.matches(filter.id)) { "Invalid dashboard filter id '${filter.id}'" }
        require(filter.label.isNotBlank() && filter.label.length <= 255) { "Dashboard filter label must be 1-255 characters" }
        require(filter.kind in KINDS) { "Invalid dashboard filter kind '${filter.kind}'" }
        require(filter.type == null || filter.type in TYPES) { "Invalid dashboard filter type '${filter.type}'" }
        require((filter.options?.size ?: 0) <= MAX_VALUES) { "Too many options for dashboard filter '${filter.id}'" }
        require((filter.default?.size ?: 0) <= MAX_VALUES) { "Too many default values for dashboard filter '${filter.id}'" }
        require(filter.targets.size <= MAX_TARGETS) { "Too many targets for dashboard filter '${filter.id}'" }
        filter.targets.forEach { target ->
            require(VARIABLE.matches(target.variable)) { "Invalid variable name '${target.variable}'" }
        }
        require(filter.targets.map { it.queryId to it.variable }.toSet().size == filter.targets.size) {
            "Duplicate target in dashboard filter '${filter.id}'"
        }
    }
}
