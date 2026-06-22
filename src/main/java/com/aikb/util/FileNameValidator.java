package com.aikb.util;

import com.aikb.exception.InvalidFileNameException;

public final class FileNameValidator {

    private static final String VALID_PATTERN =
            "^[a-zA-Z0-9_\\-]+\\.(txt|pdf)$";

    private FileNameValidator() {}

    /**
     * Ensures the file name is safe
     * (no path traversal, valid characters)
     * and allows .txt and .pdf files.
     */
    public static String normalize(String rawName) {

        if (rawName == null || rawName.isBlank()) {

            throw new InvalidFileNameException(
                    "File name must not be blank"
            );
        }

        String name = rawName.trim();

        if (name.contains("/")
                || name.contains("\\")
                || name.contains("..")) {

            throw new InvalidFileNameException(
                    "File name contains illegal characters"
            );
        }

        // validate filename
        if (!name.matches(VALID_PATTERN)) {

            throw new InvalidFileNameException(
                    "File name must only contain letters, digits, '_' and '-' with .txt or .pdf extension"
            );
        }

        return name;
    }
}