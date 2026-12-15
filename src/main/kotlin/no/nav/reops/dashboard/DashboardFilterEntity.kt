package no.nav.reops.dashboard

import jakarta.persistence.CascadeType
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.FetchType
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.OneToMany
import jakarta.persistence.Table
import jakarta.persistence.UniqueConstraint
import no.nav.reops.query.QueryEntity
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes

@Entity
@Table(
    name = "dashboard_filters",
    uniqueConstraints = [
        UniqueConstraint(name = "uq_dashboard_filters_dashboard_key", columnNames = ["dashboard_id", "filter_key"]),
    ],
)
class DashboardFilterEntity(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) var id: Long? = null,

    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(
        name = "dashboard_id", nullable = false
    ) var dashboard: DashboardEntity,

    @Column(name = "filter_key", nullable = false) var key: String,

    @Column(name = "label", nullable = false) var label: String,

    @Column(name = "kind", nullable = false) var kind: String,

    @Column(name = "type") var type: String? = null,

    @Column(name = "multiple", nullable = false) var multiple: Boolean = false,

    @JdbcTypeCode(SqlTypes.ARRAY) @Column(name = "options", columnDefinition = "text[]") var options: List<String>? = null,

    @JdbcTypeCode(SqlTypes.ARRAY) @Column(name = "default_values", columnDefinition = "text[]") var defaultValues: List<String>? = null,

    @Column(name = "ordering", nullable = false) var ordering: Int = 0,
) {
    @OneToMany(
        mappedBy = "filter",
        fetch = FetchType.LAZY,
        cascade = [CascadeType.ALL],
        orphanRemoval = true,
    )
    var targets: MutableList<DashboardFilterTargetEntity> = mutableListOf()
}

@Entity
@Table(
    name = "dashboard_filter_targets",
    uniqueConstraints = [
        UniqueConstraint(name = "uq_dashboard_filter_targets", columnNames = ["filter_id", "query_id", "variable"]),
    ],
)
class DashboardFilterTargetEntity(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) var id: Long? = null,

    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(
        name = "filter_id", nullable = false
    ) var filter: DashboardFilterEntity,

    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(
        name = "query_id", nullable = false
    ) var query: QueryEntity,

    @Column(name = "variable", nullable = false) var variable: String,
)
