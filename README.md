# TalkSpark: small talk that fits the moment

The app has five tabs: **Spark** (small-talk suggestions; History is in its header), **Learn** (5-minute micro-courses), **Grow** (social-skills stories and practice), **People** and **Profile**.

An Android app (Kotlin + Jetpack Compose, Material 3) that recommends small talk based on:

- **Situation**: 18 presets (lift, networking, client meeting, first date, wedding, Grab ride, family gathering…), or a free-text description that's auto-classified.
- **Environment**: venue, city/GPS, indoor/outdoor/virtual, formality, noise.
- **Timing**: detected automatically: weekday, time of day, season (non-tropics), year-end/new-year, upcoming holidays. You also say how long you have to talk.
- **Recipients**: one or more people, each with relationship, age group, gender, race/ethnicity, religion, role/industry, interests, culture, personality, notes and *what you talked about last time*.

### How gender, race/ethnicity and religion are used
These fields are optional and are used **only for etiquette, never to guess interests** (`engine/FaithCalendar.kt`):
- **Festivals they may celebrate** (e.g. Hari Raya, Deepavali, Chinese New Year, Vesak, Christmas). You get an *asked, not assumed* opener ("will you be celebrating?"), a festival follow-up and the right greeting ("Selamat Hari Raya", "Gong xi fa cai"…). A stated religion overrides a cultural guess.
- **Other faiths' holidays** are framed neutrally ("Any plans for the … public holiday?"). Solemn days like Good Friday or Qingming never get "Happy …".
- **Fasting & food**: if Hari Raya Puasa/Eid al-Fitr is ≤30 days away and someone is Muslim, everyday food and drink lines are dropped and you get Ramadan etiquette tips. Halal, vegetarian and kosher sensitivities show up under "Steer clear of".
- **Gender** sets pronouns for the AI and adds a "no gendered assumptions" reminder.
- **Goal**: rapport, business, filling a silence, a first impression, warming up a meeting, reconnecting.

For each "spark" it returns **openers, hot topics right now, follow-ups, graceful exits, topics to avoid, and delivery tips**. You can copy or star any line.

## Live "hot topics" research

| Source | What it adds | Key needed |
|---|---|---|
| Open-Meteo | Current weather + tomorrow's forecast for the city | No |
| Nager.Date + built-in calendar | Upcoming public holidays & widely observed dates | No |
| Google News RSS | Top stories, plus sections chosen by situation (business/tech for work; entertainment/sport for social), "{city} events this week", new food openings, each recipient's **interests** and **industry**, and the venue | No |
| Claude API + `web_search` tool *(optional)* | Claude searches the web for what's genuinely topical today for that place, date, situation and person, then writes tailored lines with source links | Anthropic API key |
| Gemini API + Google Search grounding *(optional)* | Same job using Gemini (`models.generateContent` with the `google_search` tool); grounding sources become the topic links | Gemini API key (Google AI Studio) |

Every headline is auto-screened by `SafetyFilter`:
- **SAFE**: suggested as a topic.
- **CAUTION** (economy, health, disasters, courts…): hidden unless you enable it, and flagged "only if they raise it".
- **AVOID** (tragedy, crime, hard politics): never suggested. It's listed under "Steer clear of" so you know what's in the air.

Without an API key or a connection, the offline engine (121 curated templates scored by situation, relationship, timing, goal and formality) still works.

## Follow-up memory

Save people to the **People** tab. After a chat, tap the 📝 icon on the results screen to log what you discussed. Next time you talk to them, the top opener is a callback, e.g. *"Last time we spoke you mentioned your trip to Hokkaido — how did that turn out?"*

## Learn: 5-minute micro-courses (new tab)

This tab builds breadth of knowledge so you always have something interesting to bring up or ask about.

**The learning loop**
- **Type any topic** (a hobby, a historical event, a trend someone mentioned). The AI researches it live with web search and writes a course in about a minute. Without an AI key, a basic course is built from Wikipedia with auto-generated challenges.
- **Discover deck:** a swipe deck (right = save, left = skip, or "Learn now"). It mixes topics from your saved People's interests, safe trending headlines and a curated library of 55 topics.
- **Depth:** Novice, Curious, Intermediate, Advanced or Expert. Courses have 4–5 lessons of about 1 minute each.
- **Active-recall mini-games** after every lesson: quiz, fill-the-blank, match pairs, put in order, and fix-the-mistake. Each comes with an explanation.
- **Podcast mode:** the course is narrated by the phone's text-to-speech voice at 0.75–2×, with skip between parts.
- **Summary infographic:** a 1080×1350 card (key points, a "bring it up" line, a question to ask, a fun fact). Save it to Pictures/TalkSpark and share it.
- **Ask Spark:** follow-up Q&A chat that knows the course and can search for anything newer. It uses Claude or Gemini, whichever key is set.

