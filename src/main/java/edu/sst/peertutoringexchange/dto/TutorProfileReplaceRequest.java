package edu.sst.peertutoringexchange.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Set;

/**
 * Request DTO for fully replacing an existing TutorProfile (PUT /api/profiles/{id}).
 * All editable fields must be supplied.
 */
public class TutorProfileReplaceRequest {

    @NotBlank(message = "Tutor name is required")
    @Size(max = 120, message = "Tutor name must be at most 120 characters")
    private String tutorName;

    @NotBlank(message = "Email is required")
    @Email(message = "Email must be a valid email address")
    @Size(max = 254, message = "Email must be at most 254 characters")
    private String email;

    @NotBlank(message = "Bio is required")
    @Size(max = 1000, message = "Bio must be at most 1000 characters")
    private String bio;

    @NotNull(message = "Tags must be provided (use an empty array if none)")
    private Set<@NotBlank(message = "Tag must not be blank") @Size(max = 50, message = "Tag must be at most 50 characters") String> tags;

    public TutorProfileReplaceRequest() {
    }

    public TutorProfileReplaceRequest(String tutorName, String email, String bio, Set<String> tags) {
        this.tutorName = tutorName;
        this.email = email;
        this.bio = bio;
        this.tags = tags;
    }

    public String getTutorName() {
        return tutorName;
    }

    public void setTutorName(String tutorName) {
        this.tutorName = tutorName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getBio() {
        return bio;
    }

    public void setBio(String bio) {
        this.bio = bio;
    }

    public Set<String> getTags() {
        return tags;
    }

    public void setTags(Set<String> tags) {
        this.tags = tags;
    }
}
