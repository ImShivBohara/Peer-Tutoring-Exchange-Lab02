package edu.sst.peertutoringexchange.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.ArrayList;
import java.util.List;

/**
 * Request DTO for fully replacing an existing TutorProfile (PUT /api/profiles/{id}).
 * All editable fields must be supplied. Text fields and tag items are trimmed before validation.
 */
public class TutorProfileReplaceRequest {

    @NotBlank(message = "Tutor name is required")
    @Size(min = 2, max = 100, message = "Tutor name must be between 2 and 100 characters after trimming")
    private String tutorName;

    @NotBlank(message = "Email is required")
    @Email(message = "Email must be a valid email address")
    @Size(max = 254, message = "Email must be at most 254 characters")
    private String email;

    @NotBlank(message = "Bio is required")
    @Size(min = 5, max = 1000, message = "Bio must be between 5 and 1000 characters after trimming")
    private String bio;

    @NotNull(message = "Tags must be provided (use an empty array if none)")
    @Size(max = 10, message = "At most 10 tags are allowed")
    private List<
            @NotBlank(message = "Tag must not be blank")
            @Size(min = 1, max = 40, message = "Tag must be between 1 and 40 characters after trimming")
            String> tags;

    public TutorProfileReplaceRequest() {
    }

    public TutorProfileReplaceRequest(String tutorName, String email, String bio, List<String> tags) {
        setTutorName(tutorName);
        setEmail(email);
        setBio(bio);
        setTags(tags);
    }

    public String getTutorName() {
        return tutorName;
    }

    public void setTutorName(String tutorName) {
        this.tutorName = trimOrNull(tutorName);
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = trimOrNull(email);
    }

    public String getBio() {
        return bio;
    }

    public void setBio(String bio) {
        this.bio = trimOrNull(bio);
    }

    public List<String> getTags() {
        return tags;
    }

    public void setTags(List<String> tags) {
        this.tags = trimElementsOrNull(tags);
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
