package edu.sst.peertutoringexchange.service;

import edu.sst.peertutoringexchange.dto.TutoringOfferCreateRequest;
import edu.sst.peertutoringexchange.dto.TutoringOfferPatchRequest;
import edu.sst.peertutoringexchange.dto.TutoringOfferReplaceRequest;
import edu.sst.peertutoringexchange.dto.TutoringOfferResponse;
import edu.sst.peertutoringexchange.entity.TutorProfile;
import edu.sst.peertutoringexchange.entity.TutoringOffer;
import edu.sst.peertutoringexchange.repository.TutorProfileRepository;
import edu.sst.peertutoringexchange.repository.TutoringOfferRepository;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Business logic and DTO mapping for TutoringOffer operations.
 */
@Service
public class TutoringOfferService {

    private final TutoringOfferRepository tutoringOfferRepository;
    private final TutorProfileRepository tutorProfileRepository;

    public TutoringOfferService(
            TutoringOfferRepository tutoringOfferRepository,
            TutorProfileRepository tutorProfileRepository
    ) {
        this.tutoringOfferRepository = tutoringOfferRepository;
        this.tutorProfileRepository = tutorProfileRepository;
    }

    @Transactional
    public TutoringOfferResponse create(TutoringOfferCreateRequest request) {
        TutorProfile owner = getExistingOwner(request.getOwnerId());

        TutoringOffer offer = new TutoringOffer(
                request.getTitle().trim(),
                request.getDescription().trim(),
                normalizeTags(request.getTags()),
                owner
        );

        TutoringOffer saved = tutoringOfferRepository.saveAndFlush(offer);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<TutoringOfferResponse> findAll() {
        return tutoringOfferRepository.findAll(Sort.by(Sort.Direction.ASC, "id"))
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public TutoringOfferResponse findById(Long id) {
        return toResponse(getExistingOffer(id));
    }

    @Transactional
    public TutoringOfferResponse replace(Long id, TutoringOfferReplaceRequest request) {
        TutoringOffer offer = getExistingOffer(id);
        TutorProfile owner = getExistingOwner(request.getOwnerId());

        offer.setTitle(request.getTitle().trim());
        offer.setDescription(request.getDescription().trim());
        offer.setTags(normalizeTags(request.getTags()));
        offer.setOwner(owner);
        offer.touchUpdatedAt();

        TutoringOffer saved = tutoringOfferRepository.saveAndFlush(offer);
        return toResponse(saved);
    }

    @Transactional
    public TutoringOfferResponse patch(Long id, TutoringOfferPatchRequest request) {
        TutoringOffer offer = getExistingOffer(id);
        boolean changed = false;

        if (request.getTitle() != null) {
            String updatedTitle = request.getTitle().trim();
            if (!updatedTitle.equals(offer.getTitle())) {
                offer.setTitle(updatedTitle);
                changed = true;
            }
        }

        if (request.getDescription() != null) {
            String updatedDescription = request.getDescription().trim();
            if (!updatedDescription.equals(offer.getDescription())) {
                offer.setDescription(updatedDescription);
                changed = true;
            }
        }

        if (request.getTags() != null) {
            Set<String> normalizedTags = normalizeTags(request.getTags());
            if (!normalizedTags.equals(offer.getTags())) {
                offer.setTags(normalizedTags);
                changed = true;
            }
        }

        if (request.getOwnerId() != null) {
            Long currentOwnerId = offer.getOwner().getId();
            if (!request.getOwnerId().equals(currentOwnerId)) {
                TutorProfile newOwner = getExistingOwner(request.getOwnerId());
                offer.setOwner(newOwner);
                changed = true;
            }
        }

        if (changed) {
            offer.touchUpdatedAt();
            offer = tutoringOfferRepository.saveAndFlush(offer);
        }

        return toResponse(offer);
    }

    @Transactional(readOnly = true)
    public List<TutoringOfferResponse> searchByTag(String tag) {
        if (tag == null || tag.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Query parameter 'tag' must not be blank"
            );
        }

        String normalizedTag = tag.trim().toLowerCase(Locale.ROOT);
        return tutoringOfferRepository.findDistinctByTag(normalizedTag)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TutoringOfferResponse> findByOwnerId(Long ownerId) {
        if (!tutorProfileRepository.existsById(ownerId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Tutor profile not found with id: " + ownerId
            );
        }

        return tutoringOfferRepository.findByOwner_Id(ownerId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private TutoringOffer getExistingOffer(Long id) {
        return tutoringOfferRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Tutoring offer not found with id: " + id
                ));
    }

    private TutorProfile getExistingOwner(Long ownerId) {
        return tutorProfileRepository.findById(ownerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Tutor profile not found with id: " + ownerId
                ));
    }

    private Set<String> normalizeTags(Set<String> rawTags) {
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

    private TutoringOfferResponse toResponse(TutoringOffer offer) {
        TutorProfile owner = offer.getOwner();
        return new TutoringOfferResponse(
                offer.getId(),
                offer.getTitle(),
                offer.getDescription(),
                new ArrayList<>(offer.getTags()),
                owner.getId(),
                owner.getTutorName(),
                offer.getCreatedAt(),
                offer.getUpdatedAt()
        );
    }
}
