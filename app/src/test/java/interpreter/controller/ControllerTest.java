package interpreter.controller;

import static org.junit.jupiter.api.Assertions.*;
import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import interpreter.exceptions.ADTException;
import interpreter.exceptions.ExpressionException;
import interpreter.exceptions.MyException;
import interpreter.exceptions.StatementException;
import interpreter.model.PrgState;
import interpreter.model.exp.ArithExp;
import interpreter.model.exp.ArithOp;
import interpreter.model.exp.ReadHeapExp;
import interpreter.model.exp.RelOp;
import interpreter.model.exp.RelationalExp;
import interpreter.model.exp.ValueExp;
import interpreter.model.exp.VarExp;
import interpreter.model.stmt.AssignStmt;
import interpreter.model.stmt.CompStmt;
import interpreter.model.stmt.ForkStmt;
import interpreter.model.stmt.IStmt;
import interpreter.model.stmt.NewStmt;
import interpreter.model.stmt.NopStmt;
import interpreter.model.stmt.OpenRFileStmt;
import interpreter.model.stmt.PrintStmt;
import interpreter.model.stmt.VarDeclStmt;
import interpreter.model.stmt.WhileStmt;
import interpreter.model.type.IntType;
import interpreter.model.type.RefType;
import interpreter.model.value.IntValue;
import interpreter.model.value.RefValue;
import interpreter.model.value.StringValue;
import interpreter.repository.Repository;
import interpreter.view.Examples;

class ControllerTest {
    @TempDir
    Path dir;

    private PrgState state;

    private PrgState run(IStmt program) throws Exception {
        state = PrgState.of(program);
        new Controller(new Repository(state, dir.resolve("log.txt").toString()), false).allStep();
        return state;
    }

    @AfterEach
    void closeOpenFiles() throws IOException {
        if (state != null) {
            for (BufferedReader reader : state.getFileTable().toMap().values()) {
                reader.close();
            }
        }
    }

    @Test
    void example1PrintsTwo() throws Exception {
        PrgState state = run(Examples.EX1);
        assertTrue(state.getExeStack().isEmpty());
        
        // Controller test: complete execution gives the expected Out
        assertEquals(new IntValue(2), state.getOut().get(0));
    }

    @Test
    void example2PrintsEighteen() throws Exception {
        PrgState state = run(Examples.EX2);
        assertTrue(state.getExeStack().isEmpty());
        
        // Controller test: complete execution gives the expected Out
        assertEquals(new IntValue(18), state.getOut().get(0)); 
    }

    @Test
    void example3PrintsTwo() throws Exception {
        PrgState state = run(Examples.EX3);
        assertTrue(state.getExeStack().isEmpty());
        
        // Controller test: complete execution gives the expected Out
        assertEquals(new IntValue(2), state.getOut().get(0));
    }

    @Test
    void allStepLogsEveryStateInSectionOrder() throws Exception {
        PrgState state = run(Examples.EX1);
        String log = Files.readString(dir.resolve("log.txt")).replace("\r\n", "\n");
        String[] entries = log.split("(?<=\\n)(?=Id: )");

        assertEquals(10, entries.length);
        assertEquals(10, log.split("ExeStack:", -1).length - 1);
        for (String entry : entries) {
            assertTrue(entry.indexOf("ExeStack:") < entry.indexOf("SymTable:"));
            assertTrue(entry.indexOf("SymTable:") < entry.indexOf("Out:"));
            assertTrue(entry.indexOf("Out:") < entry.indexOf("FileTable:"));
        }
        assertTrue(state.getExeStack().isEmpty());
    }

    @Test
    void oneStepOnEmptyStackThrowsException() throws ADTException {
        PrgState state = PrgState.of(Examples.EX1);
        
        // Manually empty the stack to trigger the exception
        state.getExeStack().pop();
        
        assertThrows(StatementException.class, state::oneStep);
    }

