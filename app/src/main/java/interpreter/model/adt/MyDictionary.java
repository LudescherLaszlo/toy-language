package interpreter.model.adt;

import java.util.HashMap;
import java.util.Map;

import interpreter.exceptions.ADTException;

public class MyDictionary<K, V> implements IDictionary<K, V> {
    private final Map<K, V> dictionary = new HashMap<>();

    @Override
    public synchronized boolean isDefined(K key) {
        return dictionary.containsKey(key);
    }

    @Override
    public synchronized V lookup(K key) throws ADTException {
        if (!isDefined(key)) {
            throw new ADTException("Key '" + key + "' is not defined in the dictionary.");
        }
        return dictionary.get(key);
    }

    @Override
    public synchronized void put(K key, V value) {
        dictionary.put(key, value);
    }

    @Override
    public synchronized void update(K key, V value) throws ADTException {
        if (!isDefined(key)) {
            throw new ADTException("Key '" + key + "' is not defined. Cannot update.");
        }
        dictionary.put(key, value);
    }

    @Override
    public synchronized void remove(K key) throws ADTException {
        if (!isDefined(key)) {
            throw new ADTException("Key '" + key + "' is not defined. Cannot remove.");
        }
        dictionary.remove(key);
    }

    @Override
    public synchronized Map<K, V> toMap() {
        return Map.copyOf(dictionary);
    }

    @Override
    public synchronized IDictionary<K, V> copy() {
        MyDictionary<K, V> copy = new MyDictionary<>();
        dictionary.forEach(copy::put);
        return copy;
    }

    @Override
    public synchronized String toString() {
        return dictionary.toString();
    }
}
