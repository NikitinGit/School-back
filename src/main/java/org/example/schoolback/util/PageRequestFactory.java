package org.example.schoolback.util;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.util.StringUtils;

public final class PageRequestFactory {
    private PageRequestFactory() {}

    public static PageRequest create(int page, int size, String sortBy, String sortDir) {
        if (!StringUtils.hasText(sortBy)) {
            throw new IllegalArgumentException("Укажите поле сортировки");
        }
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
        return create(page, size, Sort.by(direction, sortBy));
    }

    public static PageRequest create(int page, int size) {
        return create(page, size, Sort.unsorted());
    }

    private static PageRequest create(int page, int size, Sort sort) {
        if (page < 0) {
            throw new IllegalArgumentException("Номер страницы не может быть отрицательным");
        }
        if (size < 1) {
            throw new IllegalArgumentException("Размер страницы должен быть больше нуля");
        }
        return PageRequest.of(page, size, sort);
    }
}
