# 🌟 LUMA: The Autonomous Personal OS for Humanity

> *"A conscious, proactive, and unified cognitive partner bridging Human Thought, Time, Wealth, and Life Evolution."*

---

## 🧭 1. Vision & Origin: What Was Envisioned

Luma was conceived not as another mundane tracker or fragmented productivity utility, but as a **futuristic Personal Operating System (OS)** designed for the next era of human-agent symbiosis.

### The Core Vision:
* **Holistic Human Experience**: Unifying the four fundamental dimensions of living — **Money** (Energy & Resources), **Time** (Attention & Focus), **Mind** (Thoughts, Psychology, & Decisions), and **Life Chapters** (Identity & Milestones).
* **True Agent Collaboration**: AI is not a passive search box; it is an active, context-aware co-pilot equipped with agency, deterministic tools, autonomous execution, and safety guardrails.
* **Universal Backward Compatibility & Control**: Every data point recorded in the OS (an expense, a fleeting thought, a critical decision, a time block, or a life chapter) is fully inspectable, editable, calibratable, reversible, and consultable with AI.
* **Clean & Frictionless Interface**: No synthetic clutter or dummy data; fluid micro-interactions, native Indian Rupee (`₹` / INR) formatting, and an unobtrusive floating agent icon that opens into a rich, markdown-rendered collaborative modal on demand.

---

## 🏛️ 2. Current Architecture & Implementation ("What Is There Currently")

```mermaid
flowchart TD
    subgraph UI_Lenses["📱 Expressive UI Layer (Jetpack Compose)"]
        HomeLens["🏠 Home Lens (Synthesis & Pulse)"]
        MoneyLens["💰 Money Lens (Ledger & Rupee Engine)"]
        MindLens["🧠 Mind Lens (Thoughts & Decisions)"]
        TimeLens["⏳ Time Lens (Focus & Rhythm)"]
        MirrorLens["🪞 Mirror Lens (Life Chapters)"]
    end

    subgraph Modals["⚡ Interactive Modals & Agent UI"]
        Inspector["🔍 Universal Item Inspector (CRUD + Consult AI)"]
        AgentSheet["🤖 Agent Floating Hub (Markdown + Tool Actions)"]
    end

    subgraph Agent_Core["🧠 Agentic Intelligence Engine"]
        GeminiClient["Gemini 3.1 Flash-Lite Engine"]
        ToolExecutor["Deterministic Tool Dispatcher (20+ Tools)"]
        FallbackNLP["Offline Fallback Regex/NLP Engine"]
        UndoRegistry["AgentUndoRegistry (Safety & Rollback Stack)"]
    end

    subgraph Data_Layer["💾 Local Reactive Store (Room DB + Coroutines Flow)"]
        LumaDao["LumaDao Interface"]
        DB[(LumaDatabase)]
    end

    HomeLens --> Inspector
    MoneyLens --> Inspector
    MindLens --> Inspector
    TimeLens --> Inspector
    MirrorLens --> Inspector

    HomeLens --> AgentSheet
    Inspector --> AgentSheet

    AgentSheet --> GeminiClient
    AgentSheet --> FallbackNLP
    GeminiClient --> ToolExecutor
    FallbackNLP --> ToolExecutor
    ToolExecutor --> UndoRegistry
    ToolExecutor --> LumaDao
    Inspector --> LumaDao
    LumaDao --> DB
```

---

### 2.1 Core Pillars & Data Models

| Pillar | Model / Entity | Description | Capabilities |
| :--- | :--- | :--- | :--- |
| **💰 Money** | `ExpenseEntity` | Tracks financial velocity, categories, notes, income vs. expense | Default `₹` (INR), live balance, item editing, category filters, agent-driven spend analytics |
| **⏳ Time** | `TimeActivityEntity` | Focus sessions, deep work blocks, rest, meetings | Duration tracking, velocity, timeline inspection, autonomous logging |
| **🧠 Mind** | `ThoughtEntity` & `DecisionEntity` | Cognitive reflections, shower thoughts, ideas, decisions with outcomes | Decision calibration, confidence tracking, tag search, outcome reflection |
| **🪞 Life Chapters** | `LifeChapterEntity` | Long-term eras, milestones, chapters, philosophical reflections | Start/end dates, milestone logging, life review syntheses |
| **✨ Patterns** | `PatternInsightEntity` & `DailyPatternEntity` | Agent-synthesized cross-domain correlations & daily digests | Real-time insight feed, user feedback/corrections, daily briefings |

---

### 2.2 Agent Tool Ecosystem & Capabilities

The agent operates via a high-precision function calling schema backed by Gemini 3.1 Flash-Lite and an offline deterministic fallback engine:

