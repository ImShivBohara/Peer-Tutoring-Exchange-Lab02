package edu.sst.peertutoringexchange.dto;

import java.util.List;

/**
 * Paginated response DTO wrapping a page of TutorProfileResponse items.
 */
public class TutorProfilePageResponse {

    private List<TutorProfileResponse> content;
    private Integer page;
    private Integer size;
    private Long totalElements;
    private Integer totalPages;
    private Boolean first;
    private Boolean last;

    public TutorProfilePageResponse() {
    }

    public TutorProfilePageResponse(
            List<TutorProfileResponse> content,
            Integer page,
            Integer size,
            Long totalElements,
            Integer totalPages,
            Boolean first,
            Boolean last
    ) {
        this.content = content;
        this.page = page;
        this.size = size;
        this.totalElements = totalElements;
        this.totalPages = totalPages;
        this.first = first;
        this.last = last;
    }

    public List<TutorProfileResponse> getContent() {
        return content;
    }

    public void setContent(List<TutorProfileResponse> content) {
        this.content = content;
    }

    public Integer getPage() {
        return page;
    }

    public void setPage(Integer page) {
        this.page = page;
    }

    public Integer getSize() {
        return size;
    }

    public void setSize(Integer size) {
        this.size = size;
    }

    public Long getTotalElements() {
        return totalElements;
    }

    public void setTotalElements(Long totalElements) {
        this.totalElements = totalElements;
    }

    public Integer getTotalPages() {
        return totalPages;
    }

    public void setTotalPages(Integer totalPages) {
        this.totalPages = totalPages;
    }

    public Boolean getFirst() {
        return first;
    }

    public void setFirst(Boolean first) {
        this.first = first;
    }

    public Boolean getLast() {
        return last;
    }

    public void setLast(Boolean last) {
        this.last = last;
    }
}
