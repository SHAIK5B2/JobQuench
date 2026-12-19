package com.jobquench.service;

import com.jobquench.dto.ResumeAnalysisDtos.AnalyzeRequest;
import com.jobquench.dto.ResumeAnalysisDtos.ResumeAnalysis;
import com.jobquench.entity.*;
import com.jobquench.entity.enums.JobStatus;
import com.jobquench.exception.BadRequestException;
import com.lowagie.text.Document;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfWriter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.ByteArrayResource;

import com.jobquench.repository.JobRepository;
import com.jobquench.repository.ResumeRepository;
import com.jobquench.repository.SkillRepository;

import java.io.ByteArrayOutputStream;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.lenient;

@ExtendWith(MockitoExtension.class)
class ResumeAnalyzerServiceTest {
    @Mock ResumeRepository resumes;
    @Mock JobRepository jobs;
    @Mock SkillRepository skills;
    @Mock AccessService access;
    @Mock FileStorageService storage;
    @Mock AiAssistantService ai;
    ResumeAnalyzerService service;
    Resume resume;

    private static byte[] pdf(String... lines) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document doc = new Document();
        PdfWriter.getInstance(doc, out);
        doc.open();
        for (String l : lines) doc.add(new Paragraph(l));
        doc.close();
        return out.toByteArray();
    }

    private Skill skill(String name) {
        Skill s = new Skill();
        s.setName(name);
        return s;
    }

    @BeforeEach
    void setUp() {
        service = new ResumeAnalyzerService(resumes, jobs, skills, access, storage, ai);
        resume = new Resume();
        resume.setId(5L);
        resume.setOriginalName("cv.pdf");
        resume.setStoredName("resumes/1/cv.pdf");
        resume.setStudent(new StudentProfile());
        lenient().when(resumes.findById(5L)).thenReturn(Optional.of(resume));
        lenient().when(access.isStudent()).thenReturn(true);
        lenient().when(skills.findAll()).thenReturn(List.of(skill("Java"), skill("Spring Boot"), skill("MySQL"), skill("React"), skill("Python"), skill("C")));
        lenient().when(ai.isEnabled()).thenReturn(false);
    }

    private String[] goodResume() {
        return new String[]{"Asha Kumar", "asha@example.com | +91 98765 43210 | linkedin.com/in/asha | github.com/asha",
                "Summary", "Final year computer science student who enjoys building reliable web applications.",
                "Education", "B.E. Computer Science, 2022 - 2026, CGPA 8.7",
                "Experience", "- Built a REST API with Spring Boot and MySQL serving 500+ users",
                "- Improved query performance by 40% by adding indexes",
                "- Designed a React dashboard used by 120 students",
                "- Implemented JWT authentication and role based access",
                "- Automated deployments and reduced release time by 60%",
                "Projects", "- Developed a placement portal using Java, Spring Boot, React and MySQL",
                "- Created a Python script that analysed 10000 records",
                "- Led a team of 4 and delivered the project in 6 weeks",
                "- Optimized image loading, cutting data use by 30%",
                "Skills", "Java, Spring Boot, MySQL, React, Python",
                "Certifications", "- Completed an Oracle Java certification"};
    }

    @Test
    void wellStructuredResumeScoresHighAndFindsEverything() throws Exception {
        lenient().when(storage.load("resumes/1/cv.pdf")).thenReturn(new ByteArrayResource(pdf(goodResume())));
        ResumeAnalysis a = service.analyze(5L, null);
        assertTrue(a.overallScore() >= 60, "score was " + a.overallScore());
        assertTrue(a.sectionsMissing().isEmpty(), a.sectionsMissing().toString());
        assertTrue(a.detectedSkills().containsAll(List.of("Java", "MySQL", "React", "Spring Boot", "Python")));
        assertFalse(a.detectedSkills().contains("C"), "single letter skills must not match inside words");
        assertNull(a.aiFeedback());
        assertTrue(a.method().contains("not machine learning"));
    }

    @Test
    void missingSectionsAndContactDetailsProduceSuggestions() throws Exception {
        String filler = "I am a hardworking student who likes learning new things and working with other people in a team every day. ".repeat(4);
        lenient().when(storage.load("resumes/1/cv.pdf")).thenReturn(new ByteArrayResource(pdf("Some Name", filler)));
        ResumeAnalysis a = service.analyze(5L, null);
        assertTrue(a.overallScore() < 40, "score was " + a.overallScore());
        assertTrue(a.suggestions().stream().anyMatch(s -> s.contains("e-mail")));
        assertFalse(a.sectionsMissing().isEmpty());
    }

    @Test
    void yearRangesAreNotMistakenForPhoneNumbers() throws Exception {
        String filler = "Worked on several coursework assignments about databases and operating systems with classmates over many semesters. ".repeat(3);
        lenient().when(storage.load("resumes/1/cv.pdf")).thenReturn(new ByteArrayResource(pdf("Name", "Education 2021 - 2025 2022 2026", filler)));
        ResumeAnalysis a = service.analyze(5L, null);
        assertTrue(a.suggestions().stream().anyMatch(s -> s.contains("phone number")));
    }

    @Test
    void jobMatchListsMatchedAndMissingSkills() throws Exception {
        lenient().when(storage.load("resumes/1/cv.pdf")).thenReturn(new ByteArrayResource(pdf(goodResume())));
        Job job = new Job();
        job.setId(9L);
        job.setTitle("Backend Developer");
        job.setStatus(JobStatus.OPEN);
        job.setRequiredSkills(Set.of(skill("Java"), skill("Kubernetes")));
        lenient().when(jobs.findById(9L)).thenReturn(Optional.of(job));
        ResumeAnalysis a = service.analyze(5L, new AnalyzeRequest(9L, false));
        assertEquals(50, a.jobMatch().percent());
        assertEquals(List.of("Java"), a.jobMatch().matchedSkills());
        assertEquals(List.of("Kubernetes"), a.jobMatch().missingSkills());
    }

    @Test
    void unreadablePdfIsRejectedWithAHelpfulMessage() {
        lenient().when(storage.load("resumes/1/cv.pdf")).thenReturn(new ByteArrayResource("not a pdf".getBytes()));
        assertThrows(BadRequestException.class, () -> service.analyze(5L, null));
    }
}
