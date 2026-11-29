package ink.yunduan.nest.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "progress_profile")
@Getter
@Setter
@NoArgsConstructor
public class ProgressProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 20)
    private String examCode = "22408";

    @Column(length = 200)
    private String subjects = "数学二 · 英语二 · 408";

    @Column(length = 300)
    private String motto = "把每一天的进度，攒成上岸的路。";
}
