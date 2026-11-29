package ink.yunduan.nest.web;

import ink.yunduan.nest.domain.ProgressProfile;
import ink.yunduan.nest.domain.StudyProgress;
import ink.yunduan.nest.repo.ProgressProfileRepository;
import ink.yunduan.nest.repo.StudyProgressRepository;
import ink.yunduan.nest.service.AuthService;
import ink.yunduan.nest.web.dto.ProgressDtos.EntryRequest;
import ink.yunduan.nest.web.dto.ProgressDtos.ProfileRequest;
import ink.yunduan.nest.web.dto.ProgressDtos.ProgressResponse;
import jakarta.validation.Valid;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;
import java.util.NoSuchElementException;

@RestController
@RequestMapping("/api")
@Transactional
public class ProgressController {

    private final StudyProgressRepository entries;
    private final ProgressProfileRepository profiles;
    private final AuthService authService;

    public ProgressController(
            StudyProgressRepository entries,
            ProgressProfileRepository profiles,
            AuthService authService
    ) {
        this.entries = entries;
        this.profiles = profiles;
        this.authService = authService;
    }

    @GetMapping("/progress")
    public ProgressResponse publicProgress() {
        return new ProgressResponse(profileOrDefault(), entries.findAllByOrderByStudyDateDescCreatedAtDescIdDesc());
    }

    @GetMapping("/admin/progress")
    public ProgressResponse adminProgress(
            @RequestHeader(value = "Authorization", required = false) String authorization
    ) {
        authService.requireAdmin(authorization);
        return new ProgressResponse(profileOrDefault(), entries.findAllByOrderByStudyDateDescCreatedAtDescIdDesc());
    }

    @PutMapping("/admin/progress/profile")
    public ProgressProfile updateProfile(
            @Valid @RequestBody ProfileRequest request,
            @RequestHeader(value = "Authorization", required = false) String authorization
    ) {
        authService.requireAdmin(authorization);
        ProgressProfile profile = profiles.findFirstByOrderByIdAsc().orElseGet(ProgressProfile::new);
        profile.setExamCode(request.examCode().trim());
        profile.setSubjects(blankTo(request.subjects(), "数学二 · 英语二 · 408"));
        profile.setMotto(blankTo(request.motto(), "把每一天的进度，攒成上岸的路。"));
        return profiles.save(profile);
    }

    @PostMapping("/admin/progress")
    public StudyProgress createEntry(
            @Valid @RequestBody EntryRequest request,
            @RequestHeader(value = "Authorization", required = false) String authorization
    ) {
        authService.requireAdmin(authorization);
        StudyProgress entry = new StudyProgress();
        applyEntry(entry, request);
        entry.setCreatedAt(Instant.now());
        return entries.save(entry);
    }

    @PutMapping("/admin/progress/{id}")
    public StudyProgress updateEntry(
            @PathVariable Long id,
            @Valid @RequestBody EntryRequest request,
            @RequestHeader(value = "Authorization", required = false) String authorization
    ) {
        authService.requireAdmin(authorization);
        StudyProgress entry = entries.findById(id)
                .orElseThrow(() -> new NoSuchElementException("考研进度不存在。"));
        applyEntry(entry, request);
        return entries.save(entry);
    }

    @DeleteMapping("/admin/progress/{id}")
    public Map<String, Object> deleteEntry(
            @PathVariable Long id,
            @RequestHeader(value = "Authorization", required = false) String authorization
    ) {
        authService.requireAdmin(authorization);
        if (!entries.existsById(id)) {
            throw new NoSuchElementException("考研进度不存在。");
        }
        entries.deleteById(id);
        return Map.of("ok", true);
    }

    private ProgressProfile profileOrDefault() {
        return profiles.findFirstByOrderByIdAsc().orElseGet(() -> {
            ProgressProfile profile = new ProgressProfile();
            profile.setExamCode("22408");
            profile.setSubjects("数学二 · 英语二 · 408");
            profile.setMotto("把每一天的进度，攒成上岸的路。");
            return profile;
        });
    }

    private void applyEntry(StudyProgress entry, EntryRequest request) {
        entry.setStudyDate(request.studyDate() == null ? LocalDate.now() : request.studyDate());
        entry.setTitle(request.title().trim());
        entry.setSubject(blankTo(request.subject(), "全科"));
        entry.setRound(request.round() == null ? 1 : Math.max(0, request.round()));
        entry.setNote(request.note() == null ? "" : request.note().trim());
        entry.setCompleted(request.completed() == null || request.completed());
    }

    private String blankTo(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value.trim();
    }
}
