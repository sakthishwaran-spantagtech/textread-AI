package com.aikb.controller;

import com.aikb.dto.ApiResponse;
import com.aikb.dto.AppendContentRequest;
import com.aikb.dto.CreateFileRequest;
import com.aikb.dto.FileInfo;
import com.aikb.repository.KnowledgeFileRepository;
import com.aikb.service.KnowledgeService;
import com.aikb.service.PdfService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/**
 * REST controller for knowledge base file operations.
 *
 * Supports uploading any text-based file format automatically:
 * TXT, MD, JSON, CSV, XML, YAML, LOG, etc.
 * PDF files are extracted and stored as text.
 */
@Slf4j
@RestController
@RequestMapping("/api/files")
@RequiredArgsConstructor
public class FileController {

    private final KnowledgeService knowledgeService;
    private final PdfService pdfService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<FileInfo>>> listFiles() {
        log.info("GET /api/files");
        return ResponseEntity.ok(ApiResponse.success(knowledgeService.getAllFiles()));
    }

    @GetMapping("/{fileName}")
    public ResponseEntity<ApiResponse<Map<String, String>>> readFile(
            @PathVariable String fileName) {
        log.info("GET /api/files/{}", fileName);
        String content = knowledgeService.getFileContent(fileName);
        return ResponseEntity.ok(ApiResponse.success(
                Map.of("fileName", fileName, "content", content)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<FileInfo>> createFile(
            @Valid @RequestBody CreateFileRequest request) {
        log.info("POST /api/files - name={}", request.getFileName());
        FileInfo info = knowledgeService.createFile(request.getFileName(), request.getContent());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("File created successfully", info));
    }

    @PutMapping("/{fileName}/append")
    public ResponseEntity<ApiResponse<FileInfo>> appendContent(
            @PathVariable String fileName,
            @Valid @RequestBody AppendContentRequest request) {
        log.info("PUT /api/files/{}/append", fileName);
        FileInfo info = knowledgeService.appendContent(fileName, request.getContent());
        return ResponseEntity.ok(ApiResponse.success("Content appended", info));
    }

    @DeleteMapping("/{fileName}")
    public ResponseEntity<ApiResponse<Void>> deleteFile(@PathVariable String fileName) {
        log.info("DELETE /api/files/{}", fileName);
        knowledgeService.deleteFile(fileName);
        return ResponseEntity.ok(ApiResponse.success("File deleted", null));
    }

    /**
     * Upload any file to the knowledge base.
     *
     * - PDF files: text is extracted via PDFBox and saved as .txt
     * - All other text-based formats (TXT, MD, JSON, CSV, XML, YAML, LOG, etc.):
     *   read directly as UTF-8 text and stored with their original extension.
     *
     * New file formats are automatically supported without code changes.
     */
    @PostMapping("/upload")
    public ResponseEntity<ApiResponse<FileInfo>> uploadFile(
            @RequestParam("file") MultipartFile file) {
        String originalName = file.getOriginalFilename();
        if (originalName == null || originalName.isBlank()) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("File name is required"));
        }

        log.info("POST /api/files/upload - filename={}, size={}", originalName, file.getSize());

        try {
            String lowerName = originalName.toLowerCase();

            if (lowerName.endsWith(".pdf")) {
                // PDF: extract text and save as .txt
                String extractedText = pdfService.extractText(file);
                String saveName = originalName.replaceAll("(?i)\\.pdf$", ".txt");
                FileInfo info = knowledgeService.createFile(saveName, extractedText);
                log.info("PDF uploaded and extracted: {} → {}", originalName, saveName);
                return ResponseEntity.status(HttpStatus.CREATED)
                        .body(ApiResponse.success("PDF uploaded and text extracted successfully", info));

            } else if (KnowledgeFileRepository.isSupportedExtension(originalName)) {
                // All supported text formats: read directly as UTF-8
                String content = new String(file.getBytes(), StandardCharsets.UTF_8);
                FileInfo info = knowledgeService.createFile(originalName, content);
                log.info("Text file uploaded: {}", originalName);
                return ResponseEntity.status(HttpStatus.CREATED)
                        .body(ApiResponse.success("File uploaded successfully", info));

            } else {
                // Unknown extension: attempt to read as text anyway
                log.warn("Unrecognised extension for '{}', attempting text read", originalName);
                try {
                    String content = new String(file.getBytes(), StandardCharsets.UTF_8);
                    FileInfo info = knowledgeService.createFile(originalName, content);
                    return ResponseEntity.status(HttpStatus.CREATED)
                            .body(ApiResponse.success("File uploaded as text", info));
                } catch (Exception ex) {
                    return ResponseEntity.badRequest()
                            .body(ApiResponse.error(
                                    "Unsupported file format: " + originalName +
                                    ". Supported formats: TXT, MD, JSON, CSV, XML, YAML, LOG, PDF"));
                }
            }

        } catch (Exception e) {
            log.error("Failed to upload file: {}", originalName, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.error("Upload failed: " + e.getMessage()));
        }
    }

    /**
     * Legacy PDF-only upload endpoint (kept for backward compatibility).
     * @deprecated Use /upload instead which handles all file types.
     */
    @Deprecated
    @PostMapping("/upload-pdf")
    public ResponseEntity<?> uploadPdf(@RequestParam("file") MultipartFile file) throws Exception {
        log.info("POST /api/files/upload-pdf (legacy) - filename={}", file.getOriginalFilename());
        String extractedText = pdfService.extractText(file);
        String saveName = file.getOriginalFilename() != null
                ? file.getOriginalFilename().replaceAll("(?i)\\.pdf$", ".txt")
                : "uploaded.txt";
        knowledgeService.createFile(saveName, extractedText);
        return ResponseEntity.ok(ApiResponse.success("PDF uploaded successfully", null));
    }
}
