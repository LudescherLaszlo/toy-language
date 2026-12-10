package interpreter.repository;

import java.util.List;

import interpreter.exceptions.MyException;
import interpreter.model.PrgState;

public interface IRepository {
    List<PrgState> getPrgList();
    void setPrgList(List<PrgState> prgList);
    void logPrgStateExec(PrgState state) throws MyException;
}
