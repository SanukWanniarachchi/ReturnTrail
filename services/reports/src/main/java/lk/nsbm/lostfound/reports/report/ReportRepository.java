package lk.nsbm.lostfound.reports.report;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ReportRepository extends JpaRepository<Report, String> {

    @Query("""
            select report from Report report
            where (:reportType is null or report.reportType = :reportType)
              and (:query is null
                   or lower(report.itemName) like lower(concat('%', :query, '%'))
                   or lower(report.campusLocation) like lower(concat('%', :query, '%')))
            order by report.createdAt desc, report.id desc
            """)
    List<Report> searchPublicReports(@Param("query") String query,
                                     @Param("reportType") String reportType);

    List<Report> findByOwnerIdOrderByCreatedAtDescIdDesc(String ownerId);

    @Query("select distinct report from Report report left join fetch report.photos where report.id = :reportId")
    Optional<Report> findWithPhotosById(@Param("reportId") String reportId);
}
