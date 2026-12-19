package com.jobquench.dto;

import java.util.List;

public final class ResumeAnalysisDtos {
    private ResumeAnalysisDtos() { }

    public record AnalyzeRequest(Long jobId, Boolean includeAiFeedback) { }

    public record Check(String name, int score, int max, String detail) { }

    public record JobMatch(Long jobId, String jobTitle, int percent, List<String> matchedSkills, List<String> missingSkills) { }

    public record ResumeAnalysis(Long resumeId, String fileName, int pages, int wordCount, int overallScore, String rating,
                                 List<Check> checks, List<String> sectionsFound, List<String> sectionsMissing,
                                 List<String> detectedSkills, List<String> suggestions, JobMatch jobMatch,
                                 String aiFeedback, boolean aiAvailable, String aiNote, String method) { }
}
