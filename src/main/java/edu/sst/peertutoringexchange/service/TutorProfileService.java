package edu.sst.peertutoringexchange.service;

import edu.sst.peertutoringexchange.dto.TutorProfileCreateRequest;
import edu.sst.peertutoringexchange.dto.TutorProfilePageResponse;
import edu.sst.peertutoringexchange.dto.TutorProfilePatchRequest;
import edu.sst.peertutoringexchange.dto.TutorProfileReplaceRequest;
import edu.sst.peertutoringexchange.dto.TutorProfileResponse;
import edu.sst.peertutoringexchange.entity.TutorProfile;
import edu.sst.peertutoringexchange.exception.DuplicateTutorProfileEmailException;
import edu.sst.peertutoringexchange.exception.InvalidRequestException;
import edu.sst.peertutoringexchange.exception.TutorProfileNotFoundException;
import edu.sst.peertutoringexchange.repository.TutorProfileRepository;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/**
 * Business logic and DTO mapping for TutorProfile operations.
 */
@Service
public class TutorProfileService {

    private final TutorProfileRepository tutorProfileRepository;

    public TutorProfileService(TutorProfileRepository tutorProfileRepository) {
        this.tutorProfileRepository = tutorProfileRepository;
    }

    @Transactional
    public TutorProfileResponse create(TutorProfileCreateRequest request) {
        String normalizedEmail = normalizeEmail(request.getEmail());
        ensureEmailAvailable(normalizedEmail, null);

        TutorProfile profile = new TutorProfile(
                request.getTutorName().trim(),
                normalizedEmail,
                request.getBio().trim(),
                normalizeTags(request.getTags())
        );

        TutorProfile saved = saveWithEmailConflictTranslation(profile, normalizedEmail);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public TutorProfilePageResponse findAll(int page, int size) {
        Pageable pageable = buildPageable(page, size);
        Page<TutorProfile> results = tutorProfileRepository.findAll(pageable);
        return toPageResponse(results);
    }

    @Transactional(readOnly = true)
    public TutorProfileResponse findById(Long id) {
        return toResponse(getExistingProfile(id));
    }

    @Transactional
    public TutorProfileResponse replace(Long id, TutorProfileReplaceRequest request) {
        TutorProfile profile = getExistingProfile(id);

        String normalizedEmail = normalizeEmail(request.getEmail());
        ensureEmailAvailable(normalizedEmail, id);

        profile.setTutorName(request.getTutorName().trim());
        profile.setEmail(normalizedEmail);
        profile.setBio(request.getBio().trim());
        profile.setTags(normalizeTags(request.getTags()));
        profile.touchUpdatedAt();

        TutorProfile saved = saveWithEmailConflictTranslation(profile, normalizedEmail);
        return toResponse(saved);
    }

    @Transactional
    public TutorProfileResponse patch(Long id, TutorProfilePatchRequest request) {
        TutorProfile profile = getExistingProfile(id);
        boolean changed = false;

        if (request.isTutorNamePresent()) {
            if (request.getTutorName() == null) {
                throw new InvalidRequestException("Tutor name must not be null");
            }
            String updatedName = request.getTutorName().trim();
            if (!updatedName.equals(profile.getTutorName())) {
                profile.setTutorName(updatedName);
                changed = true;
            }
        }

        if (request.isEmailPresent()) {
            if (request.getEmail() == null) {
                throw new InvalidRequestException("Email must not be null");
            }
            String normalizedEmail = normalizeEmail(request.getEmail());
            if (!normalizedEmail.equals(profile.getEmail())) {
                ensureEmailAvailable(normalizedEmail, id);
                profile.setEmail(normalizedEmail);
                changed = true;
            }
        }

        if (request.isBioPresent()) {
            if (request.getBio() == null) {
                throw new InvalidRequestException("Bio must not be null");
            }
            String updatedBio = request.getBio().trim();
            if (!updatedBio.equals(profile.getBio())) {
                profile.setBio(updatedBio);
                changed = true;
            }
        }

        if (request.isTagsPresent()) {
            if (request.getTags() == null) {
                throw new InvalidRequestException("Tags must not be null (use an empty array to clear tags)");
            }
            Set<String> normalizedTags = normalizeTags(request.getTags());
            if (!normalizedTags.equals(profile.getTags())) {
                profile.setTags(normalizedTags);
                changed = true;
            }
        }

        if (changed) {
            profile.touchUpdatedAt();
            profile = saveWithEmailConflictTranslation(profile, profile.getEmail());
        }

        return toResponse(profile);
    }

    @Transactional(readOnly = true)
    public TutorProfilePageResponse searchByTag(String tag, int page, int size) {
        if (tag == null || tag.isBlank()) {
            throw new InvalidRequestException("Query parameter 'tag' must not be blank");
        }

        String normalizedTag = tag.trim().toLowerCase(Locale.ROOT);
        if (normalizedTag.length() > 40) {
            throw new InvalidRequestException("Query parameter 'tag' must be between 1 and 40 characters after trimming");
        }

        Pageable pageable = buildPageable(page, size);
        Page<TutorProfile> results = tutorProfileRepository.findDistinctByTag(normalizedTag, pageable);
        return toPageResponse(results);
    }

    private TutorProfile getExistingProfile(Long id) {
        return tutorProfileRepository.findById(id)
                .orElseThrow(() -> new TutorProfileNotFoundException(
                        "Tutor profile not found with id: " + id
                ));
    }

    private void ensureEmailAvailable(String normalizedEmail, Long currentProfileId) {
        Optional<TutorProfile> existing = tutorProfileRepository.findByEmailIgnoreCase(normalizedEmail);
        if (existing.isPresent() && !existing.get().getId().equals(currentProfileId)) {
            throw new DuplicateTutorProfileEmailException(
                    "A tutor profile with email '" + normalizedEmail + "' already exists"
            );
        }
    }

    private TutorProfile saveWithEmailConflictTranslation(TutorProfile profile, String normalizedEmail) {
        try {
            return tutorProfileRepository.saveAndFlush(profile);
        } catch (DataIntegrityViolationException ex) {
            if (isEmailUniqueConstraintViolation(ex)) {
                throw new DuplicateTutorProfileEmailException(
                        "A tutor profile with email '" + normalizedEmail + "' already exists",
                        ex
                );
            }
            throw ex;
        }
    }

    private boolean isEmailUniqueConstraintViolation(DataIntegrityViolationException ex) {
        Throwable cause = ex;
        while (cause != null) {
            if (cause instanceof ConstraintViolationException hibernateEx) {
                String sqlState = hibernateEx.getSQLState();
                String constraintName = lowerOrEmpty(hibernateEx.getConstraintName());
                String message = lowerOrEmpty(hibernateEx.getSQLException() != null
                        ? hibernateEx.getSQLException().getMessage()
                        : hibernateEx.getMessage());
                boolean uniqueViolation = "23505".equals(sqlState) || hibernateEx.getErrorCode() == 23505;
                if (uniqueViolation && referencesTutorProfileEmail(constraintName, message)) {
                    return true;
                }
            } else if (cause instanceof SQLException sqlEx) {
                String sqlState = sqlEx.getSQLState();
                String message = lowerOrEmpty(sqlEx.getMessage());
                boolean uniqueViolation = "23505".equals(sqlState) || sqlEx.getErrorCode() == 23505;
                if (uniqueViolation && referencesTutorProfileEmail("", message)) {
                    return true;
                }
            }
            cause = cause.getCause();
        }
        return false;
    }

    private boolean referencesTutorProfileEmail(String constraintName, String message) {
        boolean matchesConstraint = constraintName.contains("tutor_profiles") && constraintName.contains("email");
        boolean matchesMessage = message.contains("tutor_profiles") && message.contains("email");
        return matchesConstraint || matchesMessage;
    }

    private String lowerOrEmpty(String value) {
        return value == null ? "" : value.toLowerCase(Locale.ROOT);
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private Set<String> normalizeTags(Collection<String> rawTags) {
        Set<String> normalized = new LinkedHashSet<>();
        if (rawTags != null) {
            for (String tag : rawTags) {
                if (tag != null) {
                    normalized.add(tag.trim().toLowerCase(Locale.ROOT));
                }
            }
        }
        return normalized;
    }

    private Pageable buildPageable(int page, int size) {
        if (page < 0) {
            throw new InvalidRequestException("Query parameter 'page' must be at least 0");
        }
        if (size < 1 || size > 100) {
            throw new InvalidRequestException("Query parameter 'size' must be between 1 and 100");
        }
        return PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "id"));
    }

    private TutorProfilePageResponse toPageResponse(Page<TutorProfile> pageResult) {
        List<TutorProfileResponse> content = pageResult.getContent()
                .stream()
                .map(this::toResponse)
                .toList();

        boolean noMatches = pageResult.getTotalElements() == 0;
        boolean first = noMatches || pageResult.getNumber() == 0;
        boolean last = noMatches || pageResult.getNumber() + 1 >= pageResult.getTotalPages();

        return new TutorProfilePageResponse(
                content,
                pageResult.getNumber(),
                pageResult.getSize(),
                pageResult.getTotalElements(),
                pageResult.getTotalPages(),
                first,
                last
        );
    }

    private TutorProfileResponse toResponse(TutorProfile profile) {
        return new TutorProfileResponse(
                profile.getId(),
                profile.getTutorName(),
                profile.getEmail(),
                profile.getBio(),
                new ArrayList<>(profile.getTags()),
                profile.getCreatedAt(),
                profile.getUpdatedAt()
        );
    }
}
