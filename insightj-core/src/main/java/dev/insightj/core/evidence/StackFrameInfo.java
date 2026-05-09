package dev.insightj.core.evidence;

public record StackFrameInfo(
        String className,
        String methodName,
        String fileName,
        int lineNumber,
        boolean userCode
) {}
