package edu.sst.peertutoringexchange.controller;

import edu.sst.peertutoringexchange.dto.TutorProfileCreateRequest;
import edu.sst.peertutoringexchange.dto.TutorProfilePageResponse;
import edu.sst.peertutoringexchange.dto.TutorProfilePatchRequest;
import edu.sst.peertutoringexchange.dto.TutorProfileReplaceRequest;
import edu.sst.peertutoringexchange.dto.TutorProfileResponse;
import edu.sst.peertutoringexchange.service.TutorProfileService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller for managing tutor profiles.
 */
@RestController
@RequestMapping("/api/profiles")
public class TutorProfileController {

    private final TutorProfileService tutorProfileService;

    public TutorProfileController(TutorProfileService tutorProfileService) {
        this.tutorProfileService = tutorProfileService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TutorProfileResponse create(@Valid @RequestBody TutorProfileCreateRequest request) {
        return tutorProfileService.create(request);
    }

    @GetMapping
    public TutorProfilePageResponse findAll(
            @RequestParam(defaultValue = "0")
            @Min(value = 0, message = "Query parameter 'page' must be at least 0")
            int page,
            @RequestParam(defaultValue = "10")
            @Min(value = 1, message = "Query parameter 'size' must be at least 1")
            @Max(value = 100, message = "Query parameter 'size' must be at most 100")
            int size
    ) {
        return tutorProfileService.findAll(page, size);
    }

    @GetMapping("/{id}")
    public TutorProfileResponse findById(
            @PathVariable @Positive(message = "Profile ID must be a positive number") Long id
    ) {
        return tutorProfileService.findById(id);
    }

    @PutMapping("/{id}")
    public TutorProfileResponse replace(
            @PathVariable @Positive(message = "Profile ID must be a positive number") Long id,
            @Valid @RequestBody TutorProfileReplaceRequest request
    ) {
        return tutorProfileService.replace(id, request);
    }

    @PatchMapping("/{id}")
    public TutorProfileResponse patch(
            @PathVariable @Positive(message = "Profile ID must be a positive number") Long id,
            @Valid @RequestBody TutorProfilePatchRequest request
    ) {
        return tutorProfileService.patch(id, request);
    }

    @GetMapping("/search")
    public TutorProfilePageResponse searchByTag(
            @RequestParam("tag")
            @NotBlank(message = "Query parameter 'tag' must not be blank")
            @Pattern(
                    regexp = "^\\s*\\S\\s*$|^\\s*\\S.{0,38}\\S\\s*$",
                    message = "Query parameter 'tag' must be between 1 and 40 characters after trimming"
            )
            String tag,
            @RequestParam(defaultValue = "0")
            @Min(value = 0, message = "Query parameter 'page' must be at least 0")
            int page,
            @RequestParam(defaultValue = "10")
            @Min(value = 1, message = "Query parameter 'size' must be at least 1")
            @Max(value = 100, message = "Query parameter 'size' must be at most 100")
            int size
    ) {
        return tutorProfileService.searchByTag(tag, page, size);
    }
}
