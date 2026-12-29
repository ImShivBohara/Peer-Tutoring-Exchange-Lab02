package edu.sst.peertutoringexchange.controller;

import edu.sst.peertutoringexchange.dto.TutoringOfferCreateRequest;
import edu.sst.peertutoringexchange.dto.TutoringOfferPageResponse;
import edu.sst.peertutoringexchange.dto.TutoringOfferPatchRequest;
import edu.sst.peertutoringexchange.dto.TutoringOfferReplaceRequest;
import edu.sst.peertutoringexchange.dto.TutoringOfferResponse;
import edu.sst.peertutoringexchange.service.TutoringOfferService;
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
 * REST controller for managing tutoring offers.
 */
@RestController
@RequestMapping("/api/listings")
public class TutoringOfferController {

    private final TutoringOfferService tutoringOfferService;

    public TutoringOfferController(TutoringOfferService tutoringOfferService) {
        this.tutoringOfferService = tutoringOfferService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TutoringOfferResponse create(@Valid @RequestBody TutoringOfferCreateRequest request) {
        return tutoringOfferService.create(request);
    }

    @GetMapping
    public TutoringOfferPageResponse findAll(
            @RequestParam(defaultValue = "0")
            @Min(value = 0, message = "Query parameter 'page' must be at least 0")
            int page,
            @RequestParam(defaultValue = "10")
            @Min(value = 1, message = "Query parameter 'size' must be at least 1")
            @Max(value = 100, message = "Query parameter 'size' must be at most 100")
            int size
    ) {
        return tutoringOfferService.findAll(page, size);
    }

    @GetMapping("/{id}")
    public TutoringOfferResponse findById(
            @PathVariable @Positive(message = "Offer ID must be a positive number") Long id
    ) {
        return tutoringOfferService.findById(id);
    }

    @PutMapping("/{id}")
    public TutoringOfferResponse replace(
            @PathVariable @Positive(message = "Offer ID must be a positive number") Long id,
            @Valid @RequestBody TutoringOfferReplaceRequest request
    ) {
        return tutoringOfferService.replace(id, request);
    }

    @PatchMapping("/{id}")
    public TutoringOfferResponse patch(
            @PathVariable @Positive(message = "Offer ID must be a positive number") Long id,
            @Valid @RequestBody TutoringOfferPatchRequest request
    ) {
        return tutoringOfferService.patch(id, request);
    }

    @GetMapping("/search")
    public TutoringOfferPageResponse searchByTag(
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
        return tutoringOfferService.searchByTag(tag, page, size);
    }

    @GetMapping("/by-owner/{ownerId}")
    public TutoringOfferPageResponse findByOwnerId(
            @PathVariable @Positive(message = "Owner ID must be a positive number") Long ownerId,
            @RequestParam(defaultValue = "0")
            @Min(value = 0, message = "Query parameter 'page' must be at least 0")
            int page,
            @RequestParam(defaultValue = "10")
            @Min(value = 1, message = "Query parameter 'size' must be at least 1")
            @Max(value = 100, message = "Query parameter 'size' must be at most 100")
            int size
    ) {
        return tutoringOfferService.findByOwnerId(ownerId, page, size);
    }
}
