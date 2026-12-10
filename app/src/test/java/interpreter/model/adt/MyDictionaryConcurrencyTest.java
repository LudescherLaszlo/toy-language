package interpreter.model.adt;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.concurrent.Executors;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

class MyDictionaryConcurrencyTest {
    @Test
    void concurrentPutsRetainAllEntries() {
        IDictionary<Integer, Integer> dictionary = new MyDictionary<>();

        try (var executor = Executors.newFixedThreadPool(8)) {
            IntStream.range(0, 10_000).forEach(i -> executor.submit(() -> dictionary.put(i, i)));
        }

        assertEquals(10_000, dictionary.toMap().size());
    }
}
