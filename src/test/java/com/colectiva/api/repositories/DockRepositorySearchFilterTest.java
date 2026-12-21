package com.colectiva.api.repositories;

import org.junit.jupiter.api.Test;

import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

class DockRepositorySearchFilterTest {
    @Test
    void searchFilterKeepsSpacesBeforeRegexpReplace() {
        String sql = DockRepository.SEARCH_FILTER;
        assertFalse(sql.contains("ANDregexp"), sql);
        assertFalse(Pattern.compile("[A-Za-z]regexp_replace").matcher(sql).find(), sql);
        assertTrue(sql.contains("AND " + DockRepository.NORMALIZED_DOCK), sql);
        assertTrue(sql.contains("dock.id AND\n" + DockRepository.NORMALIZED_SYNONYM), sql);
        assertTrue(sql.contains("regexp_split_to_table(\n" + DockRepository.NORMALIZED_QUERY), sql);
    }
}
