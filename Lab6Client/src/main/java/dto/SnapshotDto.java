package dto;

import java.util.List;

public record SnapshotDto(
        int capacity,
        int size,
        double loadFactor,
        List<CellDto> cells
) {
    public record CellDto(
            int index,
            String key,
            String value,
            boolean deleted
    ) {}
}