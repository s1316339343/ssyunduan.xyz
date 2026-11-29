package ink.yunduan.nest.web.dto;

import ink.yunduan.nest.domain.ProgressProfile;
import ink.yunduan.nest.domain.StudyProgress;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

public final class ProgressDtos {

    private ProgressDtos() {
    }

    public record EntryRequest(
            LocalDate studyDate,
            @NotBlank(message = "完成内容不能为空")
            @Size(max = 160, message = "完成内容最多 160 个字符")
            String title,
            @Size(max = 40, message = "科目最多 40 个字符")
            String subject,
            @Min(value = 0, message = "轮次不能小于 0")
            Integer round,
            @Size(max = 1000, message = "备注最多 1000 个字符")
            String note,
            Boolean completed
    ) {
    }

    public record ProfileRequest(
            @NotBlank(message = "目标代码不能为空")
            @Size(max = 20, message = "目标代码最多 20 个字符")
            String examCode,
            @Size(max = 200, message = "考试科目最多 200 个字符")
            String subjects,
            @Size(max = 300, message = "寄语最多 300 个字符")
            String motto
    ) {
    }

    public record ProgressResponse(ProgressProfile profile, List<StudyProgress> entries) {
    }
}