    @Test
    void fileExamplePrintsTwoLinesAndClosesFile() throws Exception {
        Path input = dir.resolve("numbers.txt");
        Files.writeString(input, "15\n50\n");

        PrgState state = run(Examples.fileExample(input.toString()));

        assertEquals(List.of(new IntValue(15), new IntValue(50)), state.getOut().toList());
        assertTrue(state.getFileTable().toMap().isEmpty());
    }

    @Test
    void fileExamplePrintsZeroTwiceForEmptyFileAndClosesFile() throws Exception {
        Path input = dir.resolve("empty.txt");
        Files.createFile(input);

        PrgState state = run(Examples.fileExample(input.toString()));

        assertEquals(List.of(new IntValue(0), new IntValue(0)), state.getOut().toList());
        assertTrue(state.getFileTable().toMap().isEmpty());
    }

    @Test
    void example5PrintsFive() throws Exception {
        PrgState state = run(Examples.EX5);

        assertEquals(List.of(new IntValue(5)), state.getOut().toList());
    }

    @Test
    void example6AllocatesNestedReferences() throws Exception {
        PrgState state = run(Examples.EX6);

        assertEquals(List.of(
                new RefValue(1, new IntType()),
                new RefValue(2, new RefType(new IntType()))), state.getOut().toList());
        assertEquals(Map.of(
                1, new IntValue(20),
                2, new RefValue(1, new IntType())), state.getHeap().getContent());
        assertEquals(Map.of(
                "v", new RefValue(1, new IntType()),
                "a", new RefValue(2, new RefType(new IntType()))), state.getSymTable().toMap());
    }

    @Test
    void example7ReadsNestedReferences() throws Exception {
        PrgState state = run(Examples.EX7);

        assertEquals(List.of(new IntValue(20), new IntValue(25)), state.getOut().toList());
        assertEquals(Map.of(
                1, new IntValue(20),
                2, new RefValue(1, new IntType())), state.getHeap().getContent());
        assertEquals(Map.of(
                "v", new RefValue(1, new IntType()),
                "a", new RefValue(2, new RefType(new IntType()))), state.getSymTable().toMap());
    }

    @Test
    void example8WritesHeapValue() throws Exception {
        PrgState state = run(Examples.EX8);

        assertEquals(List.of(new IntValue(20), new IntValue(35)), state.getOut().toList());
        assertEquals(Map.of(1, new IntValue(30)), state.getHeap().getContent());
        assertEquals(new RefValue(1, new IntType()), state.getSymTable().lookup("v"));
    }

    @Test
    void example9KeepsNestedReferenceTargetInLastLoggedState() throws Exception {
        PrgState state = run(Examples.EX9);

        assertEquals(List.of(new IntValue(20)), state.getOut().toList());
        String log = Files.readString(dir.resolve("log.txt")).replace("\r\n", "\n");
        String[] entries = log.split("(?<=\\n)(?=Id: )");
        String lastState = entries[entries.length - 1];
        assertTrue(lastState.contains("Heap:"));
        assertTrue(lastState.contains("1 --> 20"));
    }

    @Test
    void example10CountsDownThroughWhile() throws Exception {
        PrgState state = run(Examples.EX10);

        assertEquals(List.of(
                new IntValue(4), new IntValue(3), new IntValue(2),
                new IntValue(1), new IntValue(0)), state.getOut().toList());
    }

    @Test
    void example12CollectsUnreachableHeapLocation() throws Exception {
        PrgState state = run(Examples.EX12);

        assertEquals(List.of(new IntValue(30)), state.getOut().toList());
        assertEquals(Map.of(2, new IntValue(30)), state.getHeap().getContent());

        String log = Files.readString(dir.resolve("log.txt")).replace("\r\n", "\n");
        assertTrue(log.contains("1 --> 20\n2 --> 30\n"));
        String[] entries = log.split("(?<=\\n)(?=Id: )");
        String lastState = entries[entries.length - 1];
        assertTrue(lastState.contains("Heap:\n2 --> 30\n"));
        assertFalse(lastState.contains("1 --> 20"));
    }

