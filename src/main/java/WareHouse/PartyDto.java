package WareHouse;

import java.time.LocalDate;

public record PartyDto(
        String article,
        String name,
        int quantity,
        String cell,
        LocalDate date,
        String type,
        String country,
        String customsCode
) {}