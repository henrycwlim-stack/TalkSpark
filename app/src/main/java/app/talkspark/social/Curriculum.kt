package app.talkspark.social

import app.talkspark.learn.Challenge
import app.talkspark.learn.ChallengeType
import app.talkspark.social.Expr.HAPPY
import app.talkspark.social.Expr.NERVOUS
import app.talkspark.social.Expr.NEUTRAL
import app.talkspark.social.Expr.SURPRISED
import app.talkspark.social.Expr.THINKING
import app.talkspark.social.SceneKind.CAFE
import app.talkspark.social.SceneKind.DINNER
import app.talkspark.social.SceneKind.HOME
import app.talkspark.social.SceneKind.MEETING
import app.talkspark.social.SceneKind.OFFICE
import app.talkspark.social.SceneKind.PARK
import app.talkspark.social.SceneKind.PARTY
import app.talkspark.social.SceneKind.PHONE
import app.talkspark.social.SceneKind.STREET
import app.talkspark.social.SceneKind.TRAIN

/**
 * Built-in curriculum: 7 tracks × 5 story lessons plus 6 Executive Presence lessons, each built around one published study.
 * Findings are paraphrased conservatively; where results are debated, the lesson says so.
 */
object Curriculum {

    private fun s(scene: SceneKind, text: String, left: Expr = NEUTRAL, right: Expr = NEUTRAL, bubble: String = "") =
        StoryScene(text, scene, left, right, bubble)

    private fun q(prompt: String, vararg options: String, answer: Int = 0, why: String) =
        Challenge(ChallengeType.QUIZ, prompt, options.toList(), answer, explanation = why)

    private fun lesson(
        id: String, track: Track, title: String, study: String, finding: String,
        takeaway: String, practice: String, check: Challenge, vararg scenes: StoryScene
    ) = StoryLesson(id, track, title, study, finding, scenes.toList(), takeaway, practice, check)

