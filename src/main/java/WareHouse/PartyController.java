package WareHouse;

import PartyModel.Party;
import WareHouse.PartyDto;
import WareHouse.PartyMapper;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/parties")
public class PartyController {
    private final WarehouseService service;

    public PartyController(WarehouseService service) {
        this.service = service;
    }

    @GetMapping
    public List<PartyDto> getAll(@RequestParam(required = false) String filter) {
        return service.findAllFiltered(filter).stream()
                .map(PartyMapper::toDto)
                .toList();
    }

    @GetMapping("/{article}")
    public PartyDto getById(@PathVariable String article) {
        return PartyMapper.toDto(service.findByKey(article));
    }

    @PostMapping
    public ResponseEntity<PartyDto> create(@RequestBody PartyDto dto) {
        Party created = service.add(PartyMapper.toEntity(dto));
        return ResponseEntity.status(HttpStatus.CREATED)
                .header(HttpHeaders.LOCATION, "/api/parties/" + created.getArticle())
                .body(PartyMapper.toDto(created));
    }

    @PutMapping("/{article}")
    public PartyDto update(@PathVariable String article, @RequestBody PartyDto dto) {
        return PartyMapper.toDto(service.update(article, PartyMapper.toEntity(dto)));
    }

    @DeleteMapping("/{article}")
    public ResponseEntity<Void> delete(@PathVariable String article) {
        service.removeByKey(article);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/range")
    public List<PartyDto> getRange(@RequestParam String from, @RequestParam String to) {
        return service.getRange(from, to).stream()
                .map(PartyMapper::toDto)
                .toList();
    }
}