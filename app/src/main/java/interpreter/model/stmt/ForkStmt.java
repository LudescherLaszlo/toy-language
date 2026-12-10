package interpreter.model.stmt;

import java.util.Optional;

import interpreter.model.PrgState;
import interpreter.model.adt.MyStack;

public record ForkStmt(IStmt stmt) implements IStmt { // S14
    @Override
    public Optional<PrgState> execute(PrgState state) {
        PrgState child = new PrgState(new MyStack<>(), state.getSymTable().copy(), state.getOut(),
                state.getFileTable(), state.getHeap(), stmt);
        return Optional.of(child);
    }

    @Override
    public String toString() {
        return "fork(" + stmt + ")";
    }
}
