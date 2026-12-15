package no.nav.reops.dashboard

import no.nav.reops.change.ChangeService
import no.nav.reops.change.ChangeType
import no.nav.reops.change.EntityType
import no.nav.reops.project.ProjectRepository
import no.nav.reops.query.QueryRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class DashboardService(
    private val dashboardRepository: DashboardRepository,
    private val projectRepository: ProjectRepository,
    private val changeService: ChangeService,
    private val dashboardFilterRepository: DashboardFilterRepository,
    private val queryRepository: QueryRepository,
) {
    @Transactional
    fun createDashboard(projectId: Long, request: CreateDashboardRequest): DashboardDto {
        val project = projectRepository.findById(projectId).orElseThrow {
            IllegalArgumentException("Project $projectId not found")
        }

        if (dashboardRepository.existsByProjectIdAndName(projectId, request.name)) {
            throw IllegalArgumentException("Dashboard with name '${request.name}' already exists in project $projectId")
        }

        val entity = DashboardEntity(
            project = project,
            name = request.name,
            description = request.description,
        )

        val saved = dashboardRepository.save(entity)
        changeService.createChange(requireNotNull(saved.id), EntityType.DASHBOARD, ChangeType.CREATED)
        return saved.toDto()
    }

    @Transactional(readOnly = true)
    fun getAllDashboards(projectId: Long): List<DashboardDto> {
        val dashboards = dashboardRepository.findAllByProjectId(projectId)
        val filtersByDashboard = dashboardFilterRepository
            .findAllByDashboardIdIn(dashboards.mapNotNull { it.id })
            .groupBy { requireNotNull(it.dashboard.id) }
        return dashboards.map { it.toDto(filtersByDashboard[it.id].orEmpty()) }
    }

    @Transactional(readOnly = true)
    fun getDashboardById(projectId: Long, id: Long): DashboardDto? =
        dashboardRepository.findByIdAndProjectId(id, projectId)?.toDto()

    @Transactional
    fun updateDashboard(projectId: Long, id: Long, request: UpdateDashboardRequest): DashboardDto? {
        val entity = dashboardRepository.findByIdAndProjectId(id, projectId) ?: return null

        val targetProjectId = request.projectId ?: projectId

        if (targetProjectId != projectId) {
            val targetProject = projectRepository.findById(targetProjectId).orElseThrow {
                IllegalArgumentException("Project $targetProjectId not found")
            }
            if (dashboardRepository.existsByProjectIdAndName(targetProjectId, request.name)) {
                throw IllegalArgumentException("Dashboard with name '${request.name}' already exists in project $targetProjectId")
            }
            entity.project = targetProject
        } else if (entity.name != request.name && dashboardRepository.existsByProjectIdAndName(projectId, request.name)) {
            throw IllegalArgumentException("Dashboard with name '${request.name}' already exists in project $projectId")
        }

        entity.name = request.name
        entity.description = request.description
        request.filters?.let { replaceFilters(entity, it) }

        val updated = dashboardRepository.save(entity)
        changeService.createChange(requireNotNull(updated.id), EntityType.DASHBOARD, ChangeType.UPDATED)
        return updated.toDto()
    }

    @Transactional
    fun deleteDashboard(projectId: Long, id: Long): Boolean {
        val entity = dashboardRepository.findByIdAndProjectId(id, projectId) ?: return false
        dashboardRepository.delete(entity).also {
            changeService.createChange(id, EntityType.DASHBOARD, ChangeType.DELETED)
        }
        return true
    }

    /** Upserts by filter key and target (query, variable) so unchanged rows keep their ids. */
    private fun replaceFilters(dashboard: DashboardEntity, filters: List<DashboardFilter>) {
        validateDashboardFilters(filters)
        val dashboardId = requireNotNull(dashboard.id)
        val queryIds = filters.flatMap { filter -> filter.targets.map { it.queryId } }.toSet()
        val queries = queryRepository.findAllById(queryIds).associateBy { requireNotNull(it.id) }
        queryIds.forEach { queryId ->
            val query = requireNotNull(queries[queryId]) { "Query $queryId not found" }
            require(query.graph.category.dashboard.id == dashboardId) {
                "Query $queryId does not belong to dashboard $dashboardId"
            }
        }

        val existing = dashboardFilterRepository.findAllByDashboardIdOrderByOrderingAsc(dashboardId)
            .associateBy { it.key }
        val wanted = filters.map { it.id }.toSet()
        dashboardFilterRepository.deleteAll(existing.values.filter { it.key !in wanted })

        filters.forEachIndexed { index, filter ->
            val entity = existing[filter.id] ?: DashboardFilterEntity(
                dashboard = dashboard, key = filter.id, label = filter.label, kind = filter.kind,
            )
            entity.label = filter.label
            entity.kind = filter.kind
            entity.type = filter.type
            entity.multiple = filter.multiple ?: false
            entity.options = filter.options
            entity.defaultValues = filter.default
            entity.ordering = index

            val wantedTargets = filter.targets.map { it.queryId to it.variable }.toSet()
            entity.targets.removeIf { (requireNotNull(it.query.id) to it.variable) !in wantedTargets }
            val kept = entity.targets.map { requireNotNull(it.query.id) to it.variable }.toSet()
            filter.targets.filter { (it.queryId to it.variable) !in kept }.forEach { target ->
                entity.targets.add(
                    DashboardFilterTargetEntity(
                        filter = entity,
                        query = requireNotNull(queries[target.queryId]),
                        variable = target.variable,
                    ),
                )
            }
            dashboardFilterRepository.save(entity)
        }
    }

    private fun DashboardFilterEntity.toDto(dashboardId: Long) = DashboardFilter(
        id = key,
        label = label,
        kind = kind,
        type = type,
        multiple = multiple,
        options = options,
        default = defaultValues,
        // Charts moved to another dashboard keep their rows; hide them rather than apply them here.
        targets = targets
            .filter { it.query.graph.category.dashboard.id == dashboardId }
            .map { DashboardFilterTarget(queryId = requireNotNull(it.query.id), variable = it.variable, graphId = it.query.graph.id) },
    )

    private fun DashboardEntity.toDto(
        filterEntities: List<DashboardFilterEntity> =
            dashboardFilterRepository.findAllByDashboardIdOrderByOrderingAsc(requireNotNull(id)),
    ): DashboardDto {
        val latestChange = changeService.getChangeByEntityIdAndEntityType(requireNotNull(id), EntityType.DASHBOARD)
        return DashboardDto(
            id = requireNotNull(id),
            projectId = requireNotNull(project.id),
            name = name,
            description = description,
            updatedAt = updatedAt,
            filters = filterEntities.sortedBy { it.ordering }.map { it.toDto(requireNotNull(id)) },
            changedByEmail = latestChange?.changedByEmail,
            changedByName = latestChange?.changedByName,
            changedByNavIdent = latestChange?.changedByNavIdent,
        )
    }
}