    val lessons: List<StoryLesson> = listOf(
        // ============================================================ CONVERSATION FUNDAMENTALS
        lesson(
            "conv-followups", Track.CONVERSATION, "The power of the follow-up question",
            "Huang, Yeomans, Brooks, Minson & Gino (2017), Journal of Personality and Social Psychology",
            "Across online chats and speed dates, people who asked more questions — especially follow-up questions — were liked more by their partners.",
            "Follow-ups prove you were listening. They signal responsiveness: “I heard you, and I want more.” That's one of the strongest drivers of liking.",
            "In your next conversation, ask two follow-up questions before you share your own story.",
            q("Which question is a follow-up?", "“How was your weekend?”", "“Wait, you went hiking at 5am — what got you up that early?”", "“Do you like your job?”", answer = 1,
                why = "It builds on something they just said — that's what makes it a follow-up."),
            s(CAFE, "Maya meets Ben at a friend's birthday brunch. He mentions he just got back from Penang.", HAPPY, NEUTRAL, "I just got back from Penang."),
            s(CAFE, "Maya's first instinct is to talk about her own Penang trip. Instead, she asks: “What was the best thing you ate there?”", THINKING, HAPPY, "What was the best thing you ate?"),
            s(CAFE, "Ben lights up and tells a story about a char kway teow stall. Maya asks another follow-up. Ten minutes later, Ben says it's the best chat he's had all day.", HAPPY, HAPPY)
        ),
        lesson(
            "conv-likinggap", Track.CONVERSATION, "They liked you more than you think",
            "Boothby, Cooney, Sandstrom & Clark (2018), Psychological Science",
            "After conversations with new people, participants consistently underestimated how much their partner liked them and enjoyed their company — a “liking gap”.",
            "We replay our own awkward moments, but the other person barely noticed them. They were busy worrying about theirs.",
            "After your next conversation, assume it went better than you think — and send a short “great talking to you” message.",
            q("What is the “liking gap”?", "People overestimate how much others like them", "People underestimate how much others like them after a chat", "People like those who talk more", answer = 1,
                why = "Participants consistently underestimated how much their partners liked them."),
            s(OFFICE, "Arjun chats with a new colleague, Lin, in the pantry for five minutes.", NERVOUS, HAPPY, "So you're on the data team?"),
            s(HOME, "That night Arjun replays it: “I talked too much. She must think I'm weird.”", NERVOUS),
            s(OFFICE, "Next morning, Lin waves him over: “Arjun! Lunch today? You were fun yesterday.”", SURPRISED, HAPPY, "Lunch today?")
        ),
        lesson(
            "conv-deeper", Track.CONVERSATION, "Go one level deeper",
            "Kardas, Kumar & Epley (2022), Journal of Personality and Social Psychology — “Overly shallow?”",
            "Strangers expected deep conversations to be more awkward and less enjoyable than they really were; deeper talks created more connection and happiness than shallow ones.",
            "People are more interested in your inner life than you assume. A slightly deeper question is a gift, not an intrusion.",
            "Ask one deeper question today, like “What's something you're looking forward to this year?”",
            q("What did people get wrong about deep conversations with strangers?", "They expected them to be more awkward than they were", "They expected them to be shorter", "They expected them to be about work", answer = 0,
                why = "Deep conversations felt less awkward and more connecting than people predicted."),
            s(PARTY, "At a networking mixer, Priya and Tom have covered jobs and the weather. The chat is fading.", NEUTRAL, NEUTRAL, "…so yeah, busy week."),
            s(PARTY, "Priya takes a small risk: “What's something you're really looking forward to this year?”", THINKING, SURPRISED, "What are you looking forward to?"),
            s(PARTY, "Tom pauses, then talks about learning to sail with his dad. They swap numbers before the night ends.", HAPPY, HAPPY)
        ),
        lesson(
            "conv-strangers", Track.CONVERSATION, "Talk to the stranger",
            "Epley & Schroeder (2014), Journal of Experimental Psychology: General — “Mistakenly seeking solitude”",
            "Commuters asked to talk to a stranger on their train or bus reported a more pleasant ride than those asked to sit in solitude — even though most predicted the opposite.",
            "We assume strangers don't want to talk. Most are happy to — and a tiny connection lifts both people's mood.",
            "Say hello and one friendly sentence to a stranger today — the barista, someone in the queue, or your driver.",
            q("Commuters who talked to a stranger…", "Had a less pleasant commute", "Had a more pleasant commute than they predicted", "Felt no difference", answer = 1,
                why = "Talking to strangers was more pleasant than people expected."),
            s(TRAIN, "Daniel takes the same MRT every morning, earphones in, eyes down.", NEUTRAL, NEUTRAL),
            s(TRAIN, "One day the person beside him is reading a book he loved. He says, “Is that the one with the twist at the end? No spoilers!”", HAPPY, SURPRISED, "No spoilers!"),
            s(TRAIN, "They laugh and chat for three stops. Daniel walks into work smiling.", HAPPY, HAPPY)
        ),
        lesson(
            "conv-goodnews", Track.CONVERSATION, "Celebrate their good news",
            "Gable, Reis, Impett & Asher (2004), Journal of Personality and Social Psychology",
            "How partners responded to each other's good news mattered: enthusiastic, engaged (“active-constructive”) responses were linked to better relationship well-being; muted or deflating responses were not.",
            "Sharing good news is a bid for connection. Meeting it with genuine excitement and a question doubles the joy.",
            "Next time someone shares good news, respond with enthusiasm plus a question: “That's amazing — how did you find out?”",
            q("Your friend says “I got the promotion!” Which reply is active-constructive?", "“Nice.”", "“Wow, congrats! How did they tell you?”", "“More work for you, then.”", answer = 1,
                why = "Enthusiasm plus curiosity is the active-constructive style."),
            s(CAFE, "Siti tells her friend Jun she's finally been accepted into a pottery residency.", HAPPY, NEUTRAL, "I got in!"),
            s(CAFE, "Jun puts her phone down: “No way! That's huge — when do you start? What will you make first?”", HAPPY, HAPPY, "That's huge — when do you start?"),
            s(CAFE, "Siti talks for twenty minutes. Later she tells her sister Jun is the first person she'll call next time.", HAPPY, HAPPY)
        ),

        // ============================================================ CHARISMA
        lesson(
            "cha-thinslices", Track.CHARISMA, "The first thirty seconds",
            "Ambady & Rosenthal (1993), Journal of Personality and Social Psychology — “Half a minute”",
            "Strangers who watched silent video clips of teachers — under 30 seconds long — formed impressions that closely matched the teachers' end-of-semester student ratings.",
            "People read warmth and confidence from tiny nonverbal cues almost instantly. You can't skip the first impression, but you can shape it.",
            "In the first five seconds of your next meeting: eye contact, a real smile, and an open posture before you say a word.",
            q("In the study, impressions formed from very short silent clips…", "Were random", "Closely matched later student ratings", "Were the opposite of later ratings", answer = 1,
                why = "Thin slices of behaviour predicted end-of-semester evaluations."),
            s(MEETING, "Hana walks into a client meeting looking at her phone, shoulders hunched.", NERVOUS, NEUTRAL),
            s(MEETING, "Next time she pauses at the door, looks up, smiles and says, “Great to finally meet you.”", HAPPY, HAPPY, "Great to finally meet you!"),
            s(MEETING, "Same slides, same pitch — but the room feels warmer from the start.", HAPPY, HAPPY)
        ),
        lesson(
            "cha-warmth", Track.CHARISMA, "Warmth before competence",
            "Fiske, Cuddy & Glick (2007), Trends in Cognitive Sciences",
            "People judge others on two core dimensions — warmth and competence. Warmth is judged first and carries heavy weight in how we feel about someone.",
            "Before people care how capable you are, they want to know you're on their side. Lead with interest and kindness, then show expertise.",
            "In your next interaction, show warmth first — a genuine question about them — before you talk about what you know.",
            q("According to the warmth–competence model, which is usually judged first?", "Competence", "Warmth", "Status", answer = 1,
                why = "Warmth judgments come first and weigh heavily."),
            s(OFFICE, "New team lead Marcus opens his first meeting with a slide of his credentials.", NEUTRAL, NEUTRAL),
            s(OFFICE, "His teammate Zoe opens hers differently: “Before we start — how's everyone holding up after the launch?”", HAPPY, SURPRISED, "How's everyone holding up?"),
            s(OFFICE, "People open up to Zoe. Later, when she shares her expertise, they're already listening.", HAPPY, HAPPY)
        ),
        lesson(
            "cha-pratfall", Track.CHARISMA, "The pratfall effect",
            "Aronson, Willerman & Floyd (1966), Psychonomic Science",
            "Listeners rated a highly competent quiz contestant as more likeable after he clumsily spilled coffee; the same blunder made an average contestant less appealing.",
            "Small, human mistakes make capable people relatable. Owning them lightly reads as confidence; hiding them reads as insecurity.",
            "Next time you make a small mistake today, own it with a smile instead of covering it up.",
            q("In the pratfall study, spilling coffee made the highly competent person…", "Less likeable", "More likeable", "Seem less competent", answer = 1,
                why = "For people already seen as competent, a small blunder increased likeability."),
            s(MEETING, "Ravi is presenting to senior leaders when his clicker skips three slides.", SURPRISED, NEUTRAL),
            s(MEETING, "He laughs: “Apparently my clicker is more excited than I am. Let me go back.”", HAPPY, HAPPY, "My clicker is excited."),
            s(MEETING, "The room relaxes. Afterwards, a director says it was the most human pitch she'd seen all quarter.", HAPPY, HAPPY)
        ),
        lesson(
            "cha-chameleon", Track.CHARISMA, "The chameleon effect",
            "Chartrand & Bargh (1999), Journal of Personality and Social Psychology",
            "People whose posture and mannerisms were subtly mirrored by a partner liked that partner more and felt the interaction went more smoothly.",
            "Matching someone's energy signals “we're in sync”. The key word is subtle — obvious copying backfires.",
            "In your next chat, gently match the other person's pace and energy — slower with a calm person, livelier with an excited one.",
            q("What's the right way to use the chameleon effect?", "Copy every gesture immediately", "Subtly match their pace and energy", "Do the opposite of what they do", answer = 1,
                why = "Subtle, natural matching builds rapport; obvious mimicry feels odd."),
            s(CAFE, "Ivy's friend Noah is speaking slowly and quietly about a tough week.", NEUTRAL, NERVOUS),
            s(CAFE, "Ivy notices she's talking fast and loud. She slows down, softens her voice and leans in.", THINKING, NERVOUS),
            s(CAFE, "Noah exhales and keeps talking. “Thanks for getting it,” he says.", HAPPY, HAPPY, "Thanks for getting it.")
        ),
        lesson(
            "cha-namerecall", Track.CHARISMA, "Remember their name",
            "Howard, Gengler & Jain (1995), Journal of Consumer Research — “What's in a name?”",
            "When a person remembered someone's name after a brief earlier meeting, the other person felt complimented — and was more likely to agree to a later request.",
            "Remembering a name says “you mattered enough to stick”. It's one of the cheapest, most powerful compliments there is.",
            "When you meet someone today, repeat their name once (“Nice to meet you, Aisyah”) and use it again when you say goodbye.",
            q("Why does remembering someone's name work?", "It feels like a compliment", "It shows you have a good memory", "It makes conversations shorter", answer = 0,
                why = "Being remembered signals that you matter — a subtle compliment."),
            s(PARTY, "At a wedding dinner, Kenji meets four people in two minutes and forgets every name.", NERVOUS, HAPPY),
            s(PARTY, "At the next table, he tries a trick: “Nice to meet you, Farah — Farah like the singer?”", HAPPY, HAPPY, "Nice to meet you, Farah!"),
            s(PARTY, "When he leaves, he says “Bye, Farah!” She beams and adds him on Instagram.", HAPPY, HAPPY)
        ),

        // ============================================================ MAKING FRIENDS
        lesson(
            "fr-hours", Track.FRIENDS, "Friendship is built in hours",
            "Hall (2019), Journal of Social and Personal Relationships — “How many hours does it take to make a friend?”",
            "Adults reported needing roughly 50 hours together to go from acquaintance to casual friend, about 90 hours to become friends, and over 200 hours to become close friends.",
            "Friendship isn't luck or chemistry alone — it's time spent together. You have to invest the hours, deliberately.",
            "Invite someone you enjoy to a second hangout this week. Put a date on it.",
            q("Roughly how many hours did it take to move from acquaintance to casual friend?", "About 5", "About 50", "About 500", answer = 1,
                why = "Hall estimated around 50 hours for a casual friendship."),
            s(PARK, "Nur and Chloe have chatted at the same yoga class for months, but only ever in the studio.", HAPPY, HAPPY),
            s(PARK, "Nur finally asks: “Want to grab breakfast after class on Saturday?”", NERVOUS, SURPRISED, "Breakfast on Saturday?"),
            s(CAFE, "Breakfast becomes a weekly thing. By winter, they're planning a trip together.", HAPPY, HAPPY)
        ),
        lesson(
            "fr-proximity", Track.FRIENDS, "Be a regular",
            "Festinger, Schachter & Back (1950) — the MIT Westgate housing study",
            "In a student housing complex, people were far more likely to become friends with neighbours who lived closest to them or crossed paths with them most.",
            "Repeated, casual contact breeds familiarity, and familiarity breeds liking. Being a regular does a lot of the work for you.",
            "Pick one place — a café, a class, a club — and show up at the same time each week.",
            q("What predicted friendship in the housing study?", "Shared hobbies", "Physical closeness and crossing paths", "Similar grades", answer = 1,
                why = "Proximity and frequent contact strongly predicted who became friends."),
            s(STREET, "Lucas moves to a new neighbourhood and knows no one.", NERVOUS),
            s(CAFE, "He starts getting kopi at the same coffee shop at 8am every weekday.", NEUTRAL, NEUTRAL, "The usual, uncle?"),
            s(CAFE, "Within a month he knows the owner, two regulars and their dogs. One invites him to a Sunday football game.", HAPPY, HAPPY)
        ),
        lesson(
            "fr-36questions", Track.FRIENDS, "Escalating self-disclosure",
            "Aron, Melinat, Aron, Vallone & Bator (1997), Personality and Social Psychology Bulletin",
            "Pairs of strangers who took turns answering gradually more personal questions for 45 minutes felt much closer afterwards than pairs who stuck to small-talk questions.",
            "Closeness grows through reciprocal, gradually deepening sharing — you go a little deeper, they match, and you both step forward.",
            "Share something a little more personal than usual today, then invite the other person to do the same.",
            q("What made pairs feel closest in the study?", "Talking about the weather", "Taking turns with progressively more personal questions", "Sitting in silence", answer = 1,
                why = "Reciprocal, escalating self-disclosure built closeness."),
            s(CAFE, "Ethan and Mei have been work friends for a year, but only talk about projects.", NEUTRAL, NEUTRAL),
            s(CAFE, "Over lunch, Ethan admits he's nervous about his dad's health. Then he asks, “What's been weighing on you lately?”", THINKING, SURPRISED, "What's been on your mind?"),
            s(CAFE, "Mei opens up too. Walking back, they both feel like real friends for the first time.", HAPPY, HAPPY)
        ),
        lesson(
            "fr-assumeliked", Track.FRIENDS, "Assume they like you",
            "Curtis & Miller (1986), Journal of Personality and Social Psychology",
            "People who were led to believe a new partner liked them disclosed more, disagreed less and had a warmer tone — and their partner actually ended up liking them more.",
            "Expectations are self-fulfilling. If you assume acceptance, you act warmly, and warmth invites liking back.",
            "Walk into your next social situation assuming people already like you. Notice how you act differently.",
            q("People who believed their partner liked them…", "Became colder", "Behaved more warmly — and were liked more", "Talked less", answer = 1,
                why = "The belief changed their behaviour, which changed the outcome."),
            s(PARTY, "Amara arrives at a party thinking, “Nobody here wants to talk to me.” She stands by the wall.", NERVOUS),
            s(PARTY, "She tries a different story: “These people are probably glad I came.” She smiles and joins a group.", HAPPY, HAPPY, "Mind if I join?"),
            s(PARTY, "The group widens to let her in. Someone says, “Oh good, we needed a tiebreaker!”", HAPPY, HAPPY)
        ),
        lesson(
            "fr-reachout", Track.FRIENDS, "Reach out — it's appreciated more than you think",
            "Liu, Rim, Min & Min (2023), Journal of Personality and Social Psychology — “The surprise of reaching out”",
            "Across many experiments, people consistently underestimated how much someone would appreciate a simple “thinking of you” message from them — especially when it was unexpected.",
            "The person receiving your message focuses on the pleasant surprise, not on how long it's been. Your hesitation is mostly in your head.",
            "Message one friend you haven't spoken to in a while: “Saw this and thought of you — how are you?”",
            q("What did people underestimate?", "How busy others are", "How much others appreciate being reached out to", "How long messages should be", answer = 1,
                why = "Recipients appreciated reach-outs more than senders predicted."),
            s(PHONE, "Omar sees a meme that reminds him of his university friend Dev. They haven't talked in two years.", THINKING, NEUTRAL),
            s(PHONE, "He almost doesn't send it — “it's been too long”. Then he does: “This is so us. How are you?”", NERVOUS, NEUTRAL, "This is so us 😂 How are you?"),
            s(PHONE, "Dev replies in minutes: “OMAR! I was literally thinking about you last week. Call this weekend?”", HAPPY, HAPPY, "OMAR! Call this weekend?")
        ),

        // ============================================================ WORKPLACE
        lesson(
            "wk-psychsafety", Track.WORKPLACE, "Make it safe to speak up",
            "Edmondson (1999), Administrative Science Quarterly",
            "Teams with higher psychological safety — a shared belief that it's safe to take interpersonal risks — engaged in more learning behaviour, like asking questions and admitting mistakes, which supported better performance.",
            "People only share bad news and half-formed ideas when they won't be punished for it. Leaders and peers build that safety in small moments.",
            "In your next meeting, ask “What am I missing?” — and thank whoever answers, even if it's critical.",
            q("Psychologically safe teams were more likely to…", "Avoid mistakes entirely", "Ask questions and admit errors", "Have shorter meetings", answer = 1,
                why = "Safety enabled learning behaviours like speaking up about errors."),
            s(MEETING, "A junior analyst, Yuki, spots an error in the project plan but stays quiet.", NERVOUS, NEUTRAL),
            s(MEETING, "Her manager Sofia ends the meeting differently today: “What am I missing? Seriously — poke holes.”", NERVOUS, HAPPY, "What am I missing?"),
            s(MEETING, "Yuki speaks up. Sofia says, “Great catch, thank you.” Next week, three people raise risks.", HAPPY, HAPPY)
        ),
        lesson(
            "wk-thanks", Track.WORKPLACE, "A little thanks goes a long way",
            "Grant & Gino (2010), Journal of Personality and Social Psychology",
            "Being thanked made people feel socially valued and more willing to help again. In one field study, university fundraisers who received a thank-you from their director made noticeably more calls the following week.",
            "Gratitude tells people their effort mattered to a real person. That feeling of being valued fuels more effort and more helping.",
            "Thank one colleague today for something specific: “Thanks for catching that bug — it saved my demo.”",
            q("Why did thanks increase helping in the studies?", "People felt socially valued", "People got paid more", "People felt guilty", answer = 0,
                why = "Feeling socially valued was the key mechanism."),
            s(OFFICE, "Jun stays late to fix a spreadsheet for his team lead, Grace. She says nothing.", NEUTRAL, NEUTRAL),
            s(OFFICE, "The next day Grace stops by: “Thank you for last night — that fix saved the board deck.”", SURPRISED, HAPPY, "Thank you — that saved us."),
            s(OFFICE, "Jun feels seen. When Grace needs help again, he volunteers before she asks.", HAPPY, HAPPY)
        ),
        lesson(
            "wk-because", Track.WORKPLACE, "The power of “because”",
            "Langer, Blank & Chanowitz (1978), Journal of Personality and Social Psychology",
            "People asking to cut in line at a photocopier got far more agreement when they gave a reason — even a weak one like “because I have to make copies” — for a small request.",
            "Reasons make requests feel legitimate and respectful. For bigger asks, the reason needs to be real — but always give one.",
            "When you ask for something today, add a genuine reason: “Could you review this by 3pm, because the client call is at 4?”",
            q("What boosted agreement in the copier study?", "Asking louder", "Giving a reason with the request", "Offering money", answer = 1,
                why = "Adding a “because” raised compliance for small requests."),
            s(OFFICE, "Ivy emails a colleague: “Can you send me the numbers?” No reply all day.", NEUTRAL, NEUTRAL),
            s(OFFICE, "She tries again: “Could you send the Q3 numbers by noon? I'm presenting them to finance at 2.”", THINKING, NEUTRAL, "…because I'm presenting at 2."),
            s(OFFICE, "The numbers arrive at 11:40 with a “good luck!”", HAPPY, HAPPY)
        ),
        lesson(
            "wk-wisefeedback", Track.WORKPLACE, "Wise feedback",
            "Yeager, Purdie-Vaughns, Garcia et al. (2014), Journal of Experimental Psychology: General",
            "Students who received critical feedback with a short note — “I'm giving you these comments because I have very high expectations and I know that you can reach them” — were much more likely to revise their work.",
            "Criticism lands when people trust your motives. Pair high standards with explicit belief in the person.",
            "When you give feedback today, say why: your high standard, and your confidence they can meet it.",
            q("What made critical feedback more effective?", "Making it anonymous", "Stating high standards and belief in the person", "Keeping it very short", answer = 1,
                why = "The ‘wise feedback’ note signalled high standards plus confidence."),
            s(OFFICE, "Marcus reviews his intern's report. It needs a lot of work.", THINKING, NERVOUS),
            s(OFFICE, "He writes: “I'm being picky because I think this could be really strong, and I know you can get it there.”", HAPPY, SURPRISED, "I know you can get it there."),
            s(OFFICE, "The intern rewrites it twice, unprompted. The final version goes to the client.", HAPPY, HAPPY)
        ),
        lesson(
            "wk-askadvice", Track.WORKPLACE, "Ask for advice",
            "Brooks, Gino & Schweitzer (2015), Management Science — “Smart people ask for (good) advice”",
            "Contrary to people's fears, asking for advice made advice-seekers look more competent, not less — particularly when the task was difficult and they asked the advisor directly.",
            "Asking for advice flatters the advisor and shows you're thoughtful. It also builds relationships across the organisation.",
            "Ask one colleague for advice on something you're genuinely working on: “You've done this before — how would you approach it?”",
            q("Asking for advice tended to make people look…", "Less competent", "More competent", "Lazy", answer = 1,
                why = "Advice seekers were seen as more competent, especially on hard tasks."),
            s(OFFICE, "Nur is stuck on her first audit plan and worried asking will make her look junior.", NERVOUS),
            s(OFFICE, "She asks a senior auditor: “You've planned these before — what would you check first?”", THINKING, HAPPY, "What would you check first?"),
            s(OFFICE, "He gives her 20 minutes of gold — and later recommends her for a bigger project.", HAPPY, HAPPY)
        ),

        // ============================================================ DATING
        lesson(
            "dt-questions", Track.DATING, "Curious daters get second dates",
            "Huang, Yeomans, Brooks, Minson & Gino (2017), Journal of Personality and Social Psychology",
            "In a speed-dating study, people who asked more follow-up questions were more likely to get a second date.",
            "Curiosity is attractive. Follow-ups make your date feel interesting — and people are drawn to those who make them feel that way.",
            "On your next date or chat, ask at least two follow-up questions about something they care about.",
            q("In speed dating, asking more follow-up questions…", "Hurt your chances", "Was linked to more second dates", "Made no difference", answer = 1,
                why = "Follow-up question askers got more second-date interest."),
            s(DINNER, "On a first date, Zoe talks about her new job for most of dinner.", HAPPY, NEUTRAL),
            s(DINNER, "Next date she catches herself, and asks: “You mentioned you play in a band — what's your favourite song to play live?”", THINKING, HAPPY, "What's your favourite song to play?"),
            s(DINNER, "His face lights up. They stay until the restaurant closes.", HAPPY, HAPPY)
        ),
        lesson(
            "dt-selective", Track.DATING, "Specific interest beats general charm",
            "Eastwick, Finkel, Mochon & Ariely (2007), Psychological Science",
            "Speed daters who liked almost everyone were liked less in return; being liked uniquely — more than that person liked others — predicted reciprocal attraction.",
            "Generic flattery feels cheap. Specific interest — “I liked how you talked about your grandma” — feels real.",
            "Make your interest specific: tell someone one particular thing you enjoyed about talking with them.",
            q("Which tends to spark reciprocal attraction?", "Liking everyone equally", "Showing specific, selective interest", "Playing it cool with everyone", answer = 1,
                why = "Unique liking was reciprocated; indiscriminate liking was not."),
            s(PHONE, "Ben matches with ten people and sends each the same “hey cutie”.", NEUTRAL, NEUTRAL, "hey cutie"),
            s(PHONE, "He tries something different: “You climbed Kinabalu? That's my dream — how was the summit at sunrise?”", THINKING, SURPRISED),
            s(PHONE, "She replies with a long story and a photo. They meet the following week.", HAPPY, HAPPY)
        ),
        lesson(
            "dt-bridge", Track.DATING, "Shared excitement",
            "Dutton & Aron (1974), Journal of Personality and Social Psychology — the suspension bridge study",
            "Men interviewed on a high, wobbly suspension bridge were more likely to call the female interviewer later than men on a low, stable bridge. Researchers argued arousal can be read as attraction — though the effect has been debated and doesn't always replicate.",
            "Shared excitement may help, and it certainly makes memorable dates. Treat it as a nudge, not a trick.",
            "Suggest a date with a little shared excitement — a climbing wall, a comedy show, a night market you've never tried.",
            q("What's a fair takeaway from the bridge study?", "Fear guarantees attraction", "Shared excitement may boost attraction, but evidence is mixed", "Never go on bridges", answer = 1,
                why = "It's an influential but debated finding — a nudge, not a rule."),
            s(DINNER, "Ravi's first dates are always the same quiet dinner.", NEUTRAL, NEUTRAL),
            s(PARK, "This time he suggests the treetop walk at MacRitchie. They laugh nervously on the swaying bridge.", SURPRISED, HAPPY, "Don't look down!"),
            s(PARK, "Afterwards, over iced drinks, they're still buzzing — and talking about the next adventure.", HAPPY, HAPPY)
        ),
        lesson(
            "dt-similarity", Track.DATING, "Find the common ground",
            "Montoya, Horton & Kirchner (2008), Journal of Social and Personal Relationships (meta-analysis)",
            "Across many studies, similarity predicted attraction — and perceived similarity (feeling alike) was an especially strong predictor.",
            "Feeling “we're alike” creates ease and trust. You don't need to share everything — you need to notice and name what you do share.",
            "Look for one genuine thing you have in common with someone today and say it out loud.",
            q("Which was an especially strong predictor of attraction?", "Height", "Perceived similarity", "Income", answer = 1,
                why = "Feeling similar strongly predicted attraction."),
            s(CAFE, "Mei and Lucas sit through an awkward coffee — different jobs, different hometowns.", NERVOUS, NERVOUS),
            s(CAFE, "Then Lucas mentions he's the eldest of four. Mei laughs: “Me too! So you were also the unpaid babysitter?”", SURPRISED, HAPPY, "Me too!"),
            s(CAFE, "They swap eldest-child stories for an hour. The awkwardness is gone.", HAPPY, HAPPY)
        ),
        lesson(
            "dt-responsive", Track.DATING, "Make them feel understood",
            "Reis & Shaver (1988) — the interpersonal process model of intimacy",
            "Intimacy grows when one person shares something and the other responds in a way that makes them feel understood, validated and cared for.",
            "Feeling understood is deeply attractive. Reflecting back what you heard shows you get them.",
            "In your next conversation, reflect before you react: “So it sounds like that was really frustrating?”",
            q("According to the intimacy model, what builds closeness?", "Giving advice quickly", "Responses that make the person feel understood and cared for", "Changing the subject", answer = 1,
                why = "Perceived responsiveness is at the heart of intimacy."),
            s(DINNER, "Chloe tells her date about a stressful week caring for her mum.", NERVOUS, NEUTRAL),
            s(DINNER, "Instead of jumping to advice, he says, “That sounds exhausting — you've been holding a lot.”", NERVOUS, THINKING, "That sounds exhausting."),
            s(DINNER, "Chloe relaxes. Later she tells a friend, “He actually listened.”", HAPPY, HAPPY)
        ),

        // ============================================================ DATING FOR WOMEN
        lesson(
            "dw-signals", Track.DATING_WOMEN, "Signalling interest",
            "Moore (1985), Ethology and Sociobiology — “Nonverbal courtship patterns in women”",
            "Observing women in social settings, Moore catalogued dozens of nonverbal behaviours — glances, smiles, laughter, leaning in — used to signal interest. Women who signalled more were approached more often.",
            "Much of what looks like ‘being approached’ starts with an invitation. A held glance and a smile are an easy, low-risk first move.",
            "If you notice someone you'd like to meet, hold eye contact a beat longer and smile — or simply say hello first.",
            q("In Moore's observations, women who signalled more interest…", "Were approached less", "Were approached more often", "Were ignored", answer = 1,
                why = "Signalling frequency predicted being approached."),
            s(PARTY, "Hana notices someone interesting across the room but waits, hoping he'll come over.", THINKING, NEUTRAL),
            s(PARTY, "She catches his eye, holds it for a second and smiles.", HAPPY, SURPRISED),
            s(PARTY, "Two minutes later he's beside her: “I'm Kenji — I had to come say hi.”", HAPPY, HAPPY, "I had to come say hi.")
        ),
        lesson(
            "dw-uncertainty", Track.DATING_WOMEN, "Let interest unfold",
            "Whitchurch, Wilson & Gilbert (2011), Psychological Science",
            "Women who weren't sure how much men (who had viewed their profiles) liked them thought about those men more and were more attracted to them than when told the men liked them a lot.",
            "A little uncertainty keeps people curious. That doesn't mean games — just don't rush to reveal everything at once.",
            "On your next date or chat, let the conversation breathe — leave some stories for next time.",
            q("What's the healthy takeaway from this study?", "Ignore people to seem mysterious", "Let interest unfold naturally rather than revealing everything at once", "Never show interest", answer = 1,
                why = "Uncertainty increased attraction, but kindness and honesty still matter."),
            s(DINNER, "On a first date, Farah shares her whole life story in an hour.", HAPPY, NEUTRAL),
            s(DINNER, "Next time she enjoys the moment, asks about him, and saves her favourite travel story.", HAPPY, HAPPY),
            s(PHONE, "He texts that night: “You still owe me the Iceland story. Saturday?”", HAPPY, NEUTRAL, "You owe me the Iceland story 😄")
        ),
        lesson(
            "dw-bids", Track.DATING_WOMEN, "Watch how they respond to bids",
            "Driver & Gottman (2004), Family Process — newlywed couples research",
            "Partners constantly make small ‘bids’ for attention and connection. In Gottman's lab, couples who turned toward these bids more often fared better; couples who later split had turned toward far fewer.",
            "How someone responds to small bids now — a comment, a joke, a story — is an early signal of how they'll treat you later.",
            "On your next date, share something small and notice: do they turn toward you, ignore it, or turn it back to themselves?",
            q("What is a ‘bid’?", "A dating app subscription", "A small attempt to get attention or connection", "Paying for dinner", answer = 1,
                why = "Bids are small moments of reaching out for connection."),
            s(DINNER, "Siti points out the restaurant's funny old jukebox. Her date keeps scrolling his phone.", HAPPY, NEUTRAL, "Look at that jukebox!"),
            s(PARK, "Weeks later, a different date. She mentions a bird on the railing; he turns and grins: “Is that a kingfisher?”", HAPPY, HAPPY, "Is that a kingfisher?"),
            s(PARK, "Siti realises what she's looking for: someone who turns toward her small moments.", HAPPY, HAPPY)
        ),
        lesson(
            "dw-novelty", Track.DATING_WOMEN, "Choose new over usual",
            "Aron, Norman, Aron, McKenna & Heyman (2000), Journal of Personality and Social Psychology",
            "Couples who did novel, mildly challenging activities together reported higher relationship quality than couples doing more mundane activities.",
            "New experiences create shared stories and a sense of growing together — the ‘self-expansion’ that makes relationships feel alive.",
            "Suggest a new activity for your next date or catch-up instead of the usual dinner.",
            q("Which kind of date did the research favour for bonding?", "The same routine every time", "Novel, mildly challenging activities", "Watching TV separately", answer = 1,
                why = "Novel shared activities were linked to higher relationship quality."),
            s(DINNER, "Ivy's third date is heading for another quiet dinner.", NEUTRAL, NEUTRAL),
            s(PARK, "She suggests a pottery class instead. They're both terrible at it.", HAPPY, SURPRISED, "Mine looks like a potato."),
            s(HOME, "Their lopsided mugs become an in-joke. Every coffee is a reminder of that night.", HAPPY, HAPPY)
        ),
        lesson(
            "dw-pacing", Track.DATING_WOMEN, "Pace your sharing",
            "Collins & Miller (1994), Psychological Bulletin (meta-analysis on self-disclosure and liking)",
            "People who disclose personal information tend to be liked more, people disclose more to those they like, and we like people more after disclosing to them — with gradual, appropriate disclosure working best.",
            "Openness builds closeness when it's reciprocal and paced. Match their level, then go one small step further.",
            "In your next conversation, match how open the other person is — then share one thing slightly more personal.",
            q("Which disclosure style tends to build liking?", "Sharing everything on the first date", "Gradual, reciprocal disclosure", "Never sharing anything personal", answer = 1,
                why = "Appropriate, reciprocal disclosure is linked to liking."),
            s(CAFE, "On a second date, Amara's match shares that he's close with his sister.", NEUTRAL, HAPPY, "My sister's my best friend."),
            s(CAFE, "Amara matches it, then goes a little further: her sister lives abroad and she misses her a lot.", THINKING, THINKING),
            s(CAFE, "He nods and shares how he felt when his sister moved out. The conversation deepens naturally.", HAPPY, HAPPY)
        ),

        // ============================================================ TEXTING & DMs
        lesson(
            "tx-period", Track.TEXTING, "The period problem",
            "Gunraj, Drumm-Hewitt, Dashow, Upadhyay & Klin (2016), Computers in Human Behavior",
            "Short text replies that ended with a period (like “Okay.”) were rated as less sincere than the same replies without one — an effect not found for handwritten notes.",
            "In texting, punctuation carries tone. Something neutral on paper can read as cold on a phone.",
            "Before you send an important text today, reread it for tone. Would a warmer word or an emoji help?",
            q("In the study, a one-word text ending in a period was seen as…", "More sincere", "Less sincere", "Funnier", answer = 1,
                why = "The period made short texts seem less sincere."),
            s(PHONE, "Jun asks his new friend if she wants to see a movie. She replies: “Sure.”", HAPPY, NEUTRAL, "Sure."),
            s(PHONE, "Jun spirals: “Is she annoyed?” Later he learns she was just typing quickly on the bus.", NERVOUS),
            s(PHONE, "Next time he invites someone, he writes: “Yay, can't wait! 🎬” and gets the same energy back.", HAPPY, HAPPY, "Yay, can't wait! 🎬")
        ),
        lesson(
            "tx-tone", Track.TEXTING, "Tone doesn't travel",
            "Kruger, Epley, Parker & Ng (2005), Journal of Personality and Social Psychology — “Egocentrism over e-mail”",
            "Senders were confident about 78% of their sarcastic or serious messages would be read correctly; over email, receivers got the tone right only about 56% of the time — barely better than chance.",
            "You hear your own tone in your head; the reader doesn't. Sarcasm and subtle jokes are the first casualties.",
            "If a message could be misread today, add context — or send a voice note instead.",
            q("How accurately did email readers detect intended tone?", "About 90%", "About 56% — near chance", "About 78%", answer = 1,
                why = "Readers were near chance, while senders expected ~78%."),
            s(PHONE, "Lin texts her colleague: “Great, another meeting. Love that for us.” She meant it as a joke.", HAPPY, NEUTRAL, "Great, another meeting."),
            s(OFFICE, "Her colleague thinks she's upset with him and avoids her all afternoon.", NEUTRAL, NERVOUS),
            s(PHONE, "Lin clears it up with a voice note, laughing. Lesson learnt: when in doubt, say it out loud.", HAPPY, HAPPY)
        ),
        lesson(
            "tx-call", Track.TEXTING, "Call, don't just text",
            "Kumar & Epley (2021), Journal of Experimental Psychology: General — “It's surprisingly nice to hear you”",
            "People expected that calling an old friend would feel more awkward than texting, but voice-based conversations created stronger bonds — without being more awkward.",
            "Your voice carries warmth and nuance that text can't. The awkwardness you fear mostly doesn't happen.",
            "Call — or send a voice note to — one person you'd normally just text.",
            q("Compared with texting, voice conversations…", "Felt far more awkward", "Created stronger bonds without being more awkward", "Were less enjoyable", answer = 1,
                why = "Voice built stronger connection, and the predicted awkwardness didn't materialise."),
            s(PHONE, "Noah and his old friend have traded memes for years but never actually talked.", NEUTRAL, NEUTRAL),
            s(PHONE, "On a whim, he hits call. His friend picks up: “Wait, is someone hurt?!” They both laugh.", NERVOUS, SURPRISED, "Is someone hurt?! 😂"),
            s(HOME, "They talk for an hour. “We should do this every month,” his friend says.", HAPPY, HAPPY)
        ),
        lesson(
            "tx-match", Track.TEXTING, "Match their style",
            "Ireland, Slatcher, Eastwick, Scissors, Finkel & Pennebaker (2011), Psychological Science",
            "Speed daters whose language styles matched were more likely to want to see each other again, and couples whose instant messages matched in style were more likely to still be together months later.",
            "Mirroring someone's message length and style signals you're on the same wavelength — the texting version of the chameleon effect.",
            "Look at your last chat: roughly match their message length and energy in your next reply.",
            q("Matching someone's language style was linked to…", "Less interest", "Greater interest and relationship stability", "Nothing at all", answer = 1,
                why = "Language style matching predicted mutual interest and staying together."),
            s(PHONE, "Ethan sends a match three long paragraphs. She replies with one short line each time.", HAPPY, NEUTRAL),
            s(PHONE, "He adjusts: shorter, lighter messages with one question at the end.", THINKING, NEUTRAL, "Haha same! Beach or mountains?"),
            s(PHONE, "Her replies get longer and quicker. Soon she suggests meeting up.", HAPPY, HAPPY, "Mountains! Hike Sunday?")
        ),
        lesson(
            "tx-gratitude", Track.TEXTING, "Send the thank-you",
            "Kumar & Epley (2018), Psychological Science — “Undervaluing gratitude”",
            "People who wrote gratitude messages underestimated how surprised and happy the recipients would feel, and overestimated how awkward it would be.",
            "A specific thank-you costs you a minute and can make someone's week. Your fear of awkwardness is mostly miscalibrated.",
            "Text someone a specific thank-you today: what they did, and how it helped you.",
            q("Gratitude writers tended to…", "Overestimate how happy recipients would be", "Underestimate how happy recipients would be", "Get it exactly right", answer = 1,
                why = "Writers undervalued the positive impact of their thanks."),
            s(PHONE, "Priya remembers a teacher who helped her through exams years ago.", THINKING),
            s(PHONE, "She sends a short message: “Your extra lessons got me through. I'm an engineer now — thank you.”", NERVOUS, NEUTRAL, "Thank you — truly."),
            s(PHONE, "Her old teacher replies: “You've made my whole year. I'm printing this.”", HAPPY, HAPPY, "You've made my whole year.")
        ),
        // ============================================================ EXECUTIVE PRESENCE
        lesson(
            "ex-bluf", Track.EXECUTIVE, "Bottom Line Up Front",
            "Nielsen (2006), Nielsen Norman Group eye-tracking study — BLUF is also the U.S. Army writing standard (AR 25-50)",
            "Eye-tracking showed people scan in an F-shaped pattern: they read the first lines carefully and skim the rest. Senior readers, short on time, behave the same way — whatever isn't up front often isn't read.",
            "Leaders decide on the first 30 seconds. Put the decision, status or ask first; background is there for anyone who wants it.",
            "Rewrite your next status update so the first sentence is the bottom line: decision, status or ask.",
            q("Which opening is BLUF?", "“As you know, the project began in March and…”", "“We'll hit the 1 May date; I need sign-off on the test plan by Thursday.”", "“There are several factors to consider…”", answer = 1,
                why = "It states the status and the ask immediately."),
            s(MEETING, "Ravi briefs the COO. He starts with the project history, the vendor, the team changes…", NERVOUS, THINKING, "So, back in March…"),
            s(MEETING, "Four minutes in, the COO interrupts: “Ravi — are we on track or not?”", SURPRISED, NERVOUS, "Are we on track or not?"),
            s(MEETING, "Next week he opens with: “We're on track for 1 May. One risk, and here's my ask.” The meeting takes six minutes.", HAPPY, HAPPY, "On track — one risk, one ask.")
        ),
        lesson(
            "ex-prep", Track.EXECUTIVE, "PREP: answer on your feet",
            "Shu & Carlson (2014), Journal of Marketing — “When three charms but four alarms”",
            "Persuasive messages peaked at three supporting claims; adding a fourth made audiences more sceptical. Tight structure beats piling on points.",
            "PREP (Point, Reason, Example, Point) gives impromptu answers a spine: one clear point, one strong reason, one piece of evidence — then land it again. It keeps you under the “four alarms” line.",
            "Next time someone asks your view in a meeting, pause for one breath and answer with Point–Reason–Example–Point.",
            q("What does the second ‘P’ in PREP stand for?", "Pause", "Point — restate your answer at the end", "Proof", answer = 1,
                why = "You close by restating your point, sharper, so it's what people remember."),
            s(MEETING, "The CFO turns to Mei: “Hire two analysts, or invest in automation?” Mei feels her mind go blank.", NERVOUS, THINKING, "Analysts or automation?"),
            s(MEETING, "She breathes, then: “Automation first. Because the bottleneck is reconciliation, not headcount.”", THINKING, NEUTRAL, "Automation first — here's why."),
            s(MEETING, "“Last quarter two analysts spent 60% of their time on it. So: automate now, review hiring in June.” The CFO nods: “Do it.”", HAPPY, HAPPY, "Do it.")
        ),
        lesson(
            "ex-tradeoff", Track.EXECUTIVE, "Name the trade-off",
            "Allen (1991), Western Journal of Speech Communication — meta-analysis of one- vs two-sided messages",
            "Two-sided messages that acknowledged the other side and then answered it were more persuasive than one-sided messages; two-sided messages that raised a downside without addressing it were less persuasive.",
            "Executives know every option has a cost. Naming the cost yourself — then explaining why it's worth paying — reads as judgement, not salesmanship.",
            "In your next proposal, include one sentence that starts “What we give up is…” and how you'll manage it.",
            q("Which trade-off framing is most persuasive according to the research?", "Only list the benefits", "Mention the downside and leave it", "Acknowledge the downside, then explain why it's worth it", answer = 2,
                why = "Refutational two-sided messages outperformed one-sided ones."),
            s(OFFICE, "Two teams pitch for the same budget. The first lists only benefits: “zero risk, huge upside”.", HAPPY, THINKING, "Zero risk!"),
            s(OFFICE, "Aisha pitches second: “Option A costs us two weeks. In exchange, we keep the client commitment. That's worth it, and here's how we'll recover the time.”", NEUTRAL, SURPRISED, "Here's what we give up."),
            s(OFFICE, "The director funds Aisha: “You're the one who actually thought it through.”", HAPPY, HAPPY)
        ),
        lesson(
            "ex-pivot", Track.EXECUTIVE, "The honest pivot",
            "Rogers & Norton (2011), Journal of Experimental Psychology: Applied — “The artful dodger”",
            "Listeners often failed to notice when a speaker answered a similar question instead of the one asked — but they did notice dodges to clearly unrelated questions, and posting the original question on screen made dodges easier to catch.",
            "Pivoting works when it's close to the question and honest. Answer the part you can, then bridge to the context that matters. Obvious evasion destroys trust — and audiences increasingly catch it.",
            "Prepare one tough question for your next meeting and practise: Acknowledge → answer what you can → Bridge → Message.",
            q("When is a pivot most likely to backfire?", "When you acknowledge the question first", "When you jump to an obviously unrelated topic", "When you give a specific example", answer = 1,
                why = "Dodges to unrelated topics were noticed and penalised."),
            s(MEETING, "At a town hall, someone asks: “Isn't this just another failed initiative like last year?” The room goes quiet.", NEUTRAL, NERVOUS, "Another failed initiative?"),
            s(MEETING, "Grace: “That's a fair challenge — last year's rollout did stall. What's different now is ownership and milestones.”", THINKING, SURPRISED, "Fair challenge — here's what's different."),
            s(MEETING, "“We've hit the first two milestones on time, and I'll share progress every month.” A few people nod; the next question is about timing, not trust.", HAPPY, HAPPY)
        ),
        lesson(
            "ex-powerless", Track.EXECUTIVE, "Language that signals gravitas",
            "Blankenship & Holtgraves (2005), Journal of Language and Social Psychology",
            "Messages containing ‘powerless’ language — hesitations, hedges and tag questions — made speakers seem less credible and their arguments less persuasive; hesitations had especially strong effects.",
            "Small words carry status. Swap “I think we should maybe…” for “I recommend…”, “Sorry to bother you” for “Thanks for your time”, and “Does that make sense?” for “What questions do you have?”.",
            "Today, catch yourself once using “just”, “I think” or “sorry” and restate the sentence without it.",
            q("Which version signals more gravitas?", "“I just think maybe we could sort of delay it?”", "“I recommend we delay by two weeks.”", "“Sorry, does delaying make sense?”", answer = 1,
                why = "No hedges, hesitations or tag questions — a clear recommendation."),
            s(OFFICE, "Kenji emails his director: “Sorry to bother you, I just think maybe we could look at the budget? Does that make sense?”", NERVOUS, NEUTRAL, "Sorry to bother you…"),
            s(OFFICE, "His mentor marks up the email: delete “sorry”, “just”, “maybe”, the question at the end.", THINKING, HAPPY),
            s(OFFICE, "New version: “I recommend moving 10% of Q3 budget to automation. Can we decide on Friday?” The director replies in ten minutes: “Agreed.”", HAPPY, HAPPY, "Agreed.")
        ),
        lesson(
            "ex-confidence", Track.EXECUTIVE, "Calibrated confidence",
            "Price & Stone (2004), Journal of Behavioral Decision Making",
            "People preferred advisors who expressed more confidence in their judgements and saw them as more knowledgeable. Other research shows overconfidence costs credibility once people see it was wrong — so the goal is confident and calibrated.",
            "State your view plainly, then put a number on the uncertainty: “I'm 80% confident we hit May.” That sounds decisive and honest at the same time.",
            "In your next forecast or estimate, replace “hopefully” with a confidence level and the condition that would change it.",
            q("Which sounds both decisive and credible?", "“Hopefully we'll make it.”", "“We'll definitely make it, 100%.”", "“I'm 80% confident we'll hit May; the risk is vendor testing.”", answer = 2,
                why = "A clear view plus an honest confidence level is calibrated confidence."),
            s(MEETING, "Asked if the system will be ready, Lucas says, “Hopefully, if nothing goes wrong…”", NERVOUS, THINKING, "Hopefully…"),
            s(MEETING, "His peer answers the next question: “80% confident for May. The one risk is vendor testing — I'll know by the 10th.”", HAPPY, SURPRISED, "80% confident — I'll know by the 10th."),
            s(MEETING, "The steering committee asks her to lead the next phase.", HAPPY, HAPPY)
        ),
        lesson(
            "ex-scr", Track.EXECUTIVE, "Situation–Complication–Resolution",
            "Minto (1987), The Pyramid Principle: Logic in Writing and Thinking",
            "Developed at McKinsey, the Pyramid Principle argues readers absorb ideas best top-down: start with the answer, supported by grouped arguments. Its standard introduction is Situation → Complication → Resolution — the baseline, what disrupted it, and what to do.",
            "Executives don't want the journey. One sentence of agreed baseline, then the urgent complication, then the decision. Everything else is backup.",
            "Rewrite the first paragraph of your next update as three sentences: Situation, “However…”, then the action and timeframe.",
            q("Which opening follows SCR?",
                "“In March we started reviewing controls, then we interviewed 14 teams…”",
                "“Controls met every benchmark last year. However, AI rollout has outpaced our review cycle. Moving to continuous assurance closes the gap in two quarters.”",
                "“There are several interesting findings to walk through today.”", answer = 1,
                why = "Baseline → disruption → resolution, without narrating how the work was done."),
            s(MEETING, "Priya opens her audit readout: “In March we kicked off fieldwork, then we sampled 40 controls, then…” Heads drop to phones.", NERVOUS, NEUTRAL, "In March we kicked off…"),
            s(OFFICE, "Her director rewrites slide one: Situation, Complication, Resolution. Nothing about the fieldwork.", THINKING, HAPPY),
            s(MEETING, "Next month: “AI deployment has outpaced our review cycle. I recommend continuous assurance, live in two quarters.” The CRO asks, “What do you need?”", HAPPY, SURPRISED, "What do you need?")
        ),
        lesson(
            "ex-abt", Track.EXECUTIVE, "And, But, Therefore",
            "Olson (2015), Houston, We Have a Narrative",
            "Scientist-turned-filmmaker Randy Olson observed that “and, and, and” delivery bores audiences, while the And–But–Therefore pattern — agreement, contradiction, consequence — carries the basic narrative structure of problem and solution.",
            "“And” sets context. “But” creates tension — the reason anyone should care. “Therefore” is the action. If your update has no “but”, there's no story.",
            "Before your next meeting, write your message as one ABT sentence and say it first.",
            q("What makes ABT persuasive?", "It lists every fact", "The “but” creates tension that the “therefore” resolves", "It avoids mentioning problems", answer = 1,
                why = "Tension is what turns information into a reason to act."),
            s(OFFICE, "Tom's update: “We did the migration, and we trained users, and we updated the docs, and…”", NEUTRAL, THINKING, "…and, and, and…"),
            s(OFFICE, "He tries ABT: “We've migrated 80% of workflows, but data handoffs still delay risk visibility by three weeks, so we're centralising intake in Q2.”", THINKING, SURPRISED),
            s(MEETING, "The COO interrupts: “Three weeks? What do you need to fix that?”", HAPPY, HAPPY, "What do you need?")
        ),
        lesson(
            "ex-dti", Track.EXECUTIVE, "One number, one story",
            "Small, Loewenstein & Slovic (2007), Organizational Behavior and Human Decision Processes",
            "People gave more to help a single identifiable child than in response to statistics about millions in need — and pairing the statistics with the child's story reduced giving compared with the story alone. Concrete examples move people in ways numbers alone don't.",
            "Data–Tension–Insight: pick ONE metric, contrast it with where it must be, then make it tangible with one real example. Don't drown the example in ten more numbers.",
            "Find the single metric that best shows your gap, and one real incident that illustrates it.",
            q("What makes a metric land with executives?", "Showing ten metrics so nothing is missed", "One metric, contrasted with the target, made tangible with one example", "Describing the methodology first", answer = 1,
                why = "A single number, a clear gap and a concrete case is memorable and actionable."),
            s(MEETING, "Wei's slide has 14 KPIs. The committee nods politely and moves on.", NERVOUS, NEUTRAL),
            s(OFFICE, "Her coach: “Which one number keeps you up at night?” — “Risk visibility lags 21 days. Our appetite is 5.”", THINKING, HAPPY),
            s(MEETING, "She adds one case: a mis-booked trade that sat unseen for 19 days. The budget is approved that afternoon.", HAPPY, HAPPY, "Approved.")
        ),
        lesson(
            "ex-inaction", Track.EXECUTIVE, "Frame the cost of inaction",
            "Kahneman & Tversky (1979), Econometrica — Prospect theory",
            "Prospect theory showed that losses loom larger than equivalent gains, and that how an outcome is framed changes choices. Later work debates how large loss aversion is in every setting, but framing effects are well replicated.",
            "Senior leaders weigh what they stand to lose. Show the cost of doing nothing next to the upside of acting — honestly quantified, never exaggerated.",
            "In your next proposal, add one line: “If we do nothing, by [date] we [quantified loss].”",
            q("Which line uses contrast and stakes well?", "“This would be nice to have.”",
                "“If we wait until Q4, our exposure grows by about 2 million; acting now caps it at 300 thousand.”",
                "“We should probably think about it.”", answer = 1,
                why = "It quantifies the cost of inaction and contrasts it with the cost of acting."),
            s(MEETING, "Ahmed asks for budget “to improve vendor oversight”. The CFO: “Maybe next year.”", NERVOUS, NEUTRAL, "Maybe next year."),
            s(OFFICE, "He reframes: twelve critical vendors unreviewed; one failure means a regulatory finding and up to 2 million in remediation.", THINKING, HAPPY),
            s(MEETING, "Second attempt: “Waiting a year costs more than acting now.” The CFO: “Let's do it this quarter.”", HAPPY, SURPRISED, "This quarter.")
        )
    )

