const { onCall, HttpsError } = require("firebase-functions/v2/https");
const { initializeApp } = require("firebase-admin/app");
const { getFirestore } = require("firebase-admin/firestore");
const { GoogleGenerativeAI } = require("@google/generative-ai");

initializeApp();
const db = getFirestore();

// Initialize Gemini AI with API key from Firebase environment config
const genAI = new GoogleGenerativeAI(process.env.GEMINI_API_KEY || "");
const model = genAI.getGenerativeModel({
  model: "gemini-2.0-flash",
  generationConfig: {
    responseMimeType: "application/json",
    temperature: 0.3,
    topP: 0.8,
    topK: 40,
    maxOutputTokens: 2048,
  },
});

// ============================================
// Cloud Function: analyzeSpeech
// ============================================
exports.analyzeSpeech = onCall(
  { maxInstances: 10, timeoutSeconds: 60 },
  async (request) => {
    // Verify authentication
    if (!request.auth) {
      throw new HttpsError("unauthenticated", "Authentication required");
    }

    const { transcription, durationSeconds, sessionType, topic, prompt } =
      request.data;

    // Validate inputs
    if (!transcription || transcription.trim().split(/\s+/).length < 10) {
      throw new HttpsError(
        "invalid-argument",
        "Transcription must be at least 10 words"
      );
    }

    const uid = request.auth.uid;
    const wordCount = transcription.trim().split(/\s+/).length;

    try {
      const systemPrompt = `You are an expert verbal communication coach and speech analyst.
Your job is to analyze a user's speech transcription and provide detailed, constructive, actionable feedback.

ANALYSIS CONTEXT:
- Session Type: ${sessionType}
- Topic: ${topic}
- Prompt Given: ${prompt}
- Duration: ${durationSeconds} seconds
- Word Count: ${wordCount}

TRANSCRIPTION:
"""
${transcription}
"""

SCORING RULES:
1. overallScore: Weighted average (clarity: 25%, confidence: 20%, fluency: 25%, vocabulary: 15%, structure: 15%)
2. clarityScore: Clarity and understandability (0-100)
3. confidenceScore: Assertive vs hedging language, filler word penalty (0-100)
4. fluencyScore: Smoothness, penalize fillers/repetitions/incomplete sentences (0-100)
5. vocabularyScore: Range and appropriateness (0-100)
6. structureScore: Logical organization — opening, body, conclusion (0-100)

FILLER WORD DETECTION: Count contextual fillers: um, uh, er, ah, like (as filler), you know, basically, actually, literally, so (as filler), right (as filler), I mean.

Respond ONLY with valid JSON:
{
  "overallScore": <int 0-100>,
  "clarityScore": <int 0-100>,
  "confidenceScore": <int 0-100>,
  "fluencyScore": <int 0-100>,
  "vocabularyScore": <int 0-100>,
  "structureScore": <int 0-100>,
  "fillerWordCount": <int>,
  "fillerWords": [{"word": "<string>", "count": <int>}],
  "wordsPerMinute": <int>,
  "totalWordCount": <int>,
  "sentimentTone": "<string>",
  "strengths": ["<string>"],
  "improvements": ["<string>"],
  "detailedFeedback": "<string>",
  "suggestedExercises": ["<string>"]
}`;

      const result = await model.generateContent(systemPrompt);
      const responseText = result.response.text();
      const analysis = JSON.parse(responseText);

      // Store session in Firestore
      const sessionRef = db
        .collection("users")
        .doc(uid)
        .collection("sessions")
        .doc();

      const sessionData = {
        userId: uid,
        type: sessionType,
        topic,
        prompt,
        transcription,
        durationSeconds,
        createdAt: Date.now(),
        analysis,
      };

      await sessionRef.set(sessionData);

      // Update user stats
      const userRef = db.collection("users").doc(uid);
      const userDoc = await userRef.get();
      if (userDoc.exists) {
        const userData = userDoc.data();
        const today = new Date().toISOString().split("T")[0];
        const isNewDay = userData.lastSessionDate !== today;

        await userRef.update({
          totalSessions: (userData.totalSessions || 0) + 1,
          lastSessionDate: today,
          currentStreak: isNewDay
            ? (userData.currentStreak || 0) + 1
            : userData.currentStreak || 1,
          longestStreak: Math.max(
            userData.longestStreak || 0,
            isNewDay
              ? (userData.currentStreak || 0) + 1
              : userData.currentStreak || 1
          ),
        });
      }

      // Update daily progress snapshot
      const today = new Date().toISOString().split("T")[0];
      const progressRef = db
        .collection("users")
        .doc(uid)
        .collection("progress")
        .doc(today);
      const progressDoc = await progressRef.get();

      if (progressDoc.exists) {
        const existing = progressDoc.data();
        const prevCount = existing.sessionsCompleted || 0;
        await progressRef.update({
          averageOverallScore: Math.round(
            (existing.averageOverallScore * prevCount + analysis.overallScore) /
              (prevCount + 1)
          ),
          averageClarityScore: Math.round(
            (existing.averageClarityScore * prevCount + analysis.clarityScore) /
              (prevCount + 1)
          ),
          averageConfidenceScore: Math.round(
            (existing.averageConfidenceScore * prevCount +
              analysis.confidenceScore) /
              (prevCount + 1)
          ),
          averageFluencyScore: Math.round(
            (existing.averageFluencyScore * prevCount +
              analysis.fluencyScore) /
              (prevCount + 1)
          ),
          sessionsCompleted: prevCount + 1,
          totalPracticeMinutes:
            (existing.totalPracticeMinutes || 0) +
            Math.round(durationSeconds / 60),
        });
      } else {
        await progressRef.set({
          date: today,
          averageOverallScore: analysis.overallScore,
          averageClarityScore: analysis.clarityScore,
          averageConfidenceScore: analysis.confidenceScore,
          averageFluencyScore: analysis.fluencyScore,
          sessionsCompleted: 1,
          totalPracticeMinutes: Math.round(durationSeconds / 60),
        });
      }

      return {
        success: true,
        data: {
          sessionId: sessionRef.id,
          analysis,
        },
      };
    } catch (error) {
      console.error("analyzeSpeech error:", error);
      throw new HttpsError("internal", "Analysis failed. Please try again.");
    }
  }
);

