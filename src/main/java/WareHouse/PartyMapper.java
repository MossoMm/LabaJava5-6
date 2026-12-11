package WareHouse;

import PartyModel.ArchiveParty;
import PartyModel.ImportParty;
import PartyModel.Party;
import PartyModel.RegularParty;

public final class PartyMapper {
    private PartyMapper() {}

    public static PartyDto toDto(Party p) {
        String country = p instanceof ImportParty ip ? ip.getCountry() : null;
        String customs = p instanceof ImportParty ip ? ip.getCustomsCode() : null;
        return new PartyDto(
                p.getArticle(),
                p.getName(),
                p.getQuantity(),
                p.getCell(),
                p.getDate(),
                p.getTypeCode(),
                country,
                customs
        );
    }

    public static Party toEntity(PartyDto dto) {
        return switch (dto.type()) {
            case "ARCHIVE" -> new ArchiveParty(
                    dto.article(), dto.name(), dto.quantity(), dto.cell(), dto.date()
            );
            case "IMPORT" -> new ImportParty(
                    dto.article(), dto.name(), dto.quantity(), dto.cell(), dto.date(),
                    dto.country(), dto.customsCode()
            );
            default -> new RegularParty(
                    dto.article(), dto.name(), dto.quantity(), dto.cell(), dto.date()
            );
        };
    }
}