    fun byTrack(track: Track) = lessons.filter { it.track == track }
    fun byId(id: String) = lessons.firstOrNull { it.id == id }

    // ============================================================ GUIDED SCENARIOS

    private fun c(text: String, quality: Int, feedback: String) = ScenarioChoice(text, feedback, quality)

    val scenarios: List<GuidedScenario> = listOf(
        GuidedScenario("sc-mixer", Track.CONVERSATION, "The networking mixer",
            "You're at an industry mixer holding a drink. A stranger stands next to you.", listOf(
                ScenarioNode("They smile and say:", "So… what do you do?", listOf(
                    c("I'm in audit at a bank. What about you?", 1, "Fine — clear and you hand it back. Adding a hook would make it easier to continue."),
                    c("I help a bank catch problems before regulators do — think detective, but with spreadsheets. What brings you here?", 2, "Great: a vivid one-liner gives them something to ask about, and you return the question."),
                    c("Oh, just boring finance stuff.", 0, "Selling yourself as boring closes the door. Give them something to grab onto.")), SceneKind.PARTY),
                ScenarioNode("They laugh:", "Detective with spreadsheets, I like that. I'm in product design — I just moved from Melbourne.", listOf(
                    c("Cool.", 0, "A dead end. Pick up one of the threads they offered."),
                    c("Melbourne! What's been the biggest surprise about living here?", 2, "Excellent follow-up — it builds on what they just shared and invites a story."),
                    c("I've been to Melbourne once, the coffee was great. Anyway, product design must be fun.", 1, "Okay, but you jumped between topics. Stay with one thread a little longer.")), SceneKind.PARTY),
                ScenarioNode("After a good chat, you need to move on.", "…and that's why I'll never take the 7am flight again.", listOf(
                    c("I'll let you mingle — really enjoyed this. Can I find you on LinkedIn?", 2, "Warm, clear exit with a next step. Perfect."),
                    c("*looks at phone* Oh — gotta go.", 0, "Abrupt exits feel like rejection. Signal you enjoyed it."),
                    c("Great chatting! I'm going to grab some food.", 1, "Polite enough — adding a way to reconnect would make it stronger.")), SceneKind.PARTY)
            )),
        GuidedScenario("sc-group", Track.CHARISMA, "Joining a group conversation",
            "At a friend's party, three people you don't know are laughing in a circle.", listOf(
                ScenarioNode("You approach. They're mid-story.", "…and then the durian fell right on his car!", listOf(
                    c("Interrupt: “Hi! I'm new here — what are you guys talking about?”", 0, "Interrupting a story mid-punchline puts people off. Wait for a natural pause."),
                    c("Stand at the edge, smile and laugh along, then join at the pause.", 2, "Exactly — signal interest nonverbally and enter at a natural break."),
                    c("Hover silently without reacting.", 1, "Being there is a start, but without warmth it reads as awkward. Smile and react.")), SceneKind.PARTY),
                ScenarioNode("Someone turns to include you.", "Sorry — we're being loud. I'm Jess.", listOf(
                    c("No, that story was amazing! I'm Alex — did the car survive the durian?", 2, "Warm, uses humour from the story and gives your name. Great entry."),
                    c("Hi.", 0, "Too minimal — give them something to work with."),
                    c("I'm Alex, I know Sam from work.", 1, "Good context — tying in the story too would make you part of the moment.")), SceneKind.PARTY),
                ScenarioNode("The group is chatting again. One person is quiet.", "(The quiet person is just nodding along.)", listOf(
                    c("Ignore them — focus on the loudest person.", 0, "Charismatic people make everyone feel included."),
                    c("Turn to them: “Have you ever had a fruit-related disaster?”", 2, "Lovely — inviting the quietest person in is a hallmark of warmth."),
                    c("Tell your own long story.", 1, "Fine, but keep it short and pass the spotlight.")), SceneKind.PARTY)
            )),
        GuidedScenario("sc-gymfriend", Track.FRIENDS, "From gym acquaintance to friend",
            "You've chatted with Sam at your spin class for weeks. Class just ended.", listOf(
                ScenarioNode("Sam wipes their bike down.", "That instructor was brutal today.", listOf(
                    c("Seriously! I'm grabbing a smoothie next door — want to come?", 2, "A low-pressure, immediate invite is the easiest way to add hours together."),
                    c("Yeah. See you next week.", 1, "Friendly, but nothing changes. Friendship needs time outside the usual context."),
                    c("I don't think she was that hard, honestly.", 0, "Disagreeing with a bonding moment misses the opportunity.")), SceneKind.PARK),
                ScenarioNode("At the smoothie bar.", "I've been meaning to try that new hiking trail at Bukit Timah, but never get around to it.", listOf(
                    c("Want to go together this weekend? I've wanted to try it too.", 2, "Turning a shared interest into a concrete plan builds friendship hours."),
                    c("You should!", 1, "Encouraging, but you missed the chance to make a plan."),
                    c("Hiking's not really my thing.", 0, "Fine to be honest, but suggest something you'd both enjoy.")), SceneKind.CAFE),
                ScenarioNode("After the hike, a week passes with no contact.", "(Your chat with Sam has gone quiet.)", listOf(
                    c("Wait for Sam to message first.", 0, "People underestimate how much a reach-out is appreciated — don't wait."),
                    c("Send a photo from the hike: “Same time next month? My legs have recovered 😄”", 2, "Reaching out with a shared memory and a plan keeps the friendship growing."),
                    c("Like one of Sam's posts.", 1, "Something, but a direct message builds more connection.")), SceneKind.PHONE)
            )),
        GuidedScenario("sc-behind", Track.WORKPLACE, "Behind on a deadline",
            "Your manager stops by your desk. Your report is two days behind.", listOf(
                ScenarioNode("Your manager asks:", "How's the risk report coming along?", listOf(
                    c("Almost done!", 0, "If it isn't true, you'll lose trust when it slips again."),
                    c("I'm behind — the data came in late. I can have a solid draft by Thursday. Does that work?", 2, "Honest, gives a reason and offers a concrete plan. Ideal."),
                    c("It's been crazy, so many things going on.", 1, "Relatable, but vague. Managers need a plan.")), SceneKind.OFFICE),
                ScenarioNode("Your manager nods.", "Thursday's fine. Anything blocking you?", listOf(
                    c("Could you nudge the data team? Because if they send the last file today I can hit Thursday.", 2, "Clear request with a reason — easy to say yes to."),
                    c("No, all good.", 1, "Fine, but if something is blocking you, say so now."),
                    c("The data team is useless, honestly.", 0, "Blaming colleagues erodes psychological safety. Focus on the fix.")), SceneKind.OFFICE),
                ScenarioNode("Thursday, you deliver. Your manager says:", "Thanks — this is really thorough.", listOf(
                    c("Thanks! And thank you for unblocking the data — that made the difference.", 2, "Returning specific thanks builds goodwill both ways."),
                    c("Finally done, ha.", 1, "Okay, but a chance to build the relationship was missed."),
                    c("It should have been done earlier, sorry, I'm terrible at this.", 0, "Over-apologising undercuts your good work. Own it confidently.")), SceneKind.OFFICE)
            )),
        GuidedScenario("sc-datelull", Track.DATING, "The first-date lull",
            "You're on a first coffee date. You've covered jobs and hometowns. Silence.", listOf(
                ScenarioNode("They stir their drink.", "So… yeah.", listOf(
                    c("What's something you're excited about lately — outside work?", 2, "A slightly deeper, positive question revives the conversation."),
                    c("So, how many siblings do you have?", 1, "Fine, but interview-style questions can feel like a checklist."),
                    c("Check your phone.", 0, "Signals disinterest — the lull is normal, lean in instead.")), SceneKind.CAFE),
                ScenarioNode("Their eyes light up.", "Honestly? I just started learning to make pasta from scratch. It's going terribly.", listOf(
                    c("Terribly how? What's the worst pasta disaster so far?", 2, "A playful follow-up — curious and fun."),
                    c("I don't really cook.", 0, "Shuts the thread. Stay curious even if it's not your thing."),
                    c("Nice, I love pasta.", 1, "Pleasant, but a follow-up would keep the energy going.")), SceneKind.CAFE),
                ScenarioNode("The date's going well. Time to wrap up.", "This was really fun.", listOf(
                    c("It really was. I'd love to try your pasta sometime — or we could take a class together?", 2, "Specific interest + a concrete next step. Perfect."),
                    c("Yeah, cool. Bye!", 0, "Leaves them unsure if you're interested."),
                    c("Same! Let's do it again sometime.", 1, "Positive, but vague. A specific idea is more convincing.")), SceneKind.CAFE)
            )),
        GuidedScenario("sc-boundary", Track.DATING_WOMEN, "Kind but clear",
            "You're on a second date. Your date has talked about himself for 40 minutes.", listOf(
                ScenarioNode("He keeps going.", "…and that's why my fantasy football team is the best in the league.", listOf(
                    c("Wait for him to notice.", 0, "He may not. You're allowed to steer the conversation."),
                    c("Ha — okay, my turn: guess what I did last weekend?", 2, "Playful and confident — you make a bid to share, which also shows how he responds."),
                    c("Mm-hmm.", 1, "Polite, but you're not getting what you need from the date.")), SceneKind.DINNER),
                ScenarioNode("He pauses.", "Oh — sorry! What did you do?", listOf(
                    c("Tell a short, fun story and see if he asks a follow-up.", 2, "Great — his response to your bid is useful information."),
                    c("Oh, nothing much.", 0, "Don't shrink — this is your chance."),
                    c("Tell a 20-minute story to make a point.", 1, "Understandable, but keep it balanced.")), SceneKind.DINNER),
                ScenarioNode("At the end, he asks for a third date. You're not feeling it.", "So… Saturday?", listOf(
                    c("Thanks — I've enjoyed meeting you, but I don't feel a romantic connection. I wish you the best.", 2, "Kind, clear and final. The most respectful option for both of you."),
                    c("Maybe! I'll let you know.", 1, "Avoids discomfort now, but creates confusion later."),
                    c("Stop replying to his messages.", 0, "Ghosting is common but hurtful; a short, kind message is better.")), SceneKind.DINNER)
            )),
        GuidedScenario("sc-dryreply", Track.TEXTING, "Reviving a dry chat",
            "You've been texting a new friend. Their replies are getting shorter.", listOf(
                ScenarioNode("Your last message was a long paragraph. They replied:", "haha nice", listOf(
                    c("Send another long paragraph.", 0, "Mismatched length can feel like pressure. Match their style."),
                    c("Short and playful: “Okay, important question — best hawker dish, go 🍜”", 2, "Matches their length, adds energy and a fun question."),
                    c("“Are you mad at me?”", 1, "Understandable, but short replies usually just mean busy.")), SceneKind.PHONE),
                ScenarioNode("They reply:", "char kway teow obviously. you?", listOf(
                    c("“Bold choice. Mine's laksa — there's a stall in Katong you have to try. This weekend?”", 2, "Shares, connects and turns texting into a plan."),
                    c("“ok”", 0, "Ends the momentum they just gave you."),
                    c("“Laksa!”", 1, "Fine, but a question or plan would keep it going.")), SceneKind.PHONE),
                ScenarioNode("They say they're busy this weekend.", "ahh can't this weekend sorry!", listOf(
                    c("“No worries! How about next Saturday?”", 2, "Easy-going and concrete — a reschedule is a good sign if they accept."),
                    c("“Fine.”", 0, "That period reads as cold. Keep it light."),
                    c("Don't reply.", 1, "Not terrible, but a friendly reschedule keeps the door open.")), SceneKind.PHONE)
            )),
        GuidedScenario("sc-board", Track.EXECUTIVE, "The board Q&A",
            "You've just presented a remediation plan to the board's risk committee. Questions begin.", listOf(
                ScenarioNode("The chair leans forward:", "Bottom line — are we going to close these findings by year-end?", listOf(
                    c("Well, there's a lot of context — the findings came from three different reviews, and…", 0, "Context first buries the answer. The chair asked for the bottom line."),
                    c("Yes for four of the five. The fifth needs a system change that lands in February; I'll explain the interim control.", 2, "BLUF: a direct answer, the exception, and what you'll cover next."),
                    c("I think so, hopefully, if everything goes to plan.", 1, "An answer, but the hedges undercut confidence. Give a clear view and a confidence level.")), SceneKind.MEETING),
                ScenarioNode("A director pushes back:", "We've heard 'year-end' before. Why should we believe you this time?", listOf(
                    c("That's a fair challenge. What's different is that each finding now has one accountable owner and a monthly checkpoint — and two are already closed.", 2, "Acknowledge, bridge to what's different, back it with evidence. A textbook honest pivot."),
                    c("With respect, that wasn't my team last time.", 0, "Defensive and deflecting blame. Even if true, it costs gravitas."),
                    c("We're very, very committed this time.", 1, "Commitment without evidence. Replace intensifiers with proof.")), SceneKind.MEETING),
                ScenarioNode("Another member asks:", "Could you finish the system change faster if we gave you more budget?", listOf(
                    c("Yes, probably, we'd find a way.", 0, "Agreeing without the trade-off sets you up to fail. Name the cost."),
                    c("Possibly — I'd need to check.", 1, "Honest, but give them something now and a date for the full answer."),
                    c("Partly. Another 150k brings it to January, not December, because vendor testing is the constraint. I recommend we keep February and strengthen the interim control instead.", 2, "Trade-off framing: what more money buys, what it doesn't, and a clear recommendation.")), SceneKind.MEETING)
            ))
    )

