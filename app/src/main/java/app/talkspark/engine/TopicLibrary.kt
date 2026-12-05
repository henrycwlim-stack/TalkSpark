package app.talkspark.engine

import app.talkspark.data.Formality
import app.talkspark.data.Goal
import app.talkspark.data.Relationship
import app.talkspark.data.Relationship.*
import app.talkspark.data.Situation
import app.talkspark.data.Situation.*

enum class Kind { OPENER, FOLLOW_UP, EXIT }

/** Facts a template depends on. A template is only eligible when every need is satisfied. */
enum class Need {
    WEATHER, RAIN, HOT, COLD, NICE_WEATHER, TOMORROW,
    HOLIDAY, HOLIDAY_OWN, HOLIDAY_NEUTRAL, INTEREST, INDUSTRY, CITY, VENUE, LAST_TOPIC, NAME, GROUP,
    MORNING, LUNCH, EVENING, MONDAY, WEEKEND_AHEAD, WEEKEND, YEAR_END, NEW_YEAR, SEASON
}

data class Template(
    val kind: Kind,
    val text: String,
    val sits: Set<Situation> = emptySet(),
    val rels: Set<Relationship> = emptySet(),
    val needs: Set<Need> = emptySet(),
    val goals: Set<Goal> = emptySet(),
    val forms: Set<Formality> = emptySet(),
    val short: Boolean = false,
    val weight: Double = 1.0
)

/**
 * Curated, offline small-talk library. Placeholders: {city} {venue} {weather} {temp} {tomorrow}
 * {dayPart} {weekday} {holiday} {holidayWhen} {interest} {industry} {lastTopic} {name} {season}.
 */
object TopicLibrary {

    private val WORK = setOf(NETWORKING, CONFERENCE, OFFICE, CLIENT_MEETING, VIDEO_CALL, INTERVIEW, DINNER)
    private val MINGLE = setOf(NETWORKING, CONFERENCE, PARTY)
    private val PROFESSIONAL = setOf(COLLEAGUE, SENIOR, JUNIOR, CLIENT)
    private val NEW_PEOPLE = setOf(STRANGER, ACQUAINTANCE, FRIEND_OF_FRIEND, Relationship.NEIGHBOUR)

    private fun o(
        text: String, sits: Set<Situation> = emptySet(), rels: Set<Relationship> = emptySet(),
        needs: Set<Need> = emptySet(), goals: Set<Goal> = emptySet(), forms: Set<Formality> = emptySet(),
        short: Boolean = false, w: Double = 1.0
    ) = Template(Kind.OPENER, text, sits, rels, needs, goals, forms, short, w)

    private fun f(
        text: String, sits: Set<Situation> = emptySet(), rels: Set<Relationship> = emptySet(),
        needs: Set<Need> = emptySet(), goals: Set<Goal> = emptySet(), w: Double = 1.0
    ) = Template(Kind.FOLLOW_UP, text, sits, rels, needs, goals, emptySet(), false, w)

    private fun x(
        text: String, sits: Set<Situation> = emptySet(), rels: Set<Relationship> = emptySet(),
        needs: Set<Need> = emptySet(), goals: Set<Goal> = emptySet(), short: Boolean = false, w: Double = 1.0
    ) = Template(Kind.EXIT, text, sits, rels, needs, goals, emptySet(), short, w)

