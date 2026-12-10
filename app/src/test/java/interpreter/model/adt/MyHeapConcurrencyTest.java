package interpreter.model.adt;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

import interpreter.model.value.IntValue;

class MyHeapConcurrencyTest {
    @Test
    void concurrentAllocationsReturnDistinctAddresses() throws Exception {
        IHeap heap = new MyHeap();
        List<Future<Integer>> addresses;

        try (var executor = Executors.newFixedThreadPool(8)) {
            addresses = IntStream.range(0, 10_000)
                    .mapToObj(i -> executor.submit(() -> heap.allocate(new IntValue(i))))
                    .toList();
        }

        List<Integer> returnedAddresses = new ArrayList<>();
        for (Future<Integer> address : addresses) {
            returnedAddresses.add(address.get());
        }
        assertEquals(10_000, heap.getContent().size());
        assertEquals(10_000L, returnedAddresses.stream().distinct().count());
    }
}
