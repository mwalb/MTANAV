package tz.mtanav.job;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LocalJobRepository extends JpaRepository<LocalJob, Long> {

    List<LocalJob> findByPublicationStatus(String publicationStatus);

    List<LocalJob> findByPublicationStatusOrderByCreatedAtDesc(String publicationStatus);

    List<LocalJob> findByPosterId(Long posterId);

    List<LocalJob> findByBusinessId(Long businessId);
}