**Retention & gamification** (`learn/Gamification.kt`, pure Kotlin)
- **XP:** +5 per lesson read, +15 for a correct first try (+5 on a retry), +50 per course × a depth multiplier (up to 1.5× at Expert), +30 per review round, and +40 per duel win (+10 for a loss).
- **Levels and streaks:** levels at 50·(n−1)² XP. The daily streak can be saved by a Streak Freeze when you miss one day.
- **Loot drops:** a 60% chance per course, and guaranteed on every 7-day streak. Drops are XP Pouch (common), Streak Freeze (rare), Double XP Booster (epic) or a Title (legendary).
- **Weekly league:** Bronze → Silver → Gold → Sapphire → Diamond. The top 3 are promoted and the bottom 3 relegated each ISO week.
- **Duels:** 5 questions drawn from your completed courses, scored at 100 per correct answer plus up to 50 for speed. Play against a rival bot (accuracy scales with your league) or **pass & play** with a friend on the same phone.
- **Review rounds** turn your least-recently-reviewed completed topics into a refresher course.

**Tie-in with small talk**
- Every hot topic in a Spark result has a **"Learn this"** button that builds a briefing on it.
- Completed courses feed a **"From your learning"** section in Spark results. It holds talking points from courses that match the people's interests, the situation, or what you studied recently.

**What's on-device vs. needs a server:** league rivals are simulated on the phone, and duels are bot or pass-and-play. Real online leagues and remote duels need a backend with accounts. The duel and league code is isolated in `Gamification.kt`, so it could later be swapped for API calls.

## Grow: social skills and emotional intelligence (new tab)

This tab teaches social skills through short illustrated stories and daily real-world practice. It is not unscripted voice role-play.

**8 story courses, 45 lessons** (`social/Curriculum.kt`): Conversation Fundamentals, Charisma, Making Friends, Workplace Communication, Dating, Dating for Women, and Texting & DMs, plus Executive Presence.
- Each lesson is a short illustrated story built around one published study. The citation is shown, e.g. Huang et al. 2017 on follow-up questions, Boothby et al. 2018 on the liking gap, Kumar & Epley 2021 on calling instead of texting.
- After the story come the finding, why it works, a quick check question, and **something to practice today**.
- Findings are paraphrased conservatively, and debated results (e.g. the suspension-bridge study) are flagged as such.
- **Illustrations** are drawn in code (`ui/screens/grow/Illustration.kt`): 10 scene types and characters with 5 expressions, so no image assets are needed.
- **Narration** reads the story and the research aloud with the phone's text-to-speech, and the pages follow along.
- **Practice challenges:** "Accept challenge" adds the lesson's action to your Practice list. Checking in afterwards (😬 / 🙂 / 🤩 plus a note) earns +25 XP, because doing it in real life is the point.

**Practice tools**
- **Guided scenarios:** 7 branching scenarios (networking mixer, joining a group, deadline talk with your manager, first-date lull, ending a date kindly, reviving a dry chat…). Every choice gets feedback and a score. With an AI key you can also create a scenario for **any situation you describe**.
- **Speaking drills:** 14 drills, 2 per track. Tap and speak (Android speech-to-text), or type your answer. Offline scoring checks for a question, a reason, a specific detail, filler words, thanks, warmth, a clear invitation and length. With an AI key, a coach adds feedback and an improved version.
- **Ask Coach:** an AI chat with saved conversation history. It's evidence-informed, refuses manipulation tactics, and suggests professional help when appropriate.
- **Personalised coach:** pick your goals and get **Today's plan** (next lesson, scenario and drill), with lessons interleaved across your goal tracks.

### Executive Presence (inside Grow)
These tools coach high-impact communication (`social/Executive.kt`):
- **6 story lessons**, each built on research:
  - **BLUF:** Nielsen 2006 eye-tracking study, plus the U.S. Army standard.
  - **PREP:** Shu & Carlson 2014, "three charms, four alarms".
  - **Trade-off framing:** Allen 1991 meta-analysis of two-sided messages.
  - **The honest pivot:** Rogers & Norton 2011, "The artful dodger".
  - **Gravitas language:** Blankenship & Holtgraves 2005 on powerless language.
  - **Calibrated confidence:** Price & Stone 2004.
