package ink.yunduan.nest.repo;

import ink.yunduan.nest.domain.ProgressProfile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ProgressProfileRepository extends JpaRepository<ProgressProfile, Long> {
    Optional<ProgressProfile> findFirstByOrderByIdAsc();
}
