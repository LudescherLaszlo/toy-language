package interpreter.model.stmt;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import interpreter.exceptions.MyException;
import interpreter.model.PrgState;
import interpreter.model.exp.ValueExp;
import interpreter.model.type.IntType;
import interpreter.model.type.RefType;
import interpreter.model.value.BoolValue;
import interpreter.model.value.IntValue;
import interpreter.model.value.StringValue;

class StmtReturnsEmptyOptionalTest {
    @TempDir
    Path dir;

    private PrgState state;

    @AfterEach
    void closeOpenFiles() throws IOException {
        for (var reader : state.getFileTable().toMap().values()) {
            reader.close();
        }
    }

    @Test
    void everyStatementWithoutThreadReturnsEmptyOptional() throws IOException, MyException {
        state = PrgState.of(new NopStmt());
        Path file = dir.resolve("input.txt");
        Files.writeString(file, "42\n");

        new VarDeclStmt("i", new IntType()).execute(state);
        new VarDeclStmt("ref", new RefType(new IntType())).execute(state);

        assertEquals(Optional.empty(), new NopStmt().execute(state));
        assertEquals(Optional.empty(), new PrintStmt(new ValueExp(new IntValue(1))).execute(state));
        assertEquals(Optional.empty(), new AssignStmt("i", new ValueExp(new IntValue(2))).execute(state));
        assertEquals(Optional.empty(), new VarDeclStmt("declared", new IntType()).execute(state));
        assertEquals(Optional.empty(), new IfStmt(new ValueExp(new BoolValue(true)),
                new NopStmt(), new NopStmt()).execute(state));
        assertEquals(Optional.empty(), new CompStmt(new NopStmt(), new NopStmt()).execute(state));
        assertEquals(Optional.empty(), new WhileStmt(new ValueExp(new BoolValue(false)),
                new NopStmt()).execute(state));
        assertEquals(Optional.empty(), new NewStmt("ref", new ValueExp(new IntValue(10))).execute(state));
        assertEquals(Optional.empty(), new WriteHeapStmt("ref", new ValueExp(new IntValue(20))).execute(state));

        var fileName = new StringValue(file.toString());
        var fileNameExp = new ValueExp(fileName);
        assertEquals(Optional.empty(), new OpenRFileStmt(fileNameExp).execute(state));
        assertEquals(Optional.empty(), new ReadFileStmt(fileNameExp, "i").execute(state));
        assertEquals(Optional.empty(), new CloseRFileStmt(fileNameExp).execute(state));
    }
}
