package com.growthpath.dto.response;

import java.util.List;

/** Public gallery data. File identifiers stay inside the application. */
public record MediaListing(List<Card> cards, List<CategoryOption> categories, int page,
                           boolean previous, boolean next) {
    /** A published video card and its availability of a custom cover. */
    public record Card(long id, String title, String summary, String category, String duration, boolean hasCover) {
    }

    /** Category for which at least one published video exists. */
    public record CategoryOption(long id, String label) {
    }
}
