package WareHouse;

import PartyModel.Party;
import Serialization.PartyData;
import Serialization.SerializationException;
import Serialization.Serializer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ExportImportController {
    private final WarehouseService service;
    private final Map<String, Serializer<PartyData>> serializers;

    public ExportImportController(WarehouseService service, Map<String, Serializer<PartyData>> serializers) {
        this.service = service;
        this.serializers = serializers;
    }

    @PostMapping("/export")
    public ResponseEntity<byte[]> export(@RequestParam(defaultValue = "json") String format) {
        Serializer<PartyData> s = serializers.get(format.toLowerCase());
        if (s == null) return ResponseEntity.badRequest().build();
        try {
            Path tmp = Files.createTempFile("export-", "." + format);
            s.save(service.getPartyData(), tmp);
            byte[] bytes = Files.readAllBytes(tmp);
            Files.delete(tmp);
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"export." + format + "\"")
                    .body(bytes);
        } catch (IOException | SerializationException e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    @PostMapping("/import")
    public ResponseEntity<Void> importData(@RequestParam(defaultValue = "json") String format, @RequestBody byte[] dataBytes) {
        Serializer<PartyData> s = serializers.get(format.toLowerCase());
        if (s == null) return ResponseEntity.badRequest().build();
        try {
            Path tmp = Files.createTempFile("import-", "." + format);
            Files.write(tmp, dataBytes);
            PartyData data = s.load(tmp);
            Files.delete(tmp);
            service.clear();
            for (Party p : data.toParties()) {
                try {
                    service.add(p);
                } catch (PartyExceptions ignored) {}
            }
            return ResponseEntity.ok().build();
        } catch (IOException | SerializationException e) {
            return ResponseEntity.badRequest().build();
        }
    }
}