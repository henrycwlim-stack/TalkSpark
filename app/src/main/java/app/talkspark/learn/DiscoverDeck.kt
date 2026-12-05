package app.talkspark.learn

import app.talkspark.data.Recipient
import app.talkspark.data.Safety
import app.talkspark.net.NewsQuery
import app.talkspark.net.NewsService
import kotlin.random.Random

/** Builds the swipeable Discover deck: personal (people's interests) + trending (safe headlines) + curated. */
object DiscoverDeck {

    private fun c(emoji: String, category: String, topic: String, hook: String) = TopicCard(topic, hook, emoji, category)

    val CURATED: List<TopicCard> = listOf(
        c("🧠", "Mind", "Why we forget names", "The 'baker/Baker' paradox and how to beat it"),
        c("😴", "Mind", "The science of sleep", "What your brain does at 3am"),
        c("🎲", "Mind", "Cognitive biases", "Why smart people make predictable mistakes"),
        c("🗣️", "Mind", "How small talk builds trust", "Why 'boring' chat matters more than you think"),
        c("🌌", "Science", "Black holes", "What really happens at the event horizon"),
        c("🧬", "Science", "CRISPR gene editing", "Molecular scissors and the ethics debate"),
        c("🦠", "Science", "The gut microbiome", "The trillions of tenants inside you"),
        c("🐙", "Science", "Octopus intelligence", "Nine brains, blue blood, and escape artists"),
        c("🌋", "Science", "Why volcanoes erupt", "Pressure cookers under our feet"),
        c("🧊", "Science", "How glaciers shape the world", "Slow rivers of ice that carve continents"),
        c("☕", "Food", "The history of coffee", "From Ethiopian goats to the third wave"),
        c("🍜", "Food", "Hawker culture in Singapore", "Why it's on UNESCO's heritage list"),
        c("🍫", "Food", "How chocolate is made", "Bean to bar in five steps"),
        c("🧂", "Food", "Umami, the fifth taste", "The science behind 'savoury'"),
        c("🍷", "Food", "Wine basics", "Grapes, regions and how to fake confidence"),
        c("🏛️", "History", "The Silk Road", "The ancient internet of trade and ideas"),
        c("⚓", "History", "The history of Singapore", "From trading post to global city"),
        c("📜", "History", "The printing press", "The invention that rewired Europe"),
        c("🏺", "History", "Ancient Rome's daily life", "Fast food, graffiti and apartment blocks"),
        c("🚀", "History", "The Space Race", "Sputnik to the Moon in 12 years"),
        c("🗿", "History", "Easter Island's moai", "How the statues 'walked'"),
        c("💹", "Money", "How inflation works", "Why your coffee costs more every year"),
        c("🏦", "Money", "How central banks set interest rates", "The lever behind mortgages and markets"),
        c("📈", "Money", "Index funds explained", "Why 'boring' investing often wins"),
        c("🪙", "Money", "What a stablecoin is", "Crypto pegged to the dollar — how and why"),
        c("🤖", "Tech", "How large language models work", "Next-word prediction at planetary scale"),
        c("🔐", "Tech", "How passwords get cracked", "And what actually keeps you safe"),
        c("🛰️", "Tech", "How GPS knows where you are", "Satellites, clocks and Einstein"),
        c("🔋", "Tech", "Solid-state batteries", "The next leap for EVs and phones"),
        c("🧩", "Tech", "Quantum computing basics", "Qubits without the hype"),
        c("📱", "Tech", "How recommendation algorithms work", "Why your feed knows you so well"),
        c("🏎️", "Sport", "How Formula 1 strategy works", "Tyres, pit stops and the undercut"),
        c("⚽", "Sport", "The offside rule", "Finally understand it in 60 seconds"),
        c("🎾", "Sport", "Tennis scoring explained", "Why 'love' means zero"),
        c("🏃", "Sport", "The science of running", "Why the first kilometre feels worst"),
        c("⛳", "Sport", "Golf etiquette for beginners", "What not to do on the first tee"),
        c("🎨", "Culture", "Impressionism", "The rebels who painted light"),
        c("🎬", "Culture", "How film scores manipulate emotion", "The tricks composers use on you"),
        c("🎵", "Culture", "Why K-pop went global", "Training systems, fandoms and YouTube"),
        c("📚", "Culture", "The Hero's Journey", "The story template behind blockbusters"),
        c("🕌", "Culture", "Festivals of Southeast Asia", "Lanterns, lights and open houses"),
        c("🏙️", "Places", "How cities are planned", "Why some streets feel great to walk"),
        c("🗾", "Places", "Japan's rail system", "Why the trains are never late"),
        c("🏝️", "Places", "Coral reefs", "Rainforests of the sea — and the threats they face"),
        c("🌿", "Life", "Houseplants that are hard to kill", "Green thumb not required"),
        c("🧘", "Life", "Breathing techniques for stress", "Box breathing and the physiological sigh"),
        c("🐕", "Life", "How dogs understand us", "What they read in your face and voice"),
        c("✈️", "Life", "Beating jet lag", "Light, timing and melatonin myths"),
        c("💼", "Work", "Negotiation basics", "Anchoring, BATNA and asking well"),
        c("📊", "Work", "How to read a balance sheet", "Assets, liabilities and the story in between"),
        c("🛡️", "Work", "What internal audit actually does", "The 'third line' explained simply"),
        c("🧾", "Work", "Anti-money-laundering basics", "Placement, layering, integration"),
        c("🌱", "World", "Carbon credits explained", "Offsets, markets and the controversy"),
        c("⚡", "World", "How the power grid works", "Balancing supply and demand every second"),
        c("🌊", "World", "El Niño and La Niña", "The ocean switch that changes weather worldwide")
    )

