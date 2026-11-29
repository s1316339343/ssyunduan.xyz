package ink.yunduan.nest.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "study_progress")
@Getter
@Setter
@NoArgsConstructor
public class StudyProgress {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDate studyDate = LocalDate.now();

    @Column(nullable = false, length = 160)
    private String title;

    @Column(length = 40)
    private String subject;

    @Column(name = "round_no", nullable = false)
    private int round = 1;

    @Lob
    private String note;

    @Column(nullable = false)
    private boolean completed = true;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();
}
