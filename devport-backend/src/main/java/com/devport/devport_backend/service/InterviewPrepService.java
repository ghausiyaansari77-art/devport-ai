package com.devport.devport_backend.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.*;

@Service
public class InterviewPrepService {

    private static final Logger logger = LoggerFactory.getLogger(InterviewPrepService.class);

    @Value("${github.api.url:https://github.com}")
    private String githubApiUrl;

    @Value("${github.api.token:}")
    private String githubApiToken;

    @Value("${gemini.api.key}")
    private String geminiApiKey;

    @Value("${gemini.api.url}")
    private String geminiApiUrl;

    private final RestTemplate restTemplate = new RestTemplate();

    public Map<String, Object> generateInterviewSession(String username, String targetRole, String difficulty) {
        logger.info("Generating AI Interview Session for {} (Role: {}, Difficulty: {})", username, targetRole, difficulty);

        Set<String> skills = fetchCandidateLanguages(username);
        String skillStr = skills.isEmpty() ? "Core Software Engineering" : String.join(", ", skills);

        String prompt = "You are a Staff Technical Interviewer conducting a structured interview.\n" +
                "Candidate Verified GitHub Languages: " + skillStr + "\n" +
                "Target Role: " + targetRole + "\n" +
                "Difficulty Level: " + difficulty + "\n\n" +
                "=== STRICT OUTPUT FORMAT ===\n" +
                "Return exactly 2 main blocks separated by '|||' (no markdown headers or bullets):\n" +
                "Block 1: 4 Mock Interview Questions (mix of Conceptual, Coding Scenario, and Architecture) separated by ';;'. Each item MUST use format:\n" +
                "TopicTag :: QuestionText :: KeyExpectedConcepts\n" +
                "Block 2: 3 Technical Multiple-Choice Questions (MCQs) separated by ';;'. Each MCQ MUST use exact format:\n" +
                "Question :: OptionA | OptionB | OptionC | OptionD :: CorrectOptionIndex(0-3) :: ConciseExplanation\n";

        String aiText = callGeminiEngine(prompt);
        List<String> blocks = Arrays.asList(aiText.split("\\|\\|\\|"));

        List<Map<String, String>> interviewQuestions = new ArrayList<>();
        if (!blocks.isEmpty() && !blocks.get(0).trim().isEmpty()) {
            for (String qRaw : blocks.get(0).trim().split(";;")) {
                String[] cols = qRaw.split("::");
                if (cols.length >= 3) {
                    interviewQuestions.add(Map.of(
                            "topic", cols[0].replace("*", "").trim(),
                            "question", cols[1].trim(),
                            "expectedConcepts", cols[2].trim()
                    ));
                }
            }
        }
        if (interviewQuestions.isEmpty()) {
            interviewQuestions.add(Map.of(
                    "topic", "System Architecture",
                    "question", "How do you structure error handling and modular separation in a production " + targetRole + " application?",
                    "expectedConcepts", "Separation of concerns, centralized exception handling, input validation, logging"
            ));
            interviewQuestions.add(Map.of(
                    "topic", "Coding & Performance",
                    "question", "Explain how caching (e.g., Redis) reduces database load and what cache invalidation strategies you would use.",
                    "expectedConcepts", "Cache-aside pattern, TTL expiration, explicit cache eviction on updates"
            ));
        }

        List<Map<String, Object>> mcqs = new ArrayList<>();
        if (blocks.size() > 1 && !blocks.get(1).trim().isEmpty()) {
            for (String mRaw : blocks.get(1).trim().split(";;")) {
                String[] cols = mRaw.split("::");
                if (cols.length >= 4) {
                    String[] opts = cols[1].split("\\|");
                    List<String> optList = new ArrayList<>();
                    for (String o : opts) optList.add(o.trim());
                    int correctIdx = 0;
                    try {
                        correctIdx = Integer.parseInt(cols[2].replaceAll("[^0-9]", ""));
                        if (correctIdx > 3) correctIdx = 0;
                    } catch (NumberFormatException ignored) {
                    }
                    if (optList.size() >= 4) {
                        Map<String, Object> mcqMap = new LinkedHashMap<>();
                        mcqMap.put("question", cols[0].replace("*", "").trim());
                        mcqMap.put("options", optList.subList(0, 4));
                        mcqMap.put("correctIndex", correctIdx);
                        mcqMap.put("explanation", cols[3].trim());
                        mcqs.add(mcqMap);
                    }
                }
            }
        }
        if (mcqs.isEmpty()) {
            Map<String, Object> fallbackMcq = new LinkedHashMap<>();
            fallbackMcq.put("question", "Which HTTP status code is most appropriate when a client sends invalid request payload fields?");
            fallbackMcq.put("options", List.of("200 OK", "400 Bad Request", "502 Bad Gateway", "301 Moved Permanently"));
            fallbackMcq.put("correctIndex", 1);
            fallbackMcq.put("explanation", "400 Bad Request indicates client-side validation or malformed syntax errors.");
            mcqs.add(fallbackMcq);
        }

        Map<String, Object> session = new LinkedHashMap<>();
        session.put("targetRole", targetRole);
        session.put("difficulty", difficulty);
        session.put("verifiedSkillContext", skillStr);
        session.put("questions", interviewQuestions);
        session.put("mcqs", mcqs);
        return session;
    }

