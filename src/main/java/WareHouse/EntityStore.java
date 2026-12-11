package WareHouse;

import java.util.List;

public interface EntityStore<K, T> {
    void add(K key, T entity);
    T findByKey(K key);
    boolean removeByKey(K key);
    boolean contains(K key);
    List<T> getAll();
    int size();
    void clear();
}