- **Frameworks:** quick-reference templates for BLUF; PREP; trade-off framing; Acknowledge → Bridge → Message; and What? So what? Now what? Each includes an example and a "watch out".
- **Wording check:** an offline analyser that highlights weak wording (hedges, minimisers, apologies, permission-seeking, fillers, passive voice, jargon, hype words, weak closes) and suggests stronger phrases. It scores **Gravitas**, **Plain English**, **BLUF** and **speaking time**. It also includes a phrase-swap library of ~60 weak → strong examples and a one-tap "Quick fix".
- **Impromptu practice:** random tough questions tagged by framework, a 10-second think timer, and an answer by voice or text. Scoring checks Point–Reason–Example–Point structure, BLUF, trade-off language, acknowledge-and-bridge, hedging and a clear ask.
- **5 executive speaking drills** and a **board Q&A scenario**.
- **AI Script Studio:** pick a context (Board/ExCo, status update, proposal, town hall, Q&A prep, speech), an audience and a length (same / 30% shorter / 1-minute). It returns a rewritten script that is natural, plain English, high-gravitas and bottom-line-first. You also get:
  - the one-line bottom line;
  - before → after scores;
  - the key changes, each with the reason;
  - 3 likely tough questions with PREP answers;
  - delivery tips;
  - **Rehearse aloud** (text-to-speech).

  The editor never invents facts: missing evidence becomes `[ADD: …]`. Without an AI key, a deterministic offline clean-up runs instead.

### Persuasive Storytelling (inside Executive Presence)
This teaches decision-driven strategic framing rather than creative narrative (`social/Storytelling.kt`, `social/VocalAnalyzer.kt`). Senior executives buy stories that diagnose an urgent tension, quantify the stakes and present a clear resolution, not a chronological account of how the work was done.
- **Three structures**, each with a template, an example and a practice button:
  - **SCR (Situation–Complication–Resolution)**, Minto's Pyramid Principle.
  - **ABT (And–But–Therefore)**.
  - **Data–Tension–Insight**: one metric, a contrast and one human example.
- **4 research lessons:**
  - Minto 1987, the Pyramid Principle.
  - Olson 2015, ABT.
  - Small, Loewenstein & Slovic 2007, the identifiable-victim effect.
  - Kahneman & Tversky 1979, loss framing, with the debate about its size noted.
- **Story analyser (offline).** It reports:
  - whether the Complication and Resolution land in the **first 20 seconds** (~47 words at 140 wpm);
  - which **journey/chronology** sentences to cut ("first we… then we… in March…");
  - **stakes**: financial, regulatory, reputational or operational; whether they're quantified; urgency; and contrast;
  - whether there's an ABT sentence;
  - a decision-readiness score.
- **Story builder.** Paste deck text or notes and the AI returns:
  - S/C/R and an ABT sentence;
  - a tension arc: metric, now vs. must-be, cost of inaction vs. upside, and a human example;
  - the opening 20 seconds and a 2-minute spoken script;
  - the journey it cut, 3 "So what?" challenges with answers, and a single visual anchor.

  It never invents numbers; gaps become `[ADD: …]`. Offline, it reorders tension-first and cuts the journey. There is also a guided **SCR composer** with live checks on each part.
- **Four progressive drills:**
  1. **De-chronologise a real update:** paste it, see your first 20 seconds, quick-reorder or AI rebuild. Passing all three opening checks completes it.
  2. **One slide, no bullets:** describe your single visual, then dictate a 2-minute pitch (appends across pauses). It's scored on arc, stakes, contrast, use of the visual, no chronology and a clear ask.
  3. **Contrast & stakes calibration:** a sceptical executive (AI, or an offline rule ladder) keeps asking "So what?", "At what cost?" and "Why now?" until you state quantified financial, regulatory or reputational impact with timing and contrast.
  4. **Pacing lab:** record a 90-second delivery on the phone. On-device analysis measures:
     - pace (wpm);
     - pauses ≥ 1.5 s, and whether you held one after the **Complication**;
     - the longest stretch without a pause;
     - pitch direction at phrase endings (target ≥ 60% falling).

     It shows a timeline and lets you play the recording back. There's also optional **video** capture (90 s) with a 6-point review checklist. Audio never leaves the device.
- **15-minute weekly routine:**
  1. Write the core message as one ABT sentence (validated).
  2. Record it.
  3. Cut qualifiers ("basically", "essentially", "I feel like"…), with one tap.
  4. Deliver without notes, with a speech-recall check.

  The routine has its own weekly streak.
