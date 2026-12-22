package com.cgvsu.objreader;

public class ObjReaderException extends RuntimeException {
    public ObjReaderException(String message, int line) {
        super("Строка " + line + ". " + message);
    }
}
