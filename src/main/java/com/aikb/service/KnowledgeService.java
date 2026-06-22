package com.aikb.service;

import com.aikb.dto.FileInfo;
import com.aikb.repository.KnowledgeFileRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class KnowledgeService {

    private final KnowledgeFileRepository repository;

    public List<FileInfo> getAllFiles() {
        return repository.listFiles();
    }

    public String getFileContent(String fileName) {
        return repository.readFile(fileName);
    }

    public FileInfo createFile(String fileName, String content) {
        return repository.createFile(fileName, content);
    }

    public FileInfo appendContent(String fileName, String content) {
        return repository.appendContent(fileName, content);
    }

    public void deleteFile(String fileName) {
        repository.deleteFile(fileName);
    }
}
