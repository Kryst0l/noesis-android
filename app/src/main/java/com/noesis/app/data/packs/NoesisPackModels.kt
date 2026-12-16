package com.noesis.app.data.packs

import kotlinx.serialization.Serializable

/**
 * Universal JSON Pack schema for importing large, deep NOESIS content packs from local storage
 * or generating them via BYOK LLM.
 */
@Serializable
data class NoesisContentPack(
    val packId: String,
    val name: String,
    val description: String = "",
    val version: String = "1.0",
    val dossiers: List<CaseDossier> = emptyList(),
    val gameTheorySims: List<GameTheorySimulation> = emptyList(),
    val eqDialogues: List<EqDialogueCase> = emptyList(),
    val ctfChains: List<CtfChainMission> = emptyList(),
    val olympiadProblems: List<DeepOlympiadProblem> = emptyList(),
    val memoryTexts: List<MemoryPackText> = emptyList()
)

// ==================== 1. CASE DOSSIER (20-30+ items with noise) ====================

@Serializable
data class CaseDossier(
    val id: String,
    val code: String,
    val title: String,
    val estimatedMinutes: Int = 30,
    val difficultyElo: Int = 1450,
    val briefing: String,
    val timeline: List<EvidenceItem>,
    val suspects: List<SuspectProfile>,
    val commsAndLogs: List<EvidenceItem>,
    val documents: List<EvidenceItem>,
    val culpritOptions: List<String>,
    val correctCulprit: String,
    val methodOptions: List<String>,
    val correctMethod: String,
    val motiveOptions: List<String>,
    val correctMotive: String,
    val keyContradictionIds: List<String>, // e.g., ["LOG-03", "DOC-02"]
    val keyContradictionHint: String,
    val masterReconstruction: String
)

@Serializable
data class EvidenceItem(
    val id: String,
    val timestamp: String = "",
    val source: String,
    val title: String,
    val body: String,
    val isNoise: Boolean = false
)

@Serializable
data class SuspectProfile(
    val id: String,
    val name: String,
    val role: String,
    val motiveProfile: String,
    val statement: String,
    val alibiClaim: String,
    val behavioralNote: String
)

@Serializable
data class DossierBoardState(
    val suspiciousIds: List<String> = emptyList(),
    val noiseIds: List<String> = emptyList(),
    val links: List<EvidenceLink> = emptyList(),
    val hypothesisNotes: String = "",
    val selectedCulprit: String = "",
    val selectedMethod: String = "",
    val selectedMotive: String = "",
    val contradictionIdA: String = "",
    val contradictionIdB: String = "",
    val userSynthesis: String = "",
    val submitted: Boolean = false,
    val scorePillars: Int = 0
)

@Serializable
data class EvidenceLink(
    val fromId: String,
    val toId: String,
    val note: String
)

// ==================== 2. MULTI-TURN GAME THEORY (6-12 turns) ====================

@Serializable
data class GameTheorySimulation(
    val id: String,
    val title: String,
    val setting: String,
    val estimatedMinutes: Int = 25,
    val difficultyElo: Int = 1480,
    val opponentArchetype: String,
    val hiddenOpponentObjective: String, // Revealed in debrief
    val initialLeverage: Int = 50,
    val initialTrust: Int = 50,
    val initialResources: Int = 50,
    val turns: List<GameTheoryTurn>,
    val strategicDebrief: String
)

@Serializable
data class GameTheoryTurn(
    val turnNumber: Int,
    val phaseLabel: String,
    val situation: String,
    val opponentTell: String, // Subtle behavioral/economic cue to deduce hidden objective
    val choices: List<GameTheoryChoice>
)

@Serializable
data class GameTheoryChoice(
    val id: String,
    val label: String,
    val tacticTag: String,
    val leverageDelta: Int,
    val trustDelta: Int,
    val resourcesDelta: Int,
    val opponentReaction: String,
    val strategicAnalysis: String,
    val isOptimal: Boolean = false
)

@Serializable
data class GameTheoryProgressState(
    val currentTurnIndex: Int = 0,
    val leverage: Int = 50,
    val trust: Int = 50,
    val resources: Int = 50,
    val chosenIds: List<String> = emptyList(),
    val reactionsLog: List<String> = emptyList(),
    val optimalCount: Int = 0,
    val finished: Boolean = false
)

