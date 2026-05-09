package dev.insightj.spring.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;

public class InsightJRequestFilter extends OncePerRequestFilter {
    private final EvidenceFlushFilter evidenceFlushFilter;
    public InsightJRequestFilter(EvidenceFlushFilter evidenceFlushFilter) { this.evidenceFlushFilter = evidenceFlushFilter; }
    @Override protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
        InsightJRequestContext.start(request.getMethod(), request.getRequestURI());
        try { filterChain.doFilter(request, response); }
        finally { evidenceFlushFilter.flush(InsightJRequestContext.current()); InsightJRequestContext.clear(); }
    }
}