    val all: List<Template> = listOf(
        // ---------------- Timely: weather ----------------
        o("Did you get caught in {weather} on the way here?", needs = setOf(Need.RAIN), short = true, w = 1.6),
        o("This heat is something else today — are you a hot-weather person or counting down to the air-con?", needs = setOf(Need.HOT), short = true, w = 1.3),
        o("It's properly cold out — are you a cold-weather person or just surviving it?", needs = setOf(Need.COLD), short = true, w = 1.3),
        o("Lovely {dayPart} out there — do you get to enjoy it, or stuck indoors all day?", needs = setOf(Need.NICE_WEATHER), short = true, w = 1.2),
        o("I hear tomorrow's looking {tomorrow} — any plans that depend on the weather?", needs = setOf(Need.TOMORROW), w = 0.8),
        o("Has {season} here been treating you well so far?", needs = setOf(Need.SEASON), w = 0.7),

        // ---------------- Timely: calendar ----------------
        o("{holiday} is {holidayWhen} — are you doing anything for it?", needs = setOf(Need.HOLIDAY), w = 2.0),
        o("{ownHoliday} is {ownHolidayWhen} — will you be celebrating with family?", needs = setOf(Need.HOLIDAY_OWN), w = 2.6),
        o("Any plans for the {holiday} public holiday?", needs = setOf(Need.HOLIDAY_NEUTRAL), w = 1.6),
        o("Is your team winding down before {holiday}, or is it a sprint to the finish?", sits = WORK, needs = setOf(Need.HOLIDAY), w = 1.4),
        o("How was your weekend — do anything fun, or a proper recharge?", needs = setOf(Need.MONDAY), short = true, w = 1.5),
        o("Almost the weekend — anything good lined up?", needs = setOf(Need.WEEKEND_AHEAD), short = true, w = 1.4),
        o("Nice way to spend a {weekday} — do you come to things like this often?", needs = setOf(Need.WEEKEND), w = 1.0),
        o("Are you a morning person, or is coffee doing the heavy lifting right now?", needs = setOf(Need.MORNING), short = true, w = 1.2),
        o("Have you eaten yet? Any good lunch spots around here I should know about?", sits = setOf(OFFICE, LIFT, QUEUE, NETWORKING, CONFERENCE, Situation.NEIGHBOUR, GYM, CLIENT_MEETING, OTHER), needs = setOf(Need.LUNCH), short = true, w = 1.5),
        o("Long day? What's been the highlight so far?", needs = setOf(Need.EVENING), short = true, w = 1.1),
        o("Hard to believe it's almost the end of the year — has it flown by for you too?", needs = setOf(Need.YEAR_END), w = 1.3),
        o("Any plans for the year-end break, or staying put this time?", needs = setOf(Need.YEAR_END), w = 1.3),
        o("Did you set any goals for the new year, or are you anti-resolution?", needs = setOf(Need.NEW_YEAR), w = 1.3),

        // ---------------- Personalised ----------------
        o("Last time we spoke you mentioned {lastTopic} — how did that turn out?", needs = setOf(Need.LAST_TOPIC), w = 3.0),
        o("{name}! Good to see you — what's been keeping you busy lately?", needs = setOf(Need.NAME), rels = setOf(ACQUAINTANCE, COLLEAGUE, FRIEND_OF_FRIEND, Relationship.NEIGHBOUR, RELATIVE, CLIENT), short = true, w = 1.4),
        o("I heard you're into {interest} — how did you get started?", needs = setOf(Need.INTEREST), rels = setOf(ACQUAINTANCE, COLLEAGUE, FRIEND_OF_FRIEND, CLIENT, SENIOR, JUNIOR, DATE, RELATIVE), w = 2.0),
        o("Anything exciting on the {interest} front lately?", needs = setOf(Need.INTEREST), short = true, w = 1.6),
        o("How's {industry} treating you these days — busy season?", needs = setOf(Need.INDUSTRY), sits = WORK, w = 1.6),
        o("What's the most interesting thing happening in {industry} right now, from where you sit?", needs = setOf(Need.INDUSTRY), goals = setOf(Goal.BUSINESS, Goal.IMPRESS), w = 1.5),
        o("Have you been in {city} long? What's your favourite thing about it?", needs = setOf(Need.CITY), rels = NEW_PEOPLE + DATE, w = 1.0),
        o("Have you been to {venue} before? What do you think of it?", needs = setOf(Need.VENUE), w = 1.4),
        o("Good to have everyone together — who's got news to share?", needs = setOf(Need.GROUP), sits = setOf(FAMILY, DINNER, PARTY, OFFICE), w = 1.2),

        // ---------------- Networking ----------------
        o("What brings you to this event — work, or just curious?", sits = setOf(NETWORKING), short = true, w = 2.0),
        o("Is this your first time at one of these? I'm still figuring out who's who.", sits = setOf(NETWORKING, CONFERENCE), w = 1.6),
        o("What's the best conversation you've had here so far?", sits = setOf(NETWORKING, PARTY), w = 1.3),
        o("Which company are you with? I always like hearing what people actually do day to day.", sits = setOf(NETWORKING), forms = setOf(Formality.SMART_CASUAL, Formality.BUSINESS), w = 1.2),
        // ---------------- Conference ----------------
        o("Which session has been your favourite so far?", sits = setOf(CONFERENCE), short = true, w = 2.0),
        o("Did you catch the last talk? I'm still thinking about one of the points.", sits = setOf(CONFERENCE), w = 1.4),
        o("Are you here to learn, to meet people, or because someone signed you up?", sits = setOf(CONFERENCE), forms = setOf(Formality.CASUAL, Formality.SMART_CASUAL), w = 1.2),
        // ---------------- Office ----------------
        o("How's your week shaping up — calm or chaos?", sits = setOf(OFFICE, LIFT), short = true, w = 1.6),
        o("Anything good happening on your team lately?", sits = setOf(OFFICE), rels = PROFESSIONAL, w = 1.4),
        o("Have you found a decent coffee place near here, or is the pantry winning?", sits = setOf(OFFICE), short = true, w = 1.3),
        // ---------------- Client meeting ----------------
        o("Thanks for making the time — how has your week been so far?", sits = setOf(CLIENT_MEETING), short = true, w = 2.0),
        o("Did you have an easy trip in today?", sits = setOf(CLIENT_MEETING, INTERVIEW), short = true, w = 1.6),
        o("What's keeping your team busiest at the moment?", sits = setOf(CLIENT_MEETING, DINNER), goals = setOf(Goal.BUSINESS, Goal.WARM_UP), w = 1.6),
        // ---------------- Video call ----------------
        o("Where are you dialling in from today — what's the weather like on your side?", sits = setOf(VIDEO_CALL), short = true, w = 2.0),
        o("Is that a real background, or are you secretly somewhere nicer?", sits = setOf(VIDEO_CALL), forms = setOf(Formality.CASUAL, Formality.SMART_CASUAL), short = true, w = 1.3),
        o("How's your day been so far — back-to-back calls?", sits = setOf(VIDEO_CALL), short = true, w = 1.5),
        // ---------------- Interview ----------------
        o("Thanks for having me — how's your day going so far?", sits = setOf(INTERVIEW), short = true, w = 2.0),
        o("How long have you been with the team? What's kept you here?", sits = setOf(INTERVIEW), w = 1.6),
        // ---------------- Business meal ----------------
        o("What's the best meal you've had recently?", sits = setOf(DINNER, FIRST_DATE, PARTY), w = 1.5),
        o("Do you travel much for work? Any favourite food cities?", sits = setOf(DINNER), w = 1.4),
        // ---------------- Lift ----------------
        o("Busy day so far?", sits = setOf(LIFT), short = true, w = 2.0),
        o("Heading out for lunch, or just between meetings?", sits = setOf(LIFT), needs = setOf(Need.LUNCH), short = true, w = 1.8),
        o("Which floor are you on? I don't think we've properly met.", sits = setOf(LIFT), rels = setOf(STRANGER, COLLEAGUE, Relationship.NEIGHBOUR), short = true, w = 1.5),
        o("Off home soon, or still a while to go?", sits = setOf(LIFT), needs = setOf(Need.EVENING), short = true, w = 1.5),
        // ---------------- Queue ----------------
        o("Is this queue always this long, or are we just lucky today?", sits = setOf(QUEUE), short = true, w = 2.0),
        o("Have you tried this place before? Anything worth ordering?", sits = setOf(QUEUE), short = true, w = 1.7),
        // ---------------- Ride ----------------
        o("How's your day been — busy on the roads?", sits = setOf(RIDE), short = true, w = 2.0),
        o("Been driving long? You must know all the shortcuts by now.", sits = setOf(RIDE), rels = setOf(SERVICE), w = 1.5),
        o("Is there a time of day you like driving best?", sits = setOf(RIDE), rels = setOf(SERVICE), w = 1.1),
        // ---------------- Flight / travel ----------------
        o("Heading home or heading away?", sits = setOf(FLIGHT), short = true, w = 2.0),
        o("Is this trip for work or fun?", sits = setOf(FLIGHT), short = true, w = 1.6),
        // ---------------- Party / wedding ----------------
        o("How do you know the hosts?", sits = setOf(PARTY), short = true, w = 2.0),
        o("Bride's side or groom's side? How do you know them?", sits = setOf(PARTY), forms = setOf(Formality.SMART_CASUAL, Formality.FORMAL), short = true, w = 1.6),
        o("Have you tried the food yet? Anything I shouldn't miss?", sits = setOf(PARTY, FAMILY, NETWORKING), short = true, w = 1.4),
        // ---------------- Family ----------------
        o("What's been the best part of your year so far?", sits = setOf(FAMILY), w = 1.6),
        o("Have you been cooking anything good lately? I'd love the recipe.", sits = setOf(FAMILY), rels = setOf(ELDER_RELATIVE), w = 1.7),
        o("What's everyone in the family been up to lately?", sits = setOf(FAMILY), rels = setOf(ELDER_RELATIVE, RELATIVE), w = 1.4),
        // ---------------- First date ----------------
        o("What's the best thing that happened to you this week?", sits = setOf(FIRST_DATE), w = 2.0),
        o("What do you usually do with a completely free day?", sits = setOf(FIRST_DATE), w = 1.6),
        o("Have you been here before? What made you pick it?", sits = setOf(FIRST_DATE), w = 1.5),
        // ---------------- Gym ----------------
        o("How long have you been coming to this class? It's tougher than it looks.", sits = setOf(GYM), short = true, w = 1.8),
        o("Are you training for anything, or just keeping fit?", sits = setOf(GYM), w = 1.5),
        // ---------------- Neighbour ----------------
        o("How long have you been in the neighbourhood?", sits = setOf(Situation.NEIGHBOUR), short = true, w = 1.8),
        o("Have you found any good food places around here?", sits = setOf(Situation.NEIGHBOUR), w = 1.5),
        // ---------------- School ----------------
        o("Which class is your kid in?", sits = setOf(SCHOOL), short = true, w = 2.0),
        o("How are your kids finding the term so far?", sits = setOf(SCHOOL), w = 1.5),
        // ---------------- Universal fallbacks ----------------
        o("What's been the highlight of your week so far?", w = 0.8),
        o("Working on anything exciting lately — work or otherwise?", w = 0.8),
        o("Got any trips or plans you're looking forward to?", w = 0.8),
        o("Busy day, or a slower one today?", short = true, w = 0.7),

        // ============================== FOLLOW-UPS ==============================
        f("What got you into that in the first place?", w = 1.2),
        f("What's the most surprising part of it?", w = 1.0),
        f("How does that compare to what you expected?", w = 0.9),
        f("What's next for you with that?", w = 1.0),
        f("What do you enjoy most about it?", w = 1.1),
        f("Oh nice — what's that like day to day?", w = 1.0),
        f("Would you recommend it to someone just starting out?", w = 0.8),
        f("What's been a highlight for you with {interest} lately?", needs = setOf(Need.INTEREST), w = 1.8),
        f("If I wanted to get into {interest}, where should I start?", needs = setOf(Need.INTEREST), w = 1.6),
        f("What's changing fastest in {industry} right now?", needs = setOf(Need.INDUSTRY), sits = WORK, w = 1.6),
        f("What's one thing people often misunderstand about {industry}?", needs = setOf(Need.INDUSTRY), w = 1.4),
        f("What does a good week look like for your team?", sits = WORK, rels = PROFESSIONAL, w = 1.3),
        f("How did you end up in your current role?", sits = WORK, w = 1.3),
        f("Who else should I meet here?", sits = setOf(NETWORKING, CONFERENCE), w = 1.5),
        f("What would make this quarter a win for you?", sits = setOf(CLIENT_MEETING, DINNER), rels = setOf(CLIENT), goals = setOf(Goal.BUSINESS, Goal.WARM_UP), w = 1.6),
        f("What's one thing you're really looking forward to this year?", sits = setOf(FIRST_DATE, FAMILY, PARTY), w = 1.4),
        f("What's a small thing that always makes your day?", sits = setOf(FIRST_DATE), w = 1.5),
        f("What was this area like when you were younger?", sits = setOf(FAMILY, Situation.NEIGHBOUR), rels = setOf(ELDER_RELATIVE, Relationship.NEIGHBOUR), w = 1.5),
        f("What's the best advice you've ever been given?", rels = setOf(ELDER_RELATIVE, SENIOR), w = 1.4),
        f("What's the one thing you have to do when you get there?", sits = setOf(FLIGHT), w = 1.7),
        f("What's your favourite part of {ownHoliday}?", needs = setOf(Need.HOLIDAY_OWN), w = 1.9),
        f("Is there a {ownHoliday} dish you look forward to every year?", needs = setOf(Need.HOLIDAY_OWN), w = 1.5),
        f("What's your usual tradition for {holiday}?", needs = setOf(Need.HOLIDAY), w = 1.5),
        f("Are you a plan-everything or see-what-happens kind of weekend person?", needs = setOf(Need.WEEKEND_AHEAD), w = 1.2),
        f("What was the best part of it?", needs = setOf(Need.MONDAY), w = 1.3),
        f("If you could swap jobs with anyone for a week, who would it be?", sits = setOf(FIRST_DATE, PARTY, DINNER), w = 1.1),
        f("What's the best wedding or party you've ever been to?", sits = setOf(PARTY), w = 1.3),
        f("What's your go-to meal after a workout?", sits = setOf(GYM), w = 1.3),
        f("What's the most interesting trip a passenger has asked you to do?", sits = setOf(RIDE), rels = setOf(SERVICE), w = 1.6),
        f("Is there a dish around here you'd say is a must-try?", sits = setOf(QUEUE, Situation.NEIGHBOUR, RIDE, FLIGHT), w = 1.3),
        f("What do you do to switch off after a big week?", w = 0.9),

        // ============================== EXITS ==============================
        x("I've really enjoyed this — I'm going to grab a {drink}, but let's catch up later.", sits = MINGLE, w = 1.6),
        x("I don't want to keep you all to myself — there are so many people to meet. Great chatting!", sits = setOf(NETWORKING, CONFERENCE), w = 1.6),
        x("Can I introduce you to someone? I think you two would get along.", sits = MINGLE, w = 1.3),
        x("This is my floor — good chatting, have a great rest of the day!", sits = setOf(LIFT), short = true, w = 2.2),
        x("Let's continue this over coffee sometime — are you on LinkedIn?", sits = WORK, goals = setOf(Goal.BUSINESS, Goal.IMPRESS), w = 1.5),
        x("Shall we dive in? Really good to catch up first.", sits = setOf(CLIENT_MEETING, VIDEO_CALL, INTERVIEW), short = true, w = 2.2),
        x("Thanks for the ride — have a good rest of your shift!", sits = setOf(RIDE), short = true, w = 2.2),
        x("Safe travels — enjoy the trip!", sits = setOf(FLIGHT), short = true, w = 2.2),
        x("Looks like it's our turn — nice chatting!", sits = setOf(QUEUE), short = true, w = 2.2),
        x("I'm going to say hello to the hosts, but it was lovely meeting you.", sits = setOf(PARTY), w = 1.8),
        x("Good luck with the rest of the session!", sits = setOf(GYM), short = true, w = 2.0),
        x("I should let you go — say hi to everyone for me.", sits = setOf(Situation.NEIGHBOUR, FAMILY, SCHOOL), short = true, w = 1.6),
        x("I've had a really good time — would you like to do this again?", sits = setOf(FIRST_DATE), w = 2.2),
        x("{greeting} in advance — hope you have a lovely {ownHoliday}!", needs = setOf(Need.HOLIDAY_OWN), short = true, w = 2.0),
        x("Enjoy {holiday} if I don't see you before then!", needs = setOf(Need.HOLIDAY), short = true, w = 1.5),
        x("Have a great weekend!", needs = setOf(Need.WEEKEND_AHEAD), short = true, w = 1.4),
        x("I'll let you get back to it — really nice talking to you.", short = true, w = 1.0)
    )
}
