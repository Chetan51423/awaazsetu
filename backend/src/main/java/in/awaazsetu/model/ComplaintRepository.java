package in.awaazsetu.model;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface ComplaintRepository extends JpaRepository<Complaint, Long> {
    Optional<Complaint> findByReferenceNoIgnoreCase(String referenceNo);
    long count();
}
