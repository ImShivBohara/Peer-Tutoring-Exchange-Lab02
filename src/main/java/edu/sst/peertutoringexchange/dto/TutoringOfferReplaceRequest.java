package edu.sst.peertutoringexchange.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.ArrayList;
import java.util.List;

/**
 * Request DTO for fully replacing an existing TutoringOffer (PUT /api/listings/{id}).
 * All editable fields must be supplied. Text fields and tag items are trimmed before validation.
 */
public class TutoringOfferReplaceRequest {

    @NotBlank(message = "Title is required")
    @Size(min = 2, max = 100, message = "Title must be between 2 and 100 characters after trimming")
    private String title;

    @NotBlank(message = "Description is required")
    @Size(min = 5, max = 1000, message = "Description must be between 5 and 1000 characters after trimming")
    private String description;

    @NotNull(message = "Tags must be provided (use an empty array if none)")
    @Size(max = 10, message = "At most 10 tags are allowed")
    private List<
            @NotBlank(message = "Tag must not be blank")
            @Size(min = 1, max = 40, message = "Tag must be between 1 and 40 characters after trimming")
            String> tags;

    @NotNull(message = "Owner ID is required")
    @Positive(message = "Owner ID must be a positive number")
    private Long ownerId;

    public TutoringOfferReplaceRequest() {
    }

    public TutoringOfferReplaceRequest(String title, String description, List<String> tags, Long ownerId) {
        setTitle(title);
        setDescription(description);
        setTags(tags);
        this.ownerId = ownerId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = trimOrNull(title);
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = trimOrNull(description);
    }

    public List<String> getTags() {
        return tags;
    }

    public void setTags(List<String> tags) {
        this.tags = trimElementsOrNull(tags);
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(Long ownerId) {
        this.ownerId = ownerId;
    }

    private static String trimOrNull(String value) {
        return value == null ? null : value.trim();
    }

    private static List<String> trimElementsOrNull(List<String> values) {
        if (values == null) {
            return null;
        }
        List<String> trimmed = new ArrayList<>(values.size());
        for (String value : values) {
            trimmed.add(trimOrNull(value));
        }
        return trimmed;
    }
}
