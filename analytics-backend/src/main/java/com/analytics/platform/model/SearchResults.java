package com.analytics.platform.model;

import java.util.List;

public record SearchResults(String query, int page, long totalHits, List<Metric> results) {}