    public Map<String, Object> evaluateCandidateAnswer(String targetRole, String question, String expectedConcepts, String candidateAnswer) {
        String prompt = "You are a Principal Technical Interviewer evaluating a candidate's answer using a strict 3-pillar rubric.\n" +
                "Role: " + targetRole + "\n" +
                "Interview Question: " + question + "\n" +
                "Expected Key Concepts: " + expectedConcepts + "\n" +
                "Candidate's Answer: " + candidateAnswer + "\n\n" +
                "=== STRICT OUTPUT FORMAT ===\n" +
                "Return exactly 5 sections separated by '|||' (no markdown headers or bullets):\n" +
                "Section 1: Overall Rubric Score (integer 1 to 10)\n" +
                "Section 2: Rubric Breakdown (e.g., Technical Accuracy: 4/4 | Depth & Edge Cases: 2/3 | Clarity: 2/3)\n" +
                "Section 3: Constructive Feedback (2 sentences explaining what was strong and what key concept was missed).\n" +
                "Section 4: Ideal High-Bar Model Answer (3-4 crisp sentences).\n" +
                "Section 5: Verdict badge (Strong Hire, Hire, Needs Refinement, or Insufficient).";

        String aiText = callGeminiEngine(prompt);
        List<String> parts = Arrays.asList(aiText.split("\\|\\|\\|"));

        int score = 6;
        try {
            if (!parts.isEmpty()) {
                String digits = parts.get(0).replaceAll("[^0-9]", "");
                if (!digits.isEmpty()) {
                    score = Math.min(10, Math.max(1, Integer.parseInt(digits)));
                }
            }
        } catch (NumberFormatException ignored) {
        }

        Map<String, Object> eval = new LinkedHashMap<>();
        eval.put("rubricScore", score);
        eval.put("rubricBreakdown", parts.size() > 1 ? parts.get(1).trim() : "Technical Accuracy: 3/4 | Depth: 2/3 | Clarity: 2/3");
        eval.put("feedback", parts.size() > 2 ? parts.get(2).replace("*", "").trim() : "Good foundational explanation. Elaborate more on trade-offs and edge cases.");
        eval.put("idealAnswer", parts.size() > 3 ? parts.get(3).replace("*", "").trim() : "A complete answer addresses core mechanics, scalability trade-offs, and failure handling.");
        eval.put("verdict", parts.size() > 4 ? parts.get(4).replace("*", "").trim() : "Hire");
        return eval;
    }

    private Set<String> fetchCandidateLanguages(String username) {
        Set<String> langs = new LinkedHashSet<>();
        try {
            HttpEntity<String> entity = new HttpEntity<>(createGitHubHeaders());
            String url = githubApiUrl + "/users/" + username + "/repos?sort=updated&per_page=10";
            ResponseEntity<List> res = restTemplate.exchange(url, HttpMethod.GET, entity, List.class);
            List<Map<String, Object>> repos = res.getBody() != null ? res.getBody() : Collections.emptyList();
            for (Map<String, Object> r : repos) {
                if (Boolean.TRUE.equals(r.get("fork"))) continue;
                if (r.get("language") != null) langs.add(r.get("language").toString());
            }
        } catch (Exception ignored) {
        }
        return langs;
    }

    private String callGeminiEngine(String promptText) {
        try {
            String fullUrl = geminiApiUrl + "?key=" + geminiApiKey;
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            Map<String, Object> part = Map.of("text", promptText);
            Map<String, Object> content = Map.of("parts", List.of(part));
            Map<String, Object> requestBody = Map.of("contents", List.of(content));

            HttpEntity<Map<String, Object>> request = new HttpEntity<>(requestBody, headers);
            ResponseEntity<Map> response = restTemplate.postForEntity(fullUrl, request, Map.class);

            Map<String, Object> body = response.getBody();
            if (body != null && body.containsKey("candidates")) {
                List<Map<String, Object>> candidates = (List<Map<String, Object>>) body.get("candidates");
                Map<String, Object> contentMap = (Map<String, Object>) candidates.get(0).get("content");
                List<Map<String, Object>> parts = (List<Map<String, Object>>) contentMap.get("parts");
                return (String) parts.get(0).get("text");
            }
        } catch (Exception e) {
            logger.error("Gemini API error in InterviewPrepService: {}", e.getMessage());
        }
        return "";
    }

    private HttpHeaders createGitHubHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.set("User-Agent", "DevPort-AI-Architect");
        if (githubApiToken != null && !githubApiToken.trim().isEmpty()) {
            headers.set("Authorization", "Bearer " + githubApiToken.trim());
        }
        return headers;
    }
}
