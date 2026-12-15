package lk.nsbm.lostfound.reports.report;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ReportPhotoRepository extends JpaRepository<ReportPhoto, String> {
    List<ReportPhoto> findAllByIdIn(Collection<String> ids);

    Optional<ReportPhoto> findByIdAndReportIsNotNull(String id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select photo from ReportPhoto photo where photo.id in :ids")
    List<ReportPhoto> lockAllByIds(@Param("ids") Collection<String> ids);

}