    @Test
    void example11ForksWithIndependentSymbolTablesAndSharedHeap() throws Exception {
        state = PrgState.of(Examples.EX11);
        Repository repository = new Repository(state, dir.resolve("fork-example-log.txt").toString());

        new Controller(repository, false).allStep();

        assertEquals(List.of(10, 30, 30, 32), state.getOut().toList().stream()
                .map(value -> ((IntValue) value).val())
                .sorted()
                .toList());
        assertEquals(Map.of(1, new IntValue(30)), state.getHeap().getContent());
        assertEquals(new IntValue(10), state.getSymTable().lookup("v"));
        assertEquals(new RefValue(1, new IntType()), state.getSymTable().lookup("a"));

        PrgState child = repository.getPrgList().stream()
                .filter(prg -> prg.getId() != state.getId())
                .findFirst()
                .orElseThrow();
        assertEquals(new IntValue(32), child.getSymTable().lookup("v"));
        assertEquals(new RefValue(1, new IntType()), child.getSymTable().lookup("a"));

        String log = Files.readString(dir.resolve("fork-example-log.txt")).replace("\r\n", "\n");
        List<String> ids = log.lines()
                .filter(line -> line.startsWith("Id: "))
                .map(line -> line.substring("Id: ".length()))
                .distinct()
                .toList();
        assertEquals(2, ids.size());
        String[] entries = log.split("(?m)(?=^Id: )");
        assertTrue(entries.length > 0);
        for (String entry : entries) {
            assertTrue(entry.startsWith("Id: "));
        }
    }

    @Test
    void whileRunsThroughControllerAndRepository() throws Exception {
        PrgState state = run(countdownProgram(3));

        assertTrue(state.getExeStack().isEmpty());
        assertEquals(List.of(new IntValue(3), new IntValue(2), new IntValue(1)), state.getOut().toList());
        assertEquals(new IntValue(0), state.getSymTable().lookup("v"));
        assertFalse(Files.readString(dir.resolve("log.txt")).isEmpty());
    }

    @Test
    void whileRunsExactlyOnceWhenInitiallyOne() throws Exception {
        PrgState state = run(countdownProgram(1));

        assertEquals(List.of(new IntValue(1)), state.getOut().toList());
        assertEquals(new IntValue(0), state.getSymTable().lookup("v"));
    }

    @Test
    void safeGarbageCollectionPreservesNestedReferences() throws Exception {
        PrgState state = run(nestedReferenceProgram());

        assertEquals(List.of(new IntValue(20)), state.getOut().toList());
    }

    @Test
    void unsafeGarbageCollectionDropsNestedReferenceTarget() throws MyException {
        PrgState state = PrgState.of(nestedReferenceProgram());

        for (int step = 0; step < 10; step++) {
            state.oneStep();
            state.getHeap().setContent(GarbageCollector.unsafeGarbageCollector(
                    GarbageCollector.getAddrFromSymTable(state.getSymTable().toMap().values()),
                    state.getHeap().getContent()));
        }

        ExpressionException exception = assertThrows(ExpressionException.class,
                state::oneStep);
        assertEquals("rH: address 1 is not in the heap", exception.getMessage());
    }

    @Test
    void openingMissingFileThrowsStatementException() throws Exception {
        IStmt program = new OpenRFileStmt(
                new ValueExp(new StringValue(dir.resolve("missing.txt").toString())));

        assertThrows(StatementException.class, () -> run(program));
    }

    @Test
    void removeCompletedPrgKeepsActiveStatesAndReturnsMutableCopy() throws ADTException {
        PrgState active = PrgState.of(new NopStmt());
        PrgState completed = PrgState.of(new NopStmt());
        completed.getExeStack().pop();
        List<PrgState> input = List.of(active, completed);

        List<PrgState> remaining = new Controller(
                new Repository(active, dir.resolve("log.txt").toString()), false)
                .removeCompletedPrg(input);

        assertEquals(List.of(active), remaining);
        remaining.add(completed);
        assertEquals(List.of(active, completed), input);
        assertEquals(2, remaining.size());
    }

