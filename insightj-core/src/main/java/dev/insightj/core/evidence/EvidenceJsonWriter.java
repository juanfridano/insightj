package dev.insightj.core.evidence;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class EvidenceJsonWriter {
    private final ObjectMapper objectMapper;

    public EvidenceJsonWriter() {
        this.objectMapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
                .enable(SerializationFeature.INDENT_OUTPUT);
    }

    public void write(EvidenceBatch batch, Path outputFile) throws IOException {
        Files.createDirectories(outputFile.getParent());
        objectMapper.writeValue(outputFile.toFile(), batch);
    }
}
