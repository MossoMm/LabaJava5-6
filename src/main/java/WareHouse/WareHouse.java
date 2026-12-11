package WareHouse;

import PartyModel.Party;
import org.springframework.stereotype.Component;
import java.util.List;
import java.util.Objects;

@Component
public class WareHouse implements EntityStore<String, Party> {

    private final HashTable<String, Party> table = new HashTable<String, Party>();

    @Override
    public void add(String key, Party entity) {
        put(entity);
    }

    @Override
    public Party findByKey(String key) {
        var res = get(key);
        return res.found() ? res.value() : null;
    }

    @Override
    public boolean removeByKey(String key) {
        return delete(key).found();
    }

    @Override
    public boolean contains(String key) {
        return table.containsKey(key);
    }

    @Override
    public List<Party> getAll() {
        return table.getAllValues();
    }

    @Override
    public int size() {
        return table.size();
    }

    @Override
    public void clear() {
        table.clear();
    }

    public HashTable.PutResult put(Party p) {
        Objects.requireNonNull(p, "Партия не может быть null");
        String article = p.getArticle();
        if (article == null || article.isBlank()) {
            throw new IllegalArgumentException("Артикул обязателен");
        }
        return table.put(article, p);
    }

    public HashTable.GetResult<Party> get(String article) {
        return table.get(article);
    }

    public HashTable.DeleteResult delete(String article) {
        return table.delete(article);
    }

    public HashTable.TableSnapshot getSnapshot() {
        return table.getSnapshot();
    }

    public int capacity() { return table.capacity(); }
    public double loadFactor() { return table.loadFactor(); }
    public double avgPutProbes() { return table.avgPutProbes(); }
    public double avgGetProbes() { return table.avgGetProbes(); }
    public double avgDeleteProbes() { return table.avgDeleteProbes(); }
}