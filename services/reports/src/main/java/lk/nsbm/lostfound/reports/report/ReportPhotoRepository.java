package lk.nsbm.lostfound.reports.report;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface ReportPhotoRepository extends JpaRepository<ReportPhoto, String> {
    List<ReportPhoto> findAllByIdIn(Collection<String> ids);
}
