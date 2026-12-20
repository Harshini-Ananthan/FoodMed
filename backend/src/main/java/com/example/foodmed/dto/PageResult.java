package com.example.foodmed.dto;

import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public record PageResult<T>(List<T> items, int page, int totalPages, long totalItems) {
    public static <T> PageResult<T> from(Page<T> results) {
        return new PageResult<>(results.getContent(), results.getNumber(), results.getTotalPages(), results.getTotalElements());
    }

    public static PageRequest request(int page, int size, Sort sort) {
        if (page < 0 || size < 1 || size > 50 || (long) page * size > Integer.MAX_VALUE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Use a valid zero-based page and a page size between 1 and 50.");
        }
        return PageRequest.of(page, size, sort);
    }
}