// ============================================
// Cloud Function: generateInterviewQuestions
// ============================================
exports.generateInterviewQuestions = onCall(
  { maxInstances: 10, timeoutSeconds: 60 },
  async (request) => {
    if (!request.auth) {
      throw new HttpsError("unauthenticated", "Authentication required");
    }

    const { role, company, difficulty, questionCount = 5 } = request.data;

    if (!role) {
      throw new HttpsError("invalid-argument", "Role is required");
    }

    const uid = request.auth.uid;

    try {
      const prompt = `You are an expert technical interviewer. Generate ${questionCount} realistic interview questions.

CONTEXT:
- Role: ${role}
- Company: ${company || "generic tech company"}
- Difficulty: ${difficulty}

RULES:
1. First question MUST be type "INTRODUCTION"
2. Mix: BEHAVIORAL (40%), TECHNICAL (30%), SITUATIONAL (30%)
3. Questions appropriate for ${difficulty} difficulty

Respond ONLY with valid JSON:
{
  "questions": [
    {
      "questionId": "q-<3 digit number>",
      "questionText": "<string>",
      "questionType": "INTRODUCTION" | "BEHAVIORAL" | "TECHNICAL" | "SITUATIONAL",
      "order": <int>
    }
  ]
}`;

      const result = await model.generateContent(prompt);
      const responseText = result.response.text();
      const parsed = JSON.parse(responseText);

      // Store interview in Firestore
      const interviewRef = db
        .collection("users")
        .doc(uid)
        .collection("interviews")
        .doc();

      await interviewRef.set({
        userId: uid,
        role,
        company: company || null,
        difficulty,
        status: "IN_PROGRESS",
        questions: parsed.questions,
        createdAt: Date.now(),
        overallFeedback: null,
      });

      return {
        success: true,
        data: {
          interviewId: interviewRef.id,
          ...parsed,
        },
      };
    } catch (error) {
      console.error("generateInterviewQuestions error:", error);
      throw new HttpsError(
        "internal",
        "Failed to generate questions. Please try again."
      );
    }
  }
);

