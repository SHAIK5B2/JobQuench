package com.jobquench.service;

import com.jobquench.dto.ResumeAnalysisDtos.*;
import com.jobquench.entity.Job;
import com.jobquench.entity.Resume;
import com.jobquench.entity.Skill;
import com.jobquench.entity.StudentProfile;
import com.jobquench.entity.enums.JobStatus;
import com.jobquench.exception.AiUnavailableException;
import com.jobquench.exception.BadRequestException;
import com.jobquench.exception.ForbiddenException;
import com.jobquench.exception.ResourceNotFoundException;
import com.jobquench.repository.JobRepository;
import com.jobquench.repository.ResumeRepository;
import com.jobquench.repository.SkillRepository;
import lombok.RequiredArgsConstructor;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.io.InputStream;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ResumeAnalyzerService {
    private static final Pattern EMAIL = Pattern.compile("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}");
    private static final Pattern PHONE = Pattern.compile("(?<!\\d)(?:\\+?\\d{1,3}[\\s-]?)?(?:\\(?\\d{3,5}\\)?[\\s-]?)?\\d{3,5}[\\s-]?\\d{4,5}(?!\\d)");
    private static final Pattern LINKEDIN = Pattern.compile("linkedin\\.com/", Pattern.CASE_INSENSITIVE);
    private static final Pattern GITHUB = Pattern.compile("github\\.com/", Pattern.CASE_INSENSITIVE);
    private static final Pattern NUMBER_RESULT = Pattern.compile("(\\d+(?:\\.\\d+)?\\s?%|\\b\\d+\\s?\\+|[$₹]\\s?\\d|\\b\\d+x\\b|\\b(?!(?:19|20)\\d{2}\\b)\\d{2,}\\b)");
    private static final Pattern BULLET = Pattern.compile("^\\s*[•●▪■◦·*\\-–—]\\s+\\S");

    private static final Map<String, Pattern> SECTIONS = new LinkedHashMap<>();
    static {
        SECTIONS.put("Summary / Objective", heading("summary|objective|profile|career objective|about me"));
        SECTIONS.put("Education", heading("education|academic(?:s| background| qualifications?)?|qualifications?"));
        SECTIONS.put("Experience / Internships", heading("experience|work experience|professional experience|internships?|employment"));
        SECTIONS.put("Projects", heading("projects?|academic projects?|personal projects?"));
        SECTIONS.put("Skills", heading("(?:technical |key |core )?skills|technologies|tech stack|competencies"));
        SECTIONS.put("Certifications / Achievements", heading("certifications?|courses|achievements?|awards?|honou?rs|accomplishments"));
    }

    private static Pattern heading(String words) {
        return Pattern.compile("^\\s*(?:" + words + ")\\s*[:\\-]?\\s*$", Pattern.CASE_INSENSITIVE | Pattern.MULTILINE);
    }

    private static final Set<String> ACTION_VERBS = Set.of("developed", "built", "designed", "implemented", "created", "led", "managed", "improved",
            "increased", "reduced", "optimized", "optimised", "automated", "deployed", "launched", "analyzed", "analysed", "engineered", "integrated",
            "collaborated", "delivered", "achieved", "organized", "organised", "mentored", "migrated", "tested", "architected", "coordinated", "initiated",
            "resolved", "streamlined", "established", "researched", "presented", "won", "secured", "trained", "maintained", "configured", "wrote");

    private final ResumeRepository resumes;
    private final JobRepository jobs;
    private final SkillRepository skills;
    private final AccessService access;
    private final FileStorageService storage;
    private final AiAssistantService ai;

    @Transactional(readOnly = true)
    public ResumeAnalysis analyze(Long resumeId, AnalyzeRequest request) {
        Resume resume = resumes.findById(resumeId).orElseThrow(() -> new ResourceNotFoundException("Resume not found"));
        access.requireCanViewStudent(resume.getStudent());
        if (!access.isStudent() && !access.isStaff()) throw new ForbiddenException("Only the student or the placement office can analyze a resume");

        Extracted ex = extract(resume);
        String text = ex.text();
        String lower = text.toLowerCase(Locale.ROOT);
        int words = text.isBlank() ? 0 : text.trim().split("\\s+").length;
        if (words < 30) {
            throw new BadRequestException("Almost no text could be read from this PDF. It may be a scanned image. Upload a text-based PDF (exported from Word, Google Docs or LaTeX).");
        }
        String[] lines = text.split("\\R");

        List<Check> checks = new ArrayList<>();
        List<String> suggestions = new ArrayList<>();

        // 1. Contact (10)
        boolean email = EMAIL.matcher(text).find();
        boolean phone = hasPhone(text);
        boolean linkedin = LINKEDIN.matcher(text).find();
        boolean github = GITHUB.matcher(text).find();
        int contact = (email ? 4 : 0) + (phone ? 3 : 0) + (linkedin ? 2 : 0) + (github ? 1 : 0);
        checks.add(new Check("Contact details", contact, 10, "E-mail " + yn(email) + ", phone " + yn(phone) + ", LinkedIn " + yn(linkedin) + ", GitHub " + yn(github)));
        if (!email) suggestions.add("Add a professional e-mail address at the top of the resume.");
        if (!phone) suggestions.add("Add a phone number so recruiters can reach you.");
        if (!linkedin) suggestions.add("Add your LinkedIn profile link.");
        if (!github) suggestions.add("Add your GitHub (or portfolio) link if you have project work to show.");

        // 2. Sections (25)
        List<String> found = new ArrayList<>();
        List<String> missing = new ArrayList<>();
        SECTIONS.forEach((name, p) -> (p.matcher(text).find() ? found : missing).add(name));
        int sectionScore = (int) Math.round(25.0 * found.size() / SECTIONS.size());
        checks.add(new Check("Standard sections", sectionScore, 25, found.size() + " of " + SECTIONS.size() + " expected sections found"));
        for (String m : missing) suggestions.add("Add a clear \"" + m + "\" section with its own heading so recruiters and tracking systems can find it.");

        // 3. Length (10)
        int lengthScore;
        String lengthDetail;
        if (words >= 250 && words <= 800) { lengthScore = 10; lengthDetail = words + " words (good length)"; }
        else if (words >= 150 && words < 250) { lengthScore = 6; lengthDetail = words + " words (a little short)"; suggestions.add("The resume is short. Add detail about projects, internships and results."); }
        else if (words > 800 && words <= 1100) { lengthScore = 6; lengthDetail = words + " words (a little long)"; suggestions.add("The resume is long. For a fresher, aim for one page and cut the least relevant items."); }
        else if (words < 150) { lengthScore = 2; lengthDetail = words + " words (too short)"; suggestions.add("The resume is very short. Add projects, skills, education and experience details."); }
        else { lengthScore = 2; lengthDetail = words + " words (too long)"; suggestions.add("The resume is far too long. Keep it to one or two pages."); }
        checks.add(new Check("Length", lengthScore, 10, lengthDetail));

        // 4. Action verbs (15)
        Set<String> verbsUsed = new TreeSet<>();
        for (String w : lower.split("[^a-z]+")) if (ACTION_VERBS.contains(w)) verbsUsed.add(w);
        int verbScore = Math.min(15, verbsUsed.size() * 15 / 8);
        checks.add(new Check("Action verbs", verbScore, 15, verbsUsed.size() + " distinct action verbs (e.g. " + verbsUsed.stream().limit(4).collect(Collectors.joining(", ")) + ")"));
        if (verbsUsed.size() < 8) suggestions.add("Start bullet points with strong action verbs such as built, designed, implemented, optimized or led.");

        // 5. Measurable results (15)
        int quantified = 0;
        int bullets = 0;
        for (String line : lines) {
            if (BULLET.matcher(line).find()) bullets++;
            if (NUMBER_RESULT.matcher(line).find() && !EMAIL.matcher(line).find() && !hasPhone(line)) quantified++;
        }
        int quantScore = Math.min(15, quantified * 15 / 5);
        checks.add(new Check("Measurable results", quantScore, 15, quantified + " lines contain numbers, percentages or counts"));
        if (quantified < 5) suggestions.add("Quantify your work: e.g. \"reduced page load time by 35%\" or \"built an app used by 200+ students\".");

        // 6. Skills (15)
        List<String> detected = detectSkills(text);
        int skillScore = Math.min(15, detected.size() * 15 / 8);
        checks.add(new Check("Skills recognised", skillScore, 15, detected.size() + " skills from the JobQuench skill catalogue found"));
        if (detected.size() < 8) suggestions.add("List more relevant technical skills (languages, frameworks, databases, tools) in a Skills section.");

        // 7. Structure (10)
        int structureScore = bullets >= 8 ? 10 : bullets >= 4 ? 6 : bullets >= 1 ? 3 : 0;
        checks.add(new Check("Bullet-point structure", structureScore, 10, bullets + " bullet points detected"));
        if (bullets < 8) suggestions.add("Use short bullet points (not long paragraphs) under each project or experience.");

        int total = checks.stream().mapToInt(Check::score).sum();
        String rating = total >= 80 ? "Strong" : total >= 60 ? "Good, with room to improve" : total >= 40 ? "Needs work" : "Needs significant work";

        JobMatch jobMatch = null;
        Job job = null;
        if (request != null && request.jobId() != null) {
            job = jobs.findById(request.jobId()).orElseThrow(() -> new ResourceNotFoundException("Job not found"));
            if (!access.isStaff() && job.getStatus() != JobStatus.OPEN) throw new ForbiddenException("This job is not open for applications");
            jobMatch = jobMatch(job, text);
            if (!jobMatch.missingSkills().isEmpty()) {
                suggestions.add("For \"" + job.getTitle() + "\" the resume does not mention: " + String.join(", ", jobMatch.missingSkills())
                        + ". Add them only if you genuinely have the skill.");
            }
        }

        String aiFeedback = null;
        String aiNote = null;
        boolean wantAi = request != null && Boolean.TRUE.equals(request.includeAiFeedback());
        if (wantAi) {
            try {
                aiFeedback = aiFeedback(resume.getStudent(), text, total, suggestions, job);
            } catch (AiUnavailableException | ForbiddenException e) {
                aiNote = e.getMessage();
            } catch (ResponseStatusException e) {
                aiNote = e.getReason() != null ? e.getReason() : e.getMessage();
            }
        }
        return new ResumeAnalysis(resume.getId(), resume.getOriginalName(), ex.pages(), words, total, rating, checks, found, missing, detected,
                suggestions, jobMatch, aiFeedback, ai.isEnabled(), aiNote,
                "Rule-based scoring (not machine learning)" + (aiFeedback != null ? " plus AI-written feedback" : ""));
    }

    private JobMatch jobMatch(Job job, String text) {
        List<String> matched = new ArrayList<>();
        List<String> missing = new ArrayList<>();
        for (Skill s : job.getRequiredSkills()) (containsSkill(text, s.getName()) ? matched : missing).add(s.getName());
        Collections.sort(matched);
        Collections.sort(missing);
        int total = matched.size() + missing.size();
        int percent = total == 0 ? 100 : (int) Math.round(100.0 * matched.size() / total);
        return new JobMatch(job.getId(), job.getTitle(), percent, matched, missing);
    }

    private List<String> detectSkills(String text) {
        return skills.findAll().stream().map(Skill::getName).filter(n -> containsSkill(text, n)).sorted().toList();
    }

    private static boolean containsSkill(String text, String skill) {
        if (skill == null || skill.isBlank()) return false;
        String regex = "(?<![A-Za-z0-9+#])" + Pattern.quote(skill.trim()) + "(?![A-Za-z0-9+#])";
        int flags = skill.trim().length() <= 2 ? 0 : Pattern.CASE_INSENSITIVE;
        return Pattern.compile(regex, flags).matcher(text).find();
    }

    private String aiFeedback(StudentProfile student, String text, int score, List<String> ruleSuggestions, Job job) {
        String redacted = redactPhones(EMAIL.matcher(text).replaceAll("[email]"));
        if (redacted.length() > 8000) redacted = redacted.substring(0, 8000);
        String system = "You are a careful career coach reviewing a student's resume for campus placements. Give honest, specific, actionable feedback in plain text "
                + "with these headings: Strengths, Weaknesses, Rewrite suggestions (give 3 improved bullet examples using only facts present in the resume), "
                + "Next steps. Never invent experience, skills or numbers that are not in the resume. Keep it under 350 words.";
        StringBuilder prompt = new StringBuilder("Automatic rule-based score: ").append(score).append("/100. Rule-based findings: ")
                .append(String.join(" | ", ruleSuggestions)).append("\n");
        if (student != null) {
            String dept = (student.getDepartment() != null && student.getDepartment().getName() != null)
                    ? student.getDepartment().getName() : "unknown";
            prompt.append("Student academic profile: department ").append(dept)
                    .append(", graduation year ").append(student.getGraduationYear() != null ? student.getGraduationYear() : "unknown")
                    .append(", CGPA ").append(student.getCgpa() != null ? student.getCgpa() : "unknown").append("\n");
        }
        if (job != null) prompt.append("Target job: ").append(job.getTitle()).append(". Description: ")
                .append(job.getDescription() == null ? "" : job.getDescription().substring(0, Math.min(1200, job.getDescription().length()))).append("\n");
        prompt.append("\nRESUME TEXT (contact details removed):\n").append(redacted);
        return ai.completeForCurrentUser(system, prompt.toString(), 900);
    }

    private record Extracted(String text, int pages) { }

    private Extracted extract(Resume resume) {
        try (InputStream in = storage.load(resume.getStoredName()).getInputStream()) {
            byte[] bytes = in.readAllBytes();
            try (PDDocument doc = Loader.loadPDF(bytes)) {
                PDFTextStripper stripper = new PDFTextStripper();
                stripper.setEndPage(10);
                stripper.setSortByPosition(true);
                String text = stripper.getText(doc);
                if (text.length() > 40000) text = text.substring(0, 40000);
                return new Extracted(text, doc.getNumberOfPages());
            }
        } catch (IOException e) {
            throw new BadRequestException("This PDF could not be read (it may be corrupted or password protected).");
        }
    }

    /** A phone number needs 10 to 13 digits, so year ranges such as "2021 - 2025" do not count. */
    private static boolean hasPhone(String text) {
        Matcher m = PHONE.matcher(text);
        while (m.find()) if (isPhoneLength(m.group())) return true;
        return false;
    }

    private static String redactPhones(String text) {
        Matcher m = PHONE.matcher(text);
        StringBuilder sb = new StringBuilder();
        while (m.find()) m.appendReplacement(sb, Matcher.quoteReplacement(isPhoneLength(m.group()) ? "[phone]" : m.group()));
        m.appendTail(sb);
        return sb.toString();
    }

    private static boolean isPhoneLength(String s) {
        int digits = (int) s.chars().filter(Character::isDigit).count();
        if (Pattern.compile("(?:19|20)\\d{2}").matcher(s).find()) return false;
        return digits >= 10 && digits <= 13;
    }

    private static String yn(boolean b) { return b ? "found" : "missing"; }
}