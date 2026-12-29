package br.com.studyflow.routine;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

record Routine(@NotNull @Min(0) Long version, @NotNull List<@NotNull @Valid Block> blocks,
               @JsonInclude(JsonInclude.Include.NON_EMPTY)
               Map<@Min(1) Long, @NotNull @Pattern(regexp = "#[a-fA-F0-9]{6}") String> colors) {
    record Block(@Min(1) long subjectId, @Min(1) @Max(7) int day,
                 @NotNull @Min(0) Integer start, @Min(1) @Max(1440) int end) {}

    Routine chronological() {
        var sorted = blocks.stream().sorted(Comparator.comparingInt(Block::day)
                .thenComparingInt(Block::start)).toList();
        Block previous = null;
        for (Block block : sorted) {
            if (block.start() >= block.end() ||
                    (previous != null && previous.day() == block.day() && previous.end() > block.start())) {
                throw new IllegalArgumentException("invalid_interval");
            }
            previous = block;
        }
        return new Routine(version, sorted, colors);
    }
}
