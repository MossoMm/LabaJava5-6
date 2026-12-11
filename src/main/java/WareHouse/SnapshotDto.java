package WareHouse;

import java.util.List;

//DTO для передачи снимка хеш-таблицы клиенту.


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