// ============================================
// Cloud Function: submitInterviewAnswer
// ============================================
exports.submitInterviewAnswer = onCall(
  { maxInstances: 10, timeoutSeconds: 60 },
  async (request) => {
    if (!request.auth) {
      throw new HttpsError("unauthenticated", "Authentication required");
    }

    const { interviewId, questionId, transcription, durationSeconds } =
      request.data;
    const uid = request.auth.uid;

    try {
      // Get the interview to find the question
      const interviewRef = db
        .collection("users")
        .doc(uid)
        .collection("interviews")
        .doc(interviewId);
      const interviewDoc = await interviewRef.get();

      if (!interviewDoc.exists) {
        throw new HttpsError("not-found", "Interview not found");
      }

      const interviewData = interviewDoc.data();
      const question = interviewData.questions.find(
        (q) => q.questionId === questionId
      );

      if (!question) {
        throw new HttpsError("not-found", "Question not found");
      }

      const prompt = `You are an expert technical interviewer evaluating a candidate's answer.

CONTEXT:
- Role: ${interviewData.role}
- Company: ${interviewData.company || "tech company"}
- Difficulty: ${interviewData.difficulty}

QUESTION: "${question.questionText}"
QUESTION TYPE: ${question.questionType}

ANSWER:
"""
${transcription}
"""
Duration: ${durationSeconds} seconds

Evaluate and generate a follow-up. Respond ONLY with valid JSON:
{
  "analysis": {
    "overallScore": <int 0-100>,
    "clarityScore": <int 0-100>,
    "confidenceScore": <int 0-100>,
    "fluencyScore": <int 0-100>,
    "vocabularyScore": <int 0-100>,
    "structureScore": <int 0-100>,
    "fillerWordCount": <int>,
    "fillerWords": [{"word": "<string>", "count": <int>}],
    "wordsPerMinute": <int>,
    "totalWordCount": <int>,
    "sentimentTone": "<string>",
    "strengths": ["<string>"],
    "improvements": ["<string>"],
    "detailedFeedback": "<string>",
    "suggestedExercises": []
  },
  "followUpQuestion": {
    "questionId": "${questionId}-fu",
    "questionText": "<string>",
    "questionType": "${question.questionType}"
  },
  "idealAnswerPoints": ["<string>"]
}`;

      const result = await model.generateContent(prompt);
      const responseText = result.response.text();
      const parsed = JSON.parse(responseText);

      // Update the question in Firestore with the answer and analysis
      const questions = interviewData.questions.map((q) => {
        if (q.questionId === questionId) {
          return {
            ...q,
            userAnswer: transcription,
            analysis: parsed.analysis,
            followUpQuestion: parsed.followUpQuestion?.questionText || null,
            idealAnswerPoints: parsed.idealAnswerPoints || [],
          };
        }
        return q;
      });

      await interviewRef.update({ questions });

      return { success: true, data: parsed };
    } catch (error) {
      console.error("submitInterviewAnswer error:", error);
      throw new HttpsError(
        "internal",
        "Failed to evaluate answer. Please try again."
      );
    }
  }
);