- **4 storytelling speaking drills** and links to **The Ariel Group**, **Duarte** and **Minto Pyramid Principle** workshops (reference only).

**Habit mechanics** (shared with Learn)
- XP and daily streaks.
- **Streak freezes:** one unlocks every 7 consecutive days (max 5), and each covers one missed day.
- **Home-screen streak widget** (`widget/StreakWidget.kt`): shows your streak, level/XP, freezes and today's practice challenge, and updates whenever progress changes.
- **Weekly XP leaderboard with 🥇🥈🥉 rank medals.** Rivals are simulated on the device.

**Multiple languages:** Settings → Language offers 14 languages. Built-in lessons are AI-translated on first open and cached. Coach, scenarios, drill feedback, Learn courses and Spark suggestions are written in that language, and narration and speech recognition switch locale too. Menus and buttons stay in English.

## Build

**Android Studio** (Ladybug or newer): open the folder, let Gradle sync, then run on a device. Min SDK 26, target 35, JDK 17.

**No Android Studio? Use GitHub Actions:**
1. Push this folder to a new GitHub repo.
2. The included workflow `.github/workflows/build-apk.yml` builds automatically.
3. Open **Actions → latest run → Artifacts → TalkSpark-debug-apk**, then download and install the APK (allow "install unknown apps").

## Profile and AI providers

The **Profile** tab (formerly Settings) holds:
- **About you:** your name and an optional "about me". The about-me text personalises suggestions and coaching and is only sent to your AI provider.
- **AI providers:** add keys for any of these:

| Provider | Default model | Live web search |
|---|---|---|
| Claude (Anthropic) | `claude-sonnet-5-5` | ✅ server web search |
| Gemini (Google) | `gemini-3.8-flash` | ✅ Google Search grounding |
| Grok (xAI) | `grok-4.7` | uses the app's live headlines |
| ChatGPT (OpenAI) | `gpt-6.2-astra` | uses the app's live headlines |
| DeepSeek | `deepseek-flash` | uses the app's live headlines |
| Mistral | `mistral-large-latest` | uses the app's live headlines |
| OpenRouter (many models) | `openrouter/auto` | uses the app's live headlines |
| Custom OpenAI-compatible (e.g. a local Ollama / LM Studio server) | you choose | uses the app's live headlines |

Model names and base URLs are editable. Choose a **preferred** provider; any other provider with a key becomes an automatic backup (you can turn this off). **Test connection** sends a tiny real request and reports success, model and latency. It doesn't just check that the key looks valid.

Every AI feature (Spark, Learn courses, Ask, Grow translations, scenarios, drill feedback, Ask Coach, Script Studio) goes through `ai/AiRouter.kt`. Providers without live search are told to rely on the supplied headlines and not to invent links.

## Project layout

```
app/src/main/java/app/talkspark/
├── data/        Models.kt (all enums + serializable models), Repository.kt (DataStore)
├── net/         Http, WeatherService, HolidayService, NewsService (RSS), ContextBuilder
├── engine/      TopicLibrary (templates), RuleEngine (scoring + assembly), SafetyFilter
├── ai/          AiRouter (multi-provider + fallback + test), ClaudeService, GeminiService, OpenAiCompatService (Grok/OpenAI/DeepSeek/Mistral/OpenRouter/custom), AiPayload, PromptBuilder
├── social/      SocialModels, Curriculum (45 lessons, 8 scenarios, 23 drills), SocialEngine, Languages, Executive, Storytelling, VocalAnalyzer, SocialRepository
├── media/       VoiceRecorder (16 kHz PCM capture, WAV, playback)
├── widget/      StreakWidget (home-screen widget)
├── learn/       LearnModels, CourseGenerator, WikiCourseBuilder, DiscoverDeck, Gamification, Narrator (TTS), InfographicRenderer, LearnRepository
└── ui/          MainViewModel, AppRoot (bottom nav), Components, theme/, screens/
```

To add your own lines, append to `TopicLibrary.all` with `o(...)` for openers, `f(...)` for follow-ups or `x(...)` for exits. Tag each line with situations, relationships, goals, formality and `Need`s (e.g. `Need.RAIN`, `Need.HOLIDAY`, `Need.INTEREST`). A line only shows when all its needs are met.

## Privacy

People, history, saved lines and the API key are stored only in the app's private DataStore (`allowBackup=false`). With AI on, the situation and recipient details you enter are sent to the provider you chose (Anthropic or Google). The keys are stored in plain app-private storage. That's fine for personal use, but move it to the Android Keystore or a backend proxy before distributing the app.