    fun personal(people: List<Recipient>): List<TopicCard> =
        people.flatMap { p -> p.interests.map { it to p.displayName } + listOfNotNull(p.role.takeIf { it.isNotBlank() }?.let { it to p.displayName }) }
            .distinctBy { it.first.lowercase() }
            .take(8)
            .map { (interest, who) ->
                TopicCard(interest, "Know enough to ask $who great questions", "💬", "For your people", "Because $who is into $interest")
            }

    suspend fun trending(countryCode: String): List<TopicCard> {
        val cc = countryCode.ifBlank { "US" }.uppercase()
        val loc = "hl=en-$cc&gl=$cc&ceid=$cc:en"
        val base = "https://news.google.com/rss/headlines/section/topic"
        val queries = listOf(
            NewsQuery("$base/SCIENCE?$loc", "SCIENCE", take = 4),
            NewsQuery("$base/TECHNOLOGY?$loc", "TECHNOLOGY", take = 4),
            NewsQuery("$base/ENTERTAINMENT?$loc", "ENTERTAINMENT", take = 3),
            NewsQuery("$base/BUSINESS?$loc", "BUSINESS", take = 3)
        )
        return runCatching { NewsService.fetch(queries) }.getOrDefault(emptyList())
            .filter { it.safety == Safety.SAFE }
            .map {
                TopicCard(it.title, "In the news${if (it.source.isNotBlank()) " · ${it.source}" else ""}",
                    when (it.category) { "SCIENCE" -> "🔬"; "TECHNOLOGY" -> "💡"; "ENTERTAINMENT" -> "🎭"; else -> "📰" },
                    "Trending", "Trending now")
            }
    }

    /** Interleaves personal, trending and curated cards, skipping anything already liked/dismissed. */
    fun build(personal: List<TopicCard>, trending: List<TopicCard>, state: LearnState, seed: Long = System.currentTimeMillis()): List<TopicCard> {
        val seen = (state.dismissed + state.liked.map { it.topic }).map { it.lowercase() }.toSet()
        val rnd = Random(seed)
        val p = personal.filter { it.topic.lowercase() !in seen }.toMutableList()
        val t = trending.filter { it.topic.lowercase() !in seen }.shuffled(rnd).toMutableList()
        val c = CURATED.filter { it.topic.lowercase() !in seen }.shuffled(rnd).toMutableList()
        val out = mutableListOf<TopicCard>()
        while (out.size < 40 && (p.isNotEmpty() || t.isNotEmpty() || c.isNotEmpty())) {
            if (p.isNotEmpty()) out += p.removeAt(0)
            if (t.isNotEmpty()) out += t.removeAt(0)
            repeat(2) { if (c.isNotEmpty()) out += c.removeAt(0) }
        }
        return out
    }
}