// ==================== 3. DEEP EQ MULTI-TURN DIALOGUE (8-12 turns) ====================

@Serializable
data class EqDialogueCase(
    val id: String,
    val title: String,
    val context: String,
    val estimatedMinutes: Int = 20,
    val difficultyElo: Int = 1420,
    val participants: List<String>,
    val turns: List<EqDialogueTurn>,
    val psychologicalDebrief: String
)

@Serializable
data class EqDialogueTurn(
    val index: Int,
    val speaker: String,
    val utterance: String,
    val visibleCue: String, // Micro-cue / body language / vocal shift
    val emotionalStateLabel: String, // Revealed after checkpoint or step
    val checkpoint: EqCheckpoint? = null
)

@Serializable
data class EqCheckpoint(
    val prompt: String,
    val tacticOptions: List<String>,
    val correctTactic: String,
    val motiveOptions: List<String>,
    val correctMotive: String,
    val responseOptions: List<EqResponseOption>
)

@Serializable
data class EqResponseOption(
    val id: String,
    val text: String,
    val rapportDelta: Int,
    val boundaryDelta: Int,
    val feedback: String,
    val isStrongest: Boolean = false
)

@Serializable
data class EqDialogueProgressState(
    val revealedTurnIndex: Int = 0,
    val rapport: Int = 50,
    val boundaryControl: Int = 50,
    val resolvedCheckpoints: List<Int> = emptyList(),
    val correctChecks: Int = 0,
    val totalChecks: Int = 0,
    val finished: Boolean = false
)

// ==================== 4. MULTI-STAGE CTF CHAIN (4 interconnected stages) ====================

@Serializable
data class CtfChainMission(
    val id: String,
    val codeName: String,
    val title: String,
    val estimatedMinutes: Int = 35,
    val difficultyElo: Int = 1520,
    val briefing: String,
    val stages: List<CtfStage>,
    val finalFlag: String,
    val postMortem: String
)

@Serializable
data class CtfStage(
    val stageNumber: Int,
    val kind: String, // LOG_FORENSICS, CRYPTO_DECODE, MULTI_FILE_AUDIT, EXPLOIT_SYNTHESIS
    val title: String,
    val objective: String,
    val files: List<CtfArtifactFile>,
    val showCryptoWorkbench: Boolean = false,
    val question: String,
    val acceptedAnswers: List<String>, // Case-insensitive exact or token match
    val quickOptions: List<String> = emptyList(), // Optional structured choices for audit/synthesis
    val hints: List<String>,
    val extractedArtifactNote: String // Passed forward to next stage!
)

@Serializable
data class CtfArtifactFile(
    val fileName: String,
    val language: String,
    val content: String
)

@Serializable
data class CtfChainProgressState(
    val currentStageIndex: Int = 0,
    val solvedStageIndices: List<Int> = emptyList(),
    val unlockedHintsPerStage: Map<String, Int> = emptyMap(),
    val analystNotes: String = "",
    val finished: Boolean = false
)

// ==================== 5. DEEP MULTI-STEP OLYMPIAD PROBLEM ====================

@Serializable
data class DeepOlympiadProblem(
    val id: String,
    val topic: String, // Комбинаторика, Теория чисел, Инварианты, Игры и графы
    val title: String,
    val estimatedMinutes: Int = 30,
    val difficultyElo: Int = 1560,
    val statement: String,
    val steps: List<OlympiadStep>,
    val fullProof: String
)

@Serializable
data class OlympiadStep(
    val stepNumber: Int,
    val prompt: String,
    val answerMode: String = "choice", // choice or numeric
    val options: List<String> = emptyList(),
    val correctAnswer: String,
    val hints: List<String>, // 3 Socratic levels
    val explanation: String
)

@Serializable
data class OlympiadProgressState(
    val currentStepIndex: Int = 0,
    val completedSteps: List<Int> = emptyList(),
    val hintsUsedTotal: Int = 0,
    val scratchpad: String = "",
    val finished: Boolean = false
)

// ==================== 6. MEMORY LONG-FORM PACK ====================

@Serializable
data class MemoryPackText(
    val title: String,
    val author: String = "Импорт",
    val category: String = "Конспект",
    val content: String
)
