package edu.sst.peertutoringexchange.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.Set;

/**
 * Request DTO for partially updating a TutoringOffer (PATCH /api/listings/{id}).
 * Null fields are treated as omitted and leave the existing values unchanged.
 * Supplying an empty array for tags clears existing tags.
 */
public class TutoringOfferPatchRequest {

    @Pattern(regexp = ".*\\S.*", message = "Title must not be blank")
    @Size(max = 150, message = "Title must be at most 150 characters")
    private String title;

    @Pattern(regexp = ".*\\S.*", message = "Description must not be blank")
    @Size(max = 2000, message = "Description must be at most 2000 characters")
    private String description;

    private Set<@NotBlank(message = "Tag must not be blank") @Size(max = 50, message = "Tag must be at most 50 characters") String> tags;

    @Positive(message = "Owner ID must be a positive number")
    private Long ownerId;

    public TutoringOfferPatchRequest() {
    }

    public TutoringOfferPatchRequest(String title, String description, Set<String> tags, Long ownerId) {
        this.title = title;
        this.description = description;
        this.tags = tags;
        this.ownerId = ownerId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Set<String> getTags() {
        return tags;
    }

    public void setTags(Set<String> tags) {
        this.tags = tags;
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(Long ownerId) {
        this.ownerId = ownerId;
    }
}
