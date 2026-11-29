package ink.yunduan.nest.repo;

import ink.yunduan.nest.domain.StudyProgress;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StudyProgressRepository extends JpaRepository<StudyProgress, Long> {
    List<StudyProgress> findAllByOrderByStudyDateDescCreatedAtDescIdDesc();
}
