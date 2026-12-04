package com.example.myapp.web;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

final class PageUtil {
    private PageUtil() {}

    static Pageable of(int page) {
        return PageRequest.of(Math.max(page, 0), 10, Sort.by("id"));
    }

    static boolean blank(String s) { return s == null || s.isBlank(); }
}
