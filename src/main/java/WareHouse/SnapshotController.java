package WareHouse;

import WareHouse.SnapshotDto;
import WareHouse.SnapshotDto.CellDto;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;


@RestController
@RequestMapping("/api/parties")
public class SnapshotController {
    private final WarehouseService service;

    public SnapshotController(WarehouseService service) {
        this.service = service;
    }
    
    @GetMapping("/snapshot")
    public SnapshotDto getSnapshot() {
        HashTable.TableSnapshot snapshot = service.getSnapshot();

        List<CellDto> cells = new ArrayList<>();
        for (int i = 0; i < snapshot.capacity; i++) {
            String key = snapshot.keys[i] != null ? snapshot.keys[i].toString() : null;
            String value = snapshot.values[i] != null ? snapshot.values[i].toString() : null;
            boolean deleted = snapshot.deleted[i];
            cells.add(new CellDto(i, key, value, deleted));
        }

        return new SnapshotDto(
                snapshot.capacity,
                snapshot.size,
                service.loadFactor(),
                cells
        );
    }
}