    // ============================================================ SPEAKING DRILLS

    val drills: List<SpeakingDrill> = listOf(
        SpeakingDrill("dr-whatdoyoudo", Track.CONVERSATION, "Answer “So what do you do?”",
            "Answer in a way that gives them a hook, then hand the question back.",
            "I help a bank catch problems before regulators do — basically a detective with spreadsheets. What about you?",
            15..45, listOf(DrillCheck.SPECIFIC, DrillCheck.ASK_QUESTION, DrillCheck.NO_FILLERS, DrillCheck.CONCISE)),
        SpeakingDrill("dr-followups", Track.CONVERSATION, "Three follow-ups",
            "Your friend says: “I went to a pottery class on Saturday.” Ask three questions, each building on the last.",
            "Oh fun, what did you make? Was it harder than it looks? Would you go again?",
            12..50, listOf(DrillCheck.ASK_QUESTION, DrillCheck.SPECIFIC, DrillCheck.NO_FILLERS)),
        SpeakingDrill("dr-warmintro", Track.CHARISMA, "A warm introduction",
            "Introduce yourself to a new team in about 20 seconds. Lead with warmth.",
            "Hi everyone, I'm Alex — really glad to be here. I've heard great things about this team, and I'd love to grab coffee with each of you this week.",
            20..60, listOf(DrillCheck.POSITIVE, DrillCheck.SPECIFIC, DrillCheck.NO_FILLERS, DrillCheck.CONCISE)),
        SpeakingDrill("dr-pratfall", Track.CHARISMA, "Own a small mistake",
            "Tell a 30-second story about a small mistake you made — lightly, with humour.",
            "Last week I confidently walked into the wrong meeting and sat through ten minutes of a marketing review before I realised. Great slides, though!",
            25..80, listOf(DrillCheck.SPECIFIC, DrillCheck.POSITIVE, DrillCheck.NO_FILLERS)),
        SpeakingDrill("dr-invite", Track.FRIENDS, "Invite an acquaintance",
            "Invite someone you've chatted with a few times to hang out. Be specific.",
            "I always enjoy our chats after class — would you like to grab brunch at that new café on Saturday morning?",
            12..45, listOf(DrillCheck.INVITE, DrillCheck.SPECIFIC, DrillCheck.POSITIVE)),
        SpeakingDrill("dr-shareexcite", Track.FRIENDS, "Share, then ask",
            "Share something you're excited about, then ask the other person about theirs.",
            "I just signed up for my first half marathon in March — terrified but excited. What's something you're looking forward to?",
            15..55, listOf(DrillCheck.SPECIFIC, DrillCheck.ASK_QUESTION, DrillCheck.POSITIVE)),
        SpeakingDrill("dr-thanks", Track.WORKPLACE, "Specific thanks",
            "Thank a colleague for something specific and say how it helped.",
            "Thanks for jumping on that data issue yesterday — because you fixed it so fast, I could send the report to the client on time.",
            15..50, listOf(DrillCheck.THANKS, DrillCheck.SPECIFIC, DrillCheck.GIVES_REASON)),
        SpeakingDrill("dr-askhelp", Track.WORKPLACE, "Ask for help with a reason",
            "Ask a colleague to review something, with a clear deadline and a reason.",
            "Could you look over these audit findings by 3pm? I'm presenting them to the committee at 4 and want a second pair of eyes.",
            12..45, listOf(DrillCheck.GIVES_REASON, DrillCheck.SPECIFIC, DrillCheck.CONCISE)),
        SpeakingDrill("dr-askout", Track.DATING, "Ask someone out",
            "Ask someone out clearly and kindly. Name a plan.",
            "I've really enjoyed talking with you — would you like to get dinner with me on Friday? There's a great Thai place near the river.",
            12..45, listOf(DrillCheck.INVITE, DrillCheck.SPECIFIC, DrillCheck.POSITIVE)),
        SpeakingDrill("dr-compliment", Track.DATING, "A specific compliment",
            "Give a sincere compliment about something they did or said — not their looks.",
            "I love how you talk about your students — you can tell you really care about them.",
            8..40, listOf(DrillCheck.SPECIFIC, DrillCheck.POSITIVE, DrillCheck.NO_FILLERS)),
        SpeakingDrill("dr-endkindly", Track.DATING_WOMEN, "End it kindly",
            "Tell a date, kindly and clearly, that you don't want to continue.",
            "I've enjoyed getting to know you, but I don't feel a romantic connection, and I want to be honest. I wish you all the best.",
            15..50, listOf(DrillCheck.POSITIVE, DrillCheck.CONCISE, DrillCheck.NO_FILLERS)),
        SpeakingDrill("dr-seconddate", Track.DATING_WOMEN, "Suggest a fun second date",
            "Suggest a new, fun activity for a second date.",
            "I had a great time — want to try the night safari next weekend? I've never been and it sounds fun.",
            12..45, listOf(DrillCheck.INVITE, DrillCheck.SPECIFIC, DrillCheck.POSITIVE)),
        SpeakingDrill("dr-thoughtofyou", Track.TEXTING, "A ‘thought of you’ message",
            "Dictate a warm text to a friend you haven't spoken to in a while.",
            "Hey! I walked past our old uni canteen today and thought of you. How have you been? Would love to catch up soon.",
            12..45, listOf(DrillCheck.SPECIFIC, DrillCheck.ASK_QUESTION, DrillCheck.POSITIVE)),
        SpeakingDrill("dr-fixdry", Track.TEXTING, "Fix a dry reply",
            "They texted “haha nice”. Dictate a reply that keeps the chat alive.",
            "Haha okay, important question: best late-night snack in Singapore? Go!",
            6..30, listOf(DrillCheck.ASK_QUESTION, DrillCheck.CONCISE, DrillCheck.POSITIVE)),
        SpeakingDrill("dr-ex-bluf", Track.EXECUTIVE, "BLUF status update",
            "Give a 30-second status on a project that's slightly behind. Bottom line first.",
            "We'll launch on 15 May, two weeks later than planned. The vendor API changed; the fix is built and in testing. I need sign-off on the revised test plan by Thursday.",
            25..80, listOf(DrillCheck.BLUF_FIRST, DrillCheck.SPECIFIC, DrillCheck.NO_HEDGES, DrillCheck.CLEAR_ASK)),
        SpeakingDrill("dr-ex-prep", Track.EXECUTIVE, "Impromptu PREP answer",
            "Your CFO asks: “Should we hire two more analysts or invest in automation?” Answer with Point–Reason–Example–Point.",
            "Automate first. Because the bottleneck is manual reconciliation, not headcount. Last quarter, two analysts spent 60% of their time on it. So automation first, and we review hiring in June.",
            30..110, listOf(DrillCheck.PREP_SHAPE, DrillCheck.BLUF_FIRST, DrillCheck.NO_HEDGES, DrillCheck.NO_FILLERS)),
        SpeakingDrill("dr-ex-tradeoff", Track.EXECUTIVE, "Frame the trade-off",
            "Recommend: ship on time with fewer features, or delay two weeks for the full set.",
            "I recommend we ship on 1 May with core features. We give up the reporting module for three weeks, but we keep our commitment to the client, which matters most this quarter. Reporting follows on 20 May.",
            30..110, listOf(DrillCheck.BLUF_FIRST, DrillCheck.TRADE_OFF, DrillCheck.GIVES_REASON, DrillCheck.NO_HEDGES)),
        SpeakingDrill("dr-ex-pivot", Track.EXECUTIVE, "Pivot under pressure",
            "A director asks: “Isn't this just another failed initiative like last year's?” Acknowledge, bridge, message.",
            "That's a fair challenge — last year's rollout did stall. What's different now is ownership: one accountable lead and monthly milestones. We've already hit the first two on time.",
            25..100, listOf(DrillCheck.BRIDGE, DrillCheck.SPECIFIC, DrillCheck.NO_HEDGES)),
        SpeakingDrill("dr-ex-close", Track.EXECUTIVE, "Close with the ask",
            "End a presentation with a clear decision request — what, who, by when — without saying “any questions?”.",
            "To recap: option A protects the client date at a cost of 80k. I'm asking the committee to approve it today so we can start on Monday. What questions do you have?",
            20..80, listOf(DrillCheck.CLEAR_ASK, DrillCheck.SPECIFIC, DrillCheck.NO_HEDGES, DrillCheck.CONCISE)),
        SpeakingDrill("dr-st-abt", Track.EXECUTIVE, "Your message in one ABT sentence",
            "Say the core message of your current project as ONE And–But–Therefore sentence.",
            "We have standardised 80% of our global workflows and cut manual reviews by half, but fragmented data handoffs still delay risk visibility by three weeks, so we are centralising intake onto a single platform in Q2.",
            20..60, listOf(DrillCheck.ABT_SHAPE, DrillCheck.SPECIFIC, DrillCheck.NO_HEDGES, DrillCheck.CONCISE)),
        SpeakingDrill("dr-st-scr", Track.EXECUTIVE, "De-chronologised opening",
            "Open a management update with the Complication and Resolution inside 20 seconds. No “first we looked at…”.",
            "Our new AI models have outpaced our review cycle, leaving a three-month blind spot on model risk. I recommend continuous assurance, starting in Q1. Last year we met every regulatory benchmark, so this is about staying there.",
            30..110, listOf(DrillCheck.STORY_ARC, DrillCheck.NO_JOURNEY, DrillCheck.STAKES, DrillCheck.NO_HEDGES)),
        SpeakingDrill("dr-st-oneslide", Track.EXECUTIVE, "One slide, no bullets — 2 minutes",
            "Pitch a decision for two minutes using one chart only. Point the room at it and let your voice carry the arc.",
            "We are losing three weeks of risk visibility on every regional booking, and I'm asking you today to approve a single intake platform, live by Q2. " +
                "This line shows the lag. Today it sits at 21 days. Our risk appetite says 5. That gap is the story. " +
                "Our control environment has been strong — we met every regulatory benchmark last year. However, our booking volume has doubled since then, and data now arrives in six different handoff formats. Every format adds days before anyone can see a problem. " +
                "Here is what that means in practice. Last quarter, one mis-booked trade sat unseen for 19 days. Unwinding it cost us 1.2 million, and it was one review away from becoming a regulatory finding. " +
                "If we do nothing, the lag keeps growing with volume. By the end of next year we expect it to pass 30 days, and the next error will be bigger. " +
                "The platform costs 400 thousand. It replaces the six formats with one, and it brings visibility from 21 days to 5 by Q3. That is one fifth of what a single incident cost us last quarter. " +
                "What we give up is three months of change capacity in the operations team, and we will backfill that with two contractors. " +
                "So the decision in front of you is simple: approve the platform today, and we start the build on Monday. If we wait, we are betting that the next error is smaller than the last one. " +
                "I recommend we don't take that bet. What questions do you have?",
            220..340, listOf(DrillCheck.STORY_ARC, DrillCheck.STAKES, DrillCheck.CONTRAST, DrillCheck.VISUAL_ANCHOR, DrillCheck.NO_JOURNEY, DrillCheck.CLEAR_ASK)),
        SpeakingDrill("dr-st-stakes", Track.EXECUTIVE, "Answer “So what?”",
            "Observation: “Vendor reviews are behind schedule.” Restate it with the financial, regulatory or reputational impact — quantified, with contrast.",
            "Twelve critical vendors are overdue for review, against a regulatory requirement of zero. If one fails, we face an MAS finding and up to 2 million in remediation. Clearing the backlog takes four weeks and two contractors.",
            25..90, listOf(DrillCheck.STAKES, DrillCheck.CONTRAST, DrillCheck.SPECIFIC, DrillCheck.NO_HEDGES))
    )

    fun drill(id: String) = drills.firstOrNull { it.id == id }
}
