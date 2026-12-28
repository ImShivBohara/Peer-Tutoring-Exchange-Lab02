package edu.sst.peertutoringexchange.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.ArrayList;
import java.util.List;

/**
 * Request DTO for partially updating a TutorProfile (PATCH /api/profiles/{id}).
 * Tracks which JSON properties were actually supplied so omitted fields remain unchanged
 * while explicit null values for required fields are rejected with HTTP 400.
 * Supplying an empty array for tags clears existing tags. An empty object {} is a valid no-op.
 */
public class TutorProfilePatchRequest {

    @Pattern(regexp = "(?s).*\\S.*", message = "Tutor name must not be blank")
    @Size(min = 2, max = 100, message = "Tutor name must be between 2 and 100 characters after trimming")
    private String tutorName;

    @Pattern(regexp = "(?s).*\\S.*", message = "Email must not be blank")
    @Email(message = "Email must be a valid email address")
    @Size(max = 254, message = "Email must be at most 254 characters")
    private String email;

    @Pattern(regexp = "(?s).*\\S.*", message = "Bio must not be blank")
    @Size(min = 5, max = 1000, message = "Bio must be between 5 and 1000 characters after trimming")
    private String bio;

    @Size(max = 10, message = "At most 10 tags are allowed")
    private List<
            @NotBlank(message = "Tag must not be blank")
            @Size(min = 1, max = 40, message = "Tag must be between 1 and 40 characters after trimming")
            String> tags;

    private boolean tutorNamePresent;
    private boolean emailPresent;
    private boolean bioPresent;
    private boolean tagsPresent;

    public TutorProfilePatchRequest() {
    }

    public String getTutorName() {
        return tutorName;
    }

    public void setTutorName(String tutorName) {
        this.tutorName = trimOrNull(tutorName);
        this.tutorNamePresent = true;
    }

    @JsonIgnore
    public boolean isTutorNamePresent() {
        return tutorNamePresent;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = trimOrNull(email);
        this.emailPresent = true;
    }

    @JsonIgnore
    public boolean isEmailPresent() {
        return emailPresent;
    }

    public String getBio() {
        return bio;
    }

    public void setBio(String bio) {
        this.bio = trimOrNull(bio);
        this.bioPresent = true;
    }

    @JsonIgnore
    public boolean isBioPresent() {
        return bioPresent;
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

    @JsonIgnore
    @AssertTrue(message = "Tutor name must not be null")
    public boolean isTutorNameNotExplicitNull() {
        return !tutorNamePresent || tutorName != null;
    }

    @JsonIgnore
    @AssertTrue(message = "Email must not be null")
    public boolean isEmailNotExplicitNull() {
        return !emailPresent || email != null;
    }

    @JsonIgnore
    @AssertTrue(message = "Bio must not be null")
    public boolean isBioNotExplicitNull() {
        return !bioPresent || bio != null;
    }

    @JsonIgnore
    @AssertTrue(message = "Tags must not be null (use an empty array to clear tags)")
    public boolean isTagsNotExplicitNull() {
        return !tagsPresent || tags != null;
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
