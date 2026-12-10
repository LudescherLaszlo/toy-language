package interpreter.repository;

import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;
import interpreter.exceptions.MyException;
import interpreter.exceptions.RepositoryException;
import interpreter.model.PrgState;

public class Repository implements IRepository {
    private List<PrgState> programStates;
    private final String logFilePath;

    public Repository(PrgState initialState, String logFilePath) {
        this.programStates = new ArrayList<>(List.of(initialState));
        this.logFilePath = logFilePath;
    }

    @Override
    public List<PrgState> getPrgList() {
        return new ArrayList<>(programStates);
    }

    @Override
    public void setPrgList(List<PrgState> prgList) {
        programStates = new ArrayList<>(prgList);
    }

    @Override
    public void logPrgStateExec(PrgState state) throws MyException {
        try (PrintWriter logFile = new PrintWriter(new BufferedWriter(new FileWriter(logFilePath, true)))) {
            logFile.println(state.toLogString());
        } catch (IOException e) {
            throw new RepositoryException("cannot write the log file " + logFilePath + ": " + e.getMessage());
        }
    }
}
