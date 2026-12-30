package com.bhuvan.energypulse.service;

import java.util.List;
import java.util.Map;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import com.bhuvan.energypulse.exception.InvalidPageRequestException;

final class Paging {

    private Paging() {
    }

    /**
     * Replaces the names a client can sort by with entity properties.
     * Rows that tie are ordered by the unique property, so none repeats or goes missing between pages.
     */
    static Pageable resolve(Pageable requested, Map<String, String> sortable, String unique) {
        List<Sort.Order> orders = requested.getSort().stream()
                .map(order -> order.withProperty(property(order.getProperty(), sortable)))
                .toList();
        Sort sort = Sort.by(orders);
        if (sort.getOrderFor(unique) == null) {
            sort = sort.and(Sort.by(unique));
        }
        if (requested.isUnpaged()) {
            return Pageable.unpaged(sort);
        }
        // JPA takes the offset as an int.
        if (requested.getOffset() > Integer.MAX_VALUE) {
            throw new InvalidPageRequestException("There is no page " + requested.getPageNumber() + ".");
        }
        return PageRequest.of(requested.getPageNumber(), requested.getPageSize(), sort);
    }

    private static String property(String name, Map<String, String> sortable) {
        String property = sortable.get(name);
        if (property == null) {
            throw new InvalidPageRequestException("Can't sort by '" + name + "'. Use one of: "
                    + String.join(", ", sortable.keySet().stream().sorted().toList()) + ".");
        }
        return property;
    }
}
