package edu.sst.peertutoringexchange.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Set;

/**
 * Request DTO for partially updating a TutorProfile (PATCH /api/profiles/{id}).
 * Null fields are treated as omitted and leave the existing values unchanged.
 * Supplying an empty array for tags clears existing tags.
 */
public class TutorProfilePatchRequest {

    @Pattern(regexp = ".*\\S.*", message = "Tutor name must not be blank")
    @Size(max = 120, message = "Tutor name must be at most 120 characters")
    private String tutorName;

    @Pattern(regexp = ".*\\S.*", message = "Email must not be blank")
    @Email(message = "Email must be a valid email address")
    @Size(max = 254, message = "Email must be at most 254 characters")
    private String email;

    @Pattern(regexp = ".*\\S.*", message = "Bio must not be blank")
    @Size(max = 1000, message = "Bio must be at most 1000 characters")
    private String bio;

    private Set<@NotBlank(message = "Tag must not be blank") @Size(max = 50, message = "Tag must be at most 50 characters") String> tags;

    public TutorProfilePatchRequest() {
    }

    public TutorProfilePatchRequest(String tutorName, String email, String bio, Set<String> tags) {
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
