package no.nav.reops.dashboard

import org.springframework.data.repository.CrudRepository

interface DashboardFilterRepository : CrudRepository<DashboardFilterEntity, Long> {
    fun findAllByDashboardIdOrderByOrderingAsc(dashboardId: Long): List<DashboardFilterEntity>
    fun findAllByDashboardIdIn(dashboardIds: Collection<Long>): List<DashboardFilterEntity>
}
