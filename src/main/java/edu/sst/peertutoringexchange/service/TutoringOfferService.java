package edu.sst.peertutoringexchange.service;

import edu.sst.peertutoringexchange.dto.TutoringOfferCreateRequest;
import edu.sst.peertutoringexchange.dto.TutoringOfferPageResponse;
import edu.sst.peertutoringexchange.dto.TutoringOfferPatchRequest;
import edu.sst.peertutoringexchange.dto.TutoringOfferReplaceRequest;
import edu.sst.peertutoringexchange.dto.TutoringOfferResponse;
import edu.sst.peertutoringexchange.entity.TutorProfile;
import edu.sst.peertutoringexchange.entity.TutoringOffer;
import edu.sst.peertutoringexchange.repository.TutorProfileRepository;
import edu.sst.peertutoringexchange.repository.TutoringOfferRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.Collection;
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
    public TutoringOfferPageResponse findAll(int page, int size) {
        Pageable pageable = buildPageable(page, size);
        Page<TutoringOffer> results = tutoringOfferRepository.findAll(pageable);
        return toPageResponse(results);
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

        if (request.isTitlePresent()) {
            if (request.getTitle() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Title must not be null");
            }
            String updatedTitle = request.getTitle().trim();
            if (!updatedTitle.equals(offer.getTitle())) {
                offer.setTitle(updatedTitle);
                changed = true;
            }
        }

        if (request.isDescriptionPresent()) {
            if (request.getDescription() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Description must not be null");
            }
            String updatedDescription = request.getDescription().trim();
            if (!updatedDescription.equals(offer.getDescription())) {
                offer.setDescription(updatedDescription);
                changed = true;
            }
        }

        if (request.isTagsPresent()) {
            if (request.getTags() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tags must not be null (use an empty array to clear tags)");
            }
            Set<String> normalizedTags = normalizeTags(request.getTags());
            if (!normalizedTags.equals(offer.getTags())) {
                offer.setTags(normalizedTags);
                changed = true;
            }
        }

        if (request.isOwnerIdPresent()) {
            if (request.getOwnerId() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Owner ID must not be null");
            }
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
    public TutoringOfferPageResponse searchByTag(String tag, int page, int size) {
        if (tag == null || tag.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Query parameter 'tag' must not be blank"
            );
        }

        String normalizedTag = tag.trim().toLowerCase(Locale.ROOT);
        if (normalizedTag.length() > 40) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Query parameter 'tag' must be between 1 and 40 characters after trimming"
            );
        }

        Pageable pageable = buildPageable(page, size);
        Page<TutoringOffer> results = tutoringOfferRepository.findDistinctByTag(normalizedTag, pageable);
        return toPageResponse(results);
    }

    @Transactional(readOnly = true)
    public TutoringOfferPageResponse findByOwnerId(Long ownerId, int page, int size) {
        if (!tutorProfileRepository.existsById(ownerId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Tutor profile not found with id: " + ownerId
            );
        }

        Pageable pageable = buildPageable(page, size);
        Page<TutoringOffer> results = tutoringOfferRepository.findByOwner_Id(ownerId, pageable);
        return toPageResponse(results);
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
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Query parameter 'page' must be at least 0");
        }
        if (size < 1 || size > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Query parameter 'size' must be between 1 and 100");
        }
        return PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "id"));
    }

    private TutoringOfferPageResponse toPageResponse(Page<TutoringOffer> pageResult) {
        List<TutoringOfferResponse> content = pageResult.getContent()
                .stream()
                .map(this::toResponse)
                .toList();

        boolean noMatches = pageResult.getTotalElements() == 0;
        boolean first = noMatches || pageResult.getNumber() == 0;
        boolean last = noMatches || pageResult.getNumber() + 1 >= pageResult.getTotalPages();

        return new TutoringOfferPageResponse(
                content,
                pageResult.getNumber(),
                pageResult.getSize(),
                pageResult.getTotalElements(),
                pageResult.getTotalPages(),
                first,
                last
        );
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
