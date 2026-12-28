package edu.sst.peertutoringexchange.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.ArrayList;
import java.util.List;

/**
 * Request DTO for partially updating a TutoringOffer (PATCH /api/listings/{id}).
 * Tracks which JSON properties were actually supplied so omitted fields remain unchanged
 * while explicit null values for required fields are rejected with HTTP 400.
 * Supplying an empty array for tags clears existing tags. An empty object {} is a valid no-op.
 */
public class TutoringOfferPatchRequest {

    @Pattern(regexp = "(?s).*\\S.*", message = "Title must not be blank")
    @Size(min = 2, max = 100, message = "Title must be between 2 and 100 characters after trimming")
    private String title;

    @Pattern(regexp = "(?s).*\\S.*", message = "Description must not be blank")
    @Size(min = 5, max = 1000, message = "Description must be between 5 and 1000 characters after trimming")
    private String description;

    @Size(max = 10, message = "At most 10 tags are allowed")
    private List<
            @NotBlank(message = "Tag must not be blank")
            @Size(min = 1, max = 40, message = "Tag must be between 1 and 40 characters after trimming")
            String> tags;

    @Positive(message = "Owner ID must be a positive number")
    private Long ownerId;

    private boolean titlePresent;
    private boolean descriptionPresent;
    private boolean tagsPresent;
    private boolean ownerIdPresent;

    public TutoringOfferPatchRequest() {
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = trimOrNull(title);
        this.titlePresent = true;
    }

    @JsonIgnore
    public boolean isTitlePresent() {
        return titlePresent;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = trimOrNull(description);
        this.descriptionPresent = true;
    }

    @JsonIgnore
    public boolean isDescriptionPresent() {
        return descriptionPresent;
    }

    public List<String> getTags() {
        return tags;
    }

    public void setTags(List<String> tags) {
        this.tags = trimElementsOrNull(tags);
        this.tagsPresent = true;
    }

    @JsonIgnore
    public boolean isTagsPresent() {
        return tagsPresent;
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(Long ownerId) {
        this.ownerId = ownerId;
        this.ownerIdPresent = true;
    }

    @JsonIgnore
    public boolean isOwnerIdPresent() {
        return ownerIdPresent;
    }

    @JsonIgnore
    @AssertTrue(message = "Title must not be null")
    public boolean isTitleNotExplicitNull() {
        return !titlePresent || title != null;
    }

    @JsonIgnore
    @AssertTrue(message = "Description must not be null")
    public boolean isDescriptionNotExplicitNull() {
        return !descriptionPresent || description != null;
    }

    @JsonIgnore
    @AssertTrue(message = "Tags must not be null (use an empty array to clear tags)")
    public boolean isTagsNotExplicitNull() {
        return !tagsPresent || tags != null;
    }

    @JsonIgnore
    @AssertTrue(message = "Owner ID must not be null")
    public boolean isOwnerIdNotExplicitNull() {
        return !ownerIdPresent || ownerId != null;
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
