package interpreter.model.stmt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import interpreter.exceptions.MyException;
import interpreter.model.PrgState;
import interpreter.model.type.IntType;
import interpreter.model.type.RefType;
import interpreter.model.value.IntValue;
import interpreter.model.exp.ValueExp;
import interpreter.model.exp.VarExp;

class ForkStmtTest {
    private PrgState state;

    @BeforeEach
    void setUp() {
        state = PrgState.of(new NopStmt());
    }

    @Test
    void executeCreatesChildWithUniqueIdAndForkedStatementOnItsStack() {
        IStmt forked = new AssignStmt("v", new ValueExp(new IntValue(32)));

        PrgState child = new ForkStmt(forked).execute(state).orElseThrow();

        assertNotEquals(state.getId(), child.getId());
        assertEquals(java.util.List.of(forked), child.getExeStack().toList());
    }

    @Test
    void childSharesHeapOutputAndFileTableButCopiesSymbolTable() throws MyException {
        new VarDeclStmt("v", new IntType()).execute(state);

        PrgState child = new ForkStmt(new NopStmt()).execute(state).orElseThrow();

        assertSame(state.getHeap(), child.getHeap());
        assertSame(state.getOut(), child.getOut());
        assertSame(state.getFileTable(), child.getFileTable());
        assertNotSame(state.getSymTable(), child.getSymTable());
        assertEquals(state.getSymTable().toMap(), child.getSymTable().toMap());
    }

    @Test
    void symbolTableChangesRemainLocalToEachState() throws MyException {
        new VarDeclStmt("v", new IntType()).execute(state);
        PrgState child = new ForkStmt(new AssignStmt("v", new ValueExp(new IntValue(32))))
                .execute(state).orElseThrow();

        child.oneStep();

        assertEquals(new IntValue(32), child.getSymTable().lookup("v"));
        assertEquals(new IntValue(0), state.getSymTable().lookup("v"));

        new AssignStmt("v", new ValueExp(new IntValue(64))).execute(state);

        assertEquals(new IntValue(64), state.getSymTable().lookup("v"));
        assertEquals(new IntValue(32), child.getSymTable().lookup("v"));
    }

    @Test
    void childSharesHeapAndOutputChangesWithParent() throws MyException {
        new VarDeclStmt("v", new RefType(new IntType())).execute(state);
        PrgState child = new ForkStmt(new NewStmt("v", new ValueExp(new IntValue(42))))
                .execute(state).orElseThrow();

        child.oneStep();

        assertEquals(new IntValue(42), state.getHeap().get(1));

        PrgState printingChild = new ForkStmt(new PrintStmt(new ValueExp(new IntValue(7))))
                .execute(state).orElseThrow();
        printingChild.oneStep();

        assertEquals(java.util.List.of(new IntValue(7)), state.getOut().toList());
    }

    @Test
    void nestedForkCreatesThirdDistinctStateId() throws MyException {
        PrgState child = new ForkStmt(new ForkStmt(new NopStmt())).execute(state).orElseThrow();

        PrgState grandchild = child.oneStep().orElseThrow();

        assertNotEquals(state.getId(), child.getId());
        assertNotEquals(state.getId(), grandchild.getId());
        assertNotEquals(child.getId(), grandchild.getId());
    }

    @Test
    void executeDoesNotChangeParentStackOrSymbolTable() throws MyException {
        new VarDeclStmt("v", new IntType()).execute(state);
        var originalStack = state.getExeStack().toList();
        var originalSymTable = state.getSymTable().toMap();

        new ForkStmt(new AssignStmt("v", new ValueExp(new IntValue(32)))).execute(state);

        assertEquals(originalStack, state.getExeStack().toList());
        assertEquals(originalSymTable, state.getSymTable().toMap());
    }

    @Test
    void hasExpectedStringForm() {
        IStmt stmt = new CompStmt(new AssignStmt("v", new ValueExp(new IntValue(32))),
                new PrintStmt(new VarExp("v")));

        assertEquals("fork((v = 32; print(v)))", new ForkStmt(stmt).toString());
    }
}