// ============================================
// Cloud Function: getProgressSummary
// ============================================
exports.getProgressSummary = onCall(
  { maxInstances: 10, timeoutSeconds: 30 },
  async (request) => {
    if (!request.auth) {
      throw new HttpsError("unauthenticated", "Authentication required");
    }

    const { period, startDate, endDate } = request.data;
    const uid = request.auth.uid;

    try {
      const progressRef = db
        .collection("users")
        .doc(uid)
        .collection("progress");
      const snapshot = await progressRef
        .where("date", ">=", startDate)
        .where("date", "<=", endDate)
        .orderBy("date")
        .get();

      const snapshots = snapshot.docs.map((doc) => doc.data());

      // Calculate summary
      const totalSessions = snapshots.reduce(
        (sum, s) => sum + (s.sessionsCompleted || 0),
        0
      );
      const totalMinutes = snapshots.reduce(
        (sum, s) => sum + (s.totalPracticeMinutes || 0),
        0
      );
      const scores = snapshots
        .map((s) => s.averageOverallScore)
        .filter((s) => s > 0);
      const avgScore =
        scores.length > 0
          ? Math.round(scores.reduce((a, b) => a + b, 0) / scores.length)
          : 0;
      const bestScore = scores.length > 0 ? Math.max(...scores) : 0;

      // Get user streak
      const userDoc = await db.collection("users").doc(uid).get();
      const userData = userDoc.exists ? userDoc.data() : {};

      // Determine top strength and weakness
      const avgClarity =
        snapshots.length > 0
          ? Math.round(
              snapshots.reduce((s, d) => s + (d.averageClarityScore || 0), 0) /
                snapshots.length
            )
          : 0;
      const avgConfidence =
        snapshots.length > 0
          ? Math.round(
              snapshots.reduce(
                (s, d) => s + (d.averageConfidenceScore || 0),
                0
              ) / snapshots.length
            )
          : 0;
      const avgFluency =
        snapshots.length > 0
          ? Math.round(
              snapshots.reduce(
                (s, d) => s + (d.averageFluencyScore || 0),
                0
              ) / snapshots.length
            )
          : 0;

      const skillMap = {
        Clarity: avgClarity,
        Confidence: avgConfidence,
        Fluency: avgFluency,
      };
      const entries = Object.entries(skillMap).filter(([, v]) => v > 0);
      const topStrength = entries.length > 0
        ? entries.sort(([, a], [, b]) => b - a)[0][0]
        : "";
      const topWeakness = entries.length > 0
        ? entries.sort(([, a], [, b]) => a - b)[0][0]
        : "";

      // Score improvement
      let scoreImprovement = 0;
      if (scores.length >= 2) {
        const firstHalf = scores.slice(0, Math.floor(scores.length / 2));
        const secondHalf = scores.slice(Math.floor(scores.length / 2));
        const firstAvg = firstHalf.reduce((a, b) => a + b, 0) / firstHalf.length;
        const secondAvg = secondHalf.reduce((a, b) => a + b, 0) / secondHalf.length;
        scoreImprovement = Math.round((secondAvg - firstAvg) * 10) / 10;
      }

      return {
        success: true,
        data: {
          period,
          snapshots,
          summary: {
            totalSessions,
            totalPracticeMinutes: totalMinutes,
            averageScore: avgScore,
            bestScore,
            currentStreak: userData.currentStreak || 0,
            scoreImprovement,
            topStrength,
            topWeakness,
          },
        },
      };
    } catch (error) {
      console.error("getProgressSummary error:", error);
      throw new HttpsError(
        "internal",
        "Failed to load progress. Please try again."
      );
    }
  }
);

// ============================================
// Cloud Function: generatePracticeTopic
// ============================================
exports.generatePracticeTopic = onCall(
  { maxInstances: 10, timeoutSeconds: 30 },
  async (request) => {
    if (!request.auth) {
      throw new HttpsError("unauthenticated", "Authentication required");
    }

    const { sessionType, skillLevel, preferredTopics } = request.data;

    try {
      const prompt = `Generate a practice topic for a ${skillLevel} level speaker.
Session type: ${sessionType}
Preferred topics: ${(preferredTopics || []).join(", ") || "general"}

Respond ONLY with valid JSON:
{
  "topic": "<short topic title>",
  "prompt": "<2-3 sentence prompt/instructions>",
  "tips": ["<tip 1>", "<tip 2>", "<tip 3>"],
  "suggestedDuration": <int seconds>
}`;

      const result = await model.generateContent(prompt);
      const responseText = result.response.text();
      const parsed = JSON.parse(responseText);

      return { success: true, data: parsed };
    } catch (error) {
      console.error("generatePracticeTopic error:", error);
      throw new HttpsError(
        "internal",
        "Failed to generate topic. Please try again."
      );
    }
  }
);

// ============================================
// Cloud Function: deleteUserData (GDPR)
// ============================================
exports.deleteUserData = onCall(
  { maxInstances: 5, timeoutSeconds: 120 },
  async (request) => {
    if (!request.auth) {
      throw new HttpsError("unauthenticated", "Authentication required");
    }

    const uid = request.auth.uid;

    try {
      // Delete subcollections
      const collections = ["sessions", "interviews", "progress"];
      for (const col of collections) {
        const colRef = db
          .collection("users")
          .doc(uid)
          .collection(col);
        const docs = await colRef.listDocuments();
        const batch = db.batch();
        docs.forEach((doc) => batch.delete(doc));
        await batch.commit();
      }

      // Delete user document
      await db.collection("users").doc(uid).delete();

      return {
        success: true,
        data: {
          deletedCollections: collections,
          deletedAt: Date.now(),
        },
      };
    } catch (error) {
      console.error("deleteUserData error:", error);
      throw new HttpsError("internal", "Failed to delete data.");
    }
  }
);
