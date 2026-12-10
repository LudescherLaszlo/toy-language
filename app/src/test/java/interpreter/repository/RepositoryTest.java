package interpreter.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import interpreter.exceptions.RepositoryException;
import interpreter.model.PrgState;
import interpreter.view.Examples;

class RepositoryTest {
    @TempDir
    Path tempDir;

    @Test
    void startsWithInitialStateAndReturnsCopyOfProgramList() {
        PrgState initialState = PrgState.of(Examples.EX1);
        Repository repository = new Repository(initialState, tempDir.resolve("log.txt").toString());

        assertEquals(1, repository.getPrgList().size());
        assertSame(initialState, repository.getPrgList().getFirst());

        repository.getPrgList().add(PrgState.of(Examples.EX2));

        assertEquals(List.of(initialState), repository.getPrgList());
    }

    @Test
    void setPrgListReplacesTheListAndStoresACopy() {
        PrgState initialState = PrgState.of(Examples.EX1);
        PrgState replacement = PrgState.of(Examples.EX2);
        Repository repository = new Repository(initialState, tempDir.resolve("log.txt").toString());
        List<PrgState> newStates = new ArrayList<>(List.of(replacement));

        repository.setPrgList(newStates);
        newStates.add(PrgState.of(Examples.EX3));

        assertEquals(List.of(replacement), repository.getPrgList());
        assertFalse(repository.getPrgList().contains(initialState));
    }

    @Test
    void loggingAppendsProgramStates() throws Exception {
        Path logFile = tempDir.resolve("log.txt");
        PrgState state = PrgState.of(Examples.EX1);
        Repository repository = new Repository(state, logFile.toString());

        repository.logPrgStateExec(state);
        repository.logPrgStateExec(state);

        String log = Files.readString(logFile);
        assertEquals(2, log.split("ExeStack:", -1).length - 1);
        assertEquals(2, log.split("Id: " + state.getId(), -1).length - 1);
        assertTrue(log.startsWith("Id: " + state.getId()));
    }

    @Test
    void loggingToDirectoryThrowsRepositoryException() {
        Repository repository = new Repository(PrgState.of(Examples.EX1), tempDir.toString());

        assertThrows(RepositoryException.class,
                () -> repository.logPrgStateExec(repository.getPrgList().getFirst()));
    }
}
