package com.aikb.exception;

public class KnowledgeFileAlreadyExistsException extends RuntimeException {
    public KnowledgeFileAlreadyExistsException(String message) {
        super(message);
    }
}
