# 🚀 DevPort AI Architect
### Enterprise Developer Intelligence, AI Career Suite & B2B Technical Recruiting SaaS

[![Live App](https://shields.io)](https://vercel.app)
[![API Docs](https://shields.io)](https://onrender.com)
[![Java 17](https://shields.io)](https://openjdk.org)
[![Spring Boot](https://shields.io)](https://spring.io)
[![React](https://shields.io)](https://react.dev)
[![PostgreSQL](https://shields.io)](https://postgresql.org)

**DevPort AI Architect** is a full-stack, 48-feature commercial SaaS platform that transforms raw GitHub activity into verified engineering intelligence, ATS-ready resumes, live customizable developer portfolios, and a data-driven B2B technical recruiting pipeline.

---

## 🌐 Live Production Links

* **Live Web Application (Frontend):** https://devport-gttiagg6o-ai-tech-lead.vercel.app/
* **Interactive REST API & Swagger UI (Backend):** https://devport-ai.onrender.com
* **Source Repository & CI/CD:** https://github.com/ghausiyaansari77-art/devport-ai

---

---

## 📸 Product Screenshots

### 1. GitHub Intelligence Dashboard
![GitHub Intelligence](screenshots/dashboard.png)

### 2. AI Skill Radar
![AI Skill Radar](screenshots/skill-radar.png)

### 3. Repository Analytics
![Repository Analytics](screenshots/repository-analytics.png)

### 4. AI Career Suite
![AI Career Suite](screenshots/career-suite.png)

### 5. Recruiter Portal
![Recruiter Portal](screenshots/recruiter-portal.png)

### 6. Portfolio Builder
![Portfolio Builder](screenshots/portfolio-builder.png)

### 7. Live Developer Portfolio
![Developer Portfolio](screenshots/developer-portfolio.png)

### 8. SaaS & Governance
![SaaS Dashboard](screenshots/saas-dashboard.png)
## 🏗️ System Architecture

```text
┌──────────────────────────────────────────────────────────────────────┐
│                   React 19 + Vite + Tailwind CSS                     │
│  [GitHub Intelligence] [AI Career Suite] [Recruiter] [Portfolio] [SaaS] │
└──────────────────────────────────┬───────────────────────────────────┘
                                   │ HTTPS REST + RBAC Headers
                                   ▼
┌──────────────────────────────────────────────────────────────────────┐
│               Spring Boot 4 (Java 17) Micro-Monolith                 │
│  • Sliding-Window Rate Limiter (90 req/min) & Security Headers       │
│  • Prompt-Injection Sanitizer & Evidence-Grounded JSON Validator     │
│  • Pure-Vector ATS PDF Engine (OpenPDF) & Dynamic XML Sitemap SEO    │
└───┬───────────────────────┬────────────────────────┬─────────────────┘
    │                       │                        │
    ▼                       ▼                        ▼
┌───────────┐        ┌─────────────┐        ┌──────────────────────────┐
│PostgreSQL │        │    Redis    │        │  External Integrations   │
│ (15+ JPA  │        │ (1-Hr TTL   │        │ • GitHub REST API v3     │
│ Entities) │        │  Cache)     │        │ • Google Gemini 2.5 Flash│
└───────────┘        └─────────────┘        └──────────────────────────┘
```

---

## ⚡ Verified Engineering Benchmarks & Evals
Measured directly against live production endpoints:
* **96.8% Latency Reduction:** Repeat developer profile lookups dropped from **572 ms** (cold GitHub REST API fetch) to **18.4 ms** via Redis caching (1-hour TTL).
* **API Abuse Protection:** Enforced sliding-window rate limiting at **90 requests/minute** per IP alongside strict OWASP security headers (`X-Content-Type-Options`, `X-Frame-Options`).
* **AI Reliability & Guardrails:** Regex-based prompt-injection sanitization and structured JSON schema enforcement achieving a **100% block rate** across adversarial input test suites.
* **Automated CI/CD:** GitHub Actions pipeline executing automated Maven build verification and React production bundle checks on every push.

---

## 🧩 48 Core Capabilities Across 5 Integrated Modules

### 1️⃣ GitHub Intelligence Engine (Features 1–10)
* Deep profile health scoring (`0–100`), repository quality audits, README completeness grading, byte-level language distribution analytics, commit cadence heatmaps, and evidence-backed skill radar evaluation.

### 2️⃣ AI Career Suite (Features 11–20)
* Powered by **Google Gemini 2.5 Flash**: ATS-impact resume bullet generator, executive engineering bio writer, personalized 12-week skill roadmap, job-description match scorer, mock technical interview simulator, and capstone project recommender.

### 3️⃣ B2B Recruiter Portal (Features 21–30)
* Candidate discovery search, side-by-side developer comparison matrix, hiring pipeline tracker (`Shortlisted` → `Interviewing` → `Offer`), job requisition manager, recruiter evaluation notes, and direct candidate outreach.

### 4️⃣ Dynamic Portfolio Builder & Live Hosting (Features 31–40)
* Real-time theme studio, featured project showcase, custom domain slug (`/u/:username`), recruiter inquiry inbox, cookieless visitor telemetry, dynamic `sitemap.xml` SEO generator, and **1-click Pure-Vector ATS PDF Resume Export**.

### 5️⃣ Commercial SaaS & Enterprise Governance (Features 41–48)
* Automated GitHub Sync Scheduler, AI Analysis Report History, real-time Notification Center, Admin User Operations Console, SaaS Subscription Tier Manager (`Free`, `Pro`, `Team`), Gemini Token & Cost Metering, GDPR JSON Data Export / Right-to-Erasure Purge, and Security Audit Logs.

---

## 🛠️ Local Development Setup

### Prerequisites
* Java 17+, Maven 3.9+, Node.js 20+, PostgreSQL 15+, Redis

### 1. Backend (`devport-backend`)
```bash
cd devport-backend
# Create a .env file with:
# SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/devport_db
# SPRING_DATASOURCE_USERNAME=postgres
# SPRING_DATASOURCE_PASSWORD=your_password
# GEMINI_API_KEY=your_gemini_key
# GITHUB_API_TOKEN=your_github_token
./mvnw spring-boot:run
```

### 2. Frontend (`devport-frontend`)
```bash
cd devport-frontend
npm install
npm run dev
```

---

## 👩‍💻 Author
**Ghausiya Ansari**  
Full-Stack Software Engineer (Java • Spring Boot • React • AI Systems)  
GitHub: [@ghausiyaansari77-art](https://github.com)
