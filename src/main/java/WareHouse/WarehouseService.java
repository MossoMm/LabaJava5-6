package WareHouse;

import PartyModel.Editable;
import PartyModel.Party;
import Serialization.PartyData;
import Serialization.SerializationException;
import Serialization.Serializer;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import org.springframework.stereotype.Service;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

@Service
public class WarehouseService {
    private final EntityStore<String, Party> store;
    private final ObservableList<Party> observableParties = FXCollections.observableArrayList();

    public WarehouseService(EntityStore<String, Party> store) {
        this.store = store;
        observableParties.addAll(store.getAll());
    }

    public ObservableList<Party> getObservableParties() {
        return observableParties;
    }

    public Party findByKey(String article) {
        Party party = store.findByKey(article);
        if (party == null) {
            throw new PartyExceptions(
                    PartyExceptions.ErrorCode.NOT_FOUND,
                    "Партия с артикулом " + article + " не найдена"
            );
        }
        return party;
    }

    public Party add(Party party) {
        if (store.contains(party.getArticle())) {
            throw new PartyExceptions(
                    PartyExceptions.ErrorCode.DUPLICATE,
                    "Партия с артикулом " + party.getArticle() + " уже существует"
            );
        }
        store.add(party.getArticle(), party);
        Platform.runLater(() -> observableParties.add(party));
        return party;
    }

    public Party update(String article, Party updatedParty) {
        Party existing = findByKey(article);
        if (!(existing instanceof Editable)) {
            throw new PartyExceptions(
                    PartyExceptions.ErrorCode.NOT_EDITABLE,
                    "Нельзя изменить read-only запись: " + article
            );
        }
        store.add(article, updatedParty);
        Platform.runLater(() -> {
            observableParties.remove(existing);
            observableParties.add(updatedParty);
        });
        return updatedParty;
    }

    public void removeByKey(String article) {
        Party existing = findByKey(article);
        store.removeByKey(article);
        Platform.runLater(() -> observableParties.remove(existing));
    }

    public List<Party> findAllFiltered(String filter) {
        if (filter == null || filter.isBlank()) {
            return store.getAll();
        }
        String lowerFilter = filter.toLowerCase();
        return store.getAll().stream()
                .filter(p -> (p.getName() != null && p.getName().toLowerCase().contains(lowerFilter)) ||
                        (p.getArticle() != null && p.getArticle().toLowerCase().contains(lowerFilter)))
                .toList();
    }

    public List<Party> getRange(String from, String to) {
        return store.getAll().stream()
                .filter(p -> p.getArticle().compareTo(from) >= 0 && p.getArticle().compareTo(to) <= 0)
                .toList();
    }

    public void clear() {
        store.clear();
        Platform.runLater(() -> observableParties.clear());
    }

    public PartyData getPartyData() {
        return PartyData.from(store.getAll().toArray(new Party[0]));
    }

    public int size() {
        return store.size();
    }

    public int capacity() {
        return ((WareHouse) store).capacity();
    }

    public double loadFactor() {
        return ((WareHouse) store).loadFactor();
    }
    public HashTable.TableSnapshot getSnapshot() {
        return ((WareHouse)store).getSnapshot();
    }
    public void exportToFile(Serializer<PartyData> serializer, File file) throws IOException, SerializationException {
        Path target = file.toPath().toString().toLowerCase(Locale.ROOT).endsWith(serializer.extension())
                ? file.toPath() : file.toPath().resolveSibling(file.getName() + serializer.extension());
        serializer.save(getPartyData(), target);
    }

    public void importFromFile(Serializer<PartyData> serializer, File file) throws IOException, SerializationException {
        PartyData data = serializer.load(file.toPath());
        clear();
        for (Party p : data.toParties()) {
            try {
                add(p);
            } catch (PartyExceptions ignored) {}
        }
    }
}