    @Test
    void forkRunsBothThreadsAndKeepsTheirSymbolTablesSeparate() throws Exception {
        IStmt child = new CompStmt(
                new AssignStmt("v", new ValueExp(new IntValue(2))),
                new PrintStmt(new VarExp("v")));
        IStmt program = new CompStmt(
                new VarDeclStmt("v", new IntType()),
                new CompStmt(
                        new AssignStmt("v", new ValueExp(new IntValue(1))),
                        new CompStmt(new ForkStmt(child), new PrintStmt(new VarExp("v")))));
        state = PrgState.of(program);
        Repository repository = new Repository(state, dir.resolve("fork-log.txt").toString());

        new Controller(repository, false).allStep();

        assertEquals(List.of("1", "2"), state.getOut().toList().stream()
                .map(Object::toString).sorted().toList());
        assertEquals(new IntValue(1), state.getSymTable().lookup("v"));
        PrgState childState = repository.getPrgList().stream()
                .filter(prg -> prg.getId() != state.getId())
                .findFirst().orElseThrow();
        assertEquals(new IntValue(2), childState.getSymTable().lookup("v"));
    }

    @Test
    void workerStatementExceptionIsReportedWithoutWrapping() throws Exception {
        IStmt program = new ForkStmt(
                new AssignStmt("v", new ValueExp(new IntValue(1))));
        state = PrgState.of(program);
        Controller controller = new Controller(
                new Repository(state, dir.resolve("worker-error-log.txt").toString()), false);

        assertThrows(StatementException.class, controller::allStep);
    }

    @Test
    void garbageCollectionUsesRootsFromAllThreads() throws Exception {
        IStmt child = new CompStmt(new NopStmt(),
                new CompStmt(new NopStmt(),
                        new PrintStmt(new ReadHeapExp(new VarExp("v")))));
        IStmt program = new CompStmt(
                new VarDeclStmt("v", new RefType(new IntType())),
                new CompStmt(
                        new NewStmt("v", new ValueExp(new IntValue(20))),
                        new CompStmt(new ForkStmt(child),
                                new NewStmt("v", new ValueExp(new IntValue(30))))));
        PrgState result = run(program);

        assertEquals(List.of(new IntValue(20)), result.getOut().toList());
    }

    @Test
    void forkExecutionLogContainsEachThreadId() throws Exception {
        IStmt program = new CompStmt(
                new ForkStmt(new NopStmt()),
                new NopStmt());
        run(program);

        String log = Files.readString(dir.resolve("log.txt"));
        long distinctIds = log.lines()
                .filter(line -> line.startsWith("Id: "))
                .map(line -> line.substring("Id: ".length()))
                .distinct()
                .count();
        assertTrue(distinctIds >= 2);
    }

    private IStmt countdownProgram(int start) {
        IStmt body = new CompStmt(
                new PrintStmt(new VarExp("v")),
                new AssignStmt("v",
                        new ArithExp(ArithOp.SUB, new VarExp("v"), new ValueExp(new IntValue(1)))));
        IStmt loop = new WhileStmt(
                new RelationalExp(RelOp.GT, new VarExp("v"), new ValueExp(new IntValue(0))),
                body);
        return new CompStmt(
                new VarDeclStmt("v", new IntType()),
                new CompStmt(
                        new AssignStmt("v", new ValueExp(new IntValue(start))),
                        loop));
    }

    private IStmt nestedReferenceProgram() {
        return new CompStmt(
                new VarDeclStmt("v", new RefType(new IntType())),
                new CompStmt(
                        new NewStmt("v", new ValueExp(new IntValue(20))),
                        new CompStmt(
                                new VarDeclStmt("a", new RefType(new RefType(new IntType()))),
                                new CompStmt(
                                        new NewStmt("a", new VarExp("v")),
                                        new CompStmt(
                                                new NewStmt("v",
                                                        new ValueExp(new IntValue(30))),
                                                new PrintStmt(new ReadHeapExp(new ReadHeapExp(new VarExp("a")))))))));
    }
}