1. **Financial Management**:
   - `add_expense`: Add expense or income record with Rupee (`₹`) support.
   - `update_expense`: In-place mutation of amounts, notes, or categories.
   - `delete_expense`: Safe deletion with push to undo recovery stack.
2. **Cognitive & Mind Reflection**:
   - `log_thought`: Store ideas, reflections, and insights with automatic tags.
   - `update_thought` / `delete_thought`: Full lifecycle control over thoughts.
   - `record_decision`: Document decisions, options considered, and expected outcomes.
   - `calibrate_decision`: Review past decisions and record actual outcomes & lessons.
3. **Time & Energy Flow**:
   - `log_activity`: Log focus, deep work, or personal time blocks.
   - `update_activity` / `delete_activity`: Manage time entries effortlessly.
4. **Life Chapters & Goals**:
   - `set_goal` / `update_goal` / `delete_goal`: Goal tracking with target dates and metrics.
   - `create_chapter` / `update_chapter` / `delete_chapter`: Life milestone management.
5. **Safety & App Operations**:
   - `undo_last_action`: Instantly rolls back the latest destructive agent mutation.
   - `clear_all_data`: Factory reset functionality for clean testing and onboarding.

---

### 2.3 Universal Item Inspector (`ItemInspectorDialog.kt`)

Any card, ledger item, thought quote, decision card, or chapter tile across all screens is clickable. The Inspector provides:
* **Live In-Place Editing**: Modify notes, values, dates, and categories immediately.
* **Safe Deletion**: Deletes item with immediate toast and undo action.
* **"Consult AI" Single-Click Analysis**: Instantly launches the Agent Bottom Sheet pre-seeded with context about the specific item for deep insights and coaching.

---

## 🚀 3. What We Aim to Achieve Next ("The Futuristic Horizon")

```mermaid
graph LR
    subgraph Phase1["Phase 1: Foundations (Current)"]
        F1["Unified Data Models"]
        F2["Gemini 3.1 Flash-Lite"]
        F3["Universal CRUD Inspector"]
        F4["INR Native Engine"]
    end

    subgraph Phase2["Phase 2: Multi-Agent Swarms"]
        A1["💰 Wealth Architect Agent"]
        A2["🧠 Cognitive Philosopher Agent"]
        A3["⚡ Chronos Time Optimizer"]
        A4["📖 Life Biographer"]
    end

    subgraph Phase3["Phase 3: Ambient Intelligence"]
        S1["Sensor & Passive Tracking"]
        S2["Cross-Pillar Correlations"]
        S3["Proactive Health/Focus Interventions"]
    end

    subgraph Phase4["Phase 4: Sovereign Personal OS"]
        P1["On-Device Local SLM Routing"]
        P2["Vector Life Knowledge Graph"]
        P3["P2P Agent Collaboration"]
    end

    Phase1 --> Phase2
    Phase2 --> Phase3
    Phase3 --> Phase4
```

### 1. Specialized Multi-Agent Swarms
Instead of a single monolithic agent, Luma will deploy specialized agent personas that collaborate behind the scenes:
* **The Wealth Architect**: Proactively models budget trajectories, investment runway, and impulse spending patterns in `₹`.
* **The Cognitive Philosopher**: Periodically revisits past decisions, prompting reflection on cognitive biases and calibration accuracy.
* **The Chronos Engine**: Optimizes daily focus flow by comparing energy levels against scheduled time blocks.
* **The Life Biographer**: Automatically crafts monthly narrative chronicles linking your decisions, thoughts, and milestones.

### 2. Proactive Ambient Intelligence
* Moving from *reactive user prompting* to *proactive ambient nudges* (e.g., detecting focus fatigue or alerting when spending velocity exceeds weekly targets).

### 3. Long-Term Vector Memory & Knowledge Graph
* Embedding past thoughts, notes, and decisions into a local vector index for lifelong semantic retrieval ("Show me all times I felt uncertain about career choices and what happened").

### 4. Sovereign On-Device + Cloud Hybrid Intelligence
* High-speed local SLM for zero-latency instant queries combined with Gemini 3.1 Flash-Lite / Pro for deep analytical syntheses.

---

## 🛠️ 4. Build, Test & Deployment Verification

```bash
# Run unit tests across all agent tools & DAO operations
./gradlew testDebugUnitTest

# Assemble debug APK
./gradlew assembleDebug

# Deploy directly to connected target (Samsung Galaxy S24 Ultra)
adb -s RZCX80GX0YL install -r app/build/outputs/apk/debug/app-debug.apk

# Launch Luma
adb -s RZCX80GX0YL shell am start -n com.aistudio.luma.poskvy/com.example.MainActivity
```

---

*Luma is engineered for humans who want to live intentionally, powered by intelligent agents designed to empower rather than distract.*
