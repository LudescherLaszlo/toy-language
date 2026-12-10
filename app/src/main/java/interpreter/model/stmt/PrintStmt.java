package interpreter.model.stmt;

import java.util.Optional;

import interpreter.exceptions.MyException;
import interpreter.model.PrgState;
import interpreter.model.exp.IExp;
import interpreter.model.value.IValue;

public record PrintStmt(IExp exp) implements IStmt {
    @Override
    public Optional<PrgState> execute(PrgState state) throws MyException {
        var symTable = state.getSymTable();
        var out = state.getOut();
        
        IValue val = exp.eval(symTable, state.getHeap());
        out.add(val);
        
        return Optional.empty();
    }

    @Override
    public String toString() {
        return "print(" + exp.toString() + ")";
    }
}