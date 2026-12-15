package com.vaaniread.app

object ContentBank {

    val builtInPassages: List<Passage> = listOf(
        Passage(
            id = "en-3-1",
            title = "The Broken Bridge",
            grade = 3,
            lang = Lang.ENGLISH,
            text = "Raju lived near a small stream. Every morning he walked across a wooden plank to reach his school. After heavy rain one night, the water rose and washed the plank away. Raju and his sister fetched two strong bamboo poles from their yard. Together with a neighbour, they tied the poles tight so every child could cross safely again."
        ),
        Passage(
            id = "en-4-1",
            title = "The Singing Stone",
            grade = 4,
            lang = Lang.ENGLISH,
            text = "A farmer found a smooth grey stone in his dry field. Because it felt cool in the hot sun, he carried it home and placed it beside his door. Late at night he heard a soft humming sound coming from the yard. When morning arrived, the stone had vanished, and a clear spring of water bubbled up in its place. The farmer smiled because his crops would never thirst again."
        ),
        Passage(
            id = "en-5-1",
            title = "The School Garden Clock",
            grade = 5,
            lang = Lang.ENGLISH,
            text = "Meera noticed that the school clock had stopped working before the summer exams. Without a bell on time, classes ran late and everyone grew confused. During the lunch break she planted a straight stick in the sunny courtyard and marked its shadow every hour with white chalk. Soon the younger students checked the shadow clock before every period. The headmaster praised her because a simple idea solved a whole school's problem."
        ),
        Passage(
            id = "hi-3-1",
            title = "चिड़िया और घड़ा (The Bird and the Pot)",
            grade = 3,
            lang = Lang.HINDI,
            text = "गर्मी के दिन में एक छोटी चिड़िया बहुत प्यासी थी। उसने आँगन में एक मिट्टी का घड़ा देखा। घड़े में पानी बहुत नीचे था। चिड़िया ने पास से छोटे कंकड़ उठाए और एक-एक करके घड़े में डाले। धीरे-धीरे पानी ऊपर आ गया। चिड़िया ने पानी पिया और खुशी से उड़ गई।"
        ),
        Passage(
            id = "ml-3-1",
            title = "മഴയും കടലാസ് തോണിയും (Rain and Paper Boat)",
            grade = 3,
            lang = Lang.MALAYALAM,
            text = "വൈകുന്നേരം വലിയ മഴ പെയ്തു. മുറ്റത്ത് ചെറിയ വെള്ളച്ചാൽ ഒഴുകി. അമ്മു പഴയ പുസ്തകത്തിൽ നിന്ന് ഒരു കടലാസ് തോണി ഉണ്ടാക്കി. അവൾ തോണി വെള്ളത്തിൽ ഇട്ടു. തോണി വേഗത്തിൽ ഒഴുകി ഗേറ്റിനടുത്ത് എത്തി. അമ്മുവും അനുജനും കൈയടിച്ച് ചിരിച്ചു."
        )
    )

    private val storyKeys: Map<String, StoryKey> = mapOf(
        "en-3-1" to StoryKey(
            "en-3-1",
            mapOf(
                ElementKind.WHO to listOf("raju", "sister", "neighbour", "neighbor", "children"),
                ElementKind.WHERE to listOf("stream", "school", "yard", "bridge", "plank"),
                ElementKind.PROBLEM to listOf("rain", "washed away", "water rose", "broken", "gone"),
                ElementKind.EVENTS to listOf("bamboo", "poles", "fetched", "tied", "built"),
                ElementKind.ENDING to listOf("cross safely", "crossed", "reach school", "fixed", "again"),
                ElementKind.WHY to listOf("together", "helped", "teamwork", "because", "so everyone")
            )
        ),
        "en-4-1" to StoryKey(
            "en-4-1",
            mapOf(
                ElementKind.WHO to listOf("farmer", "man"),
                ElementKind.WHERE to listOf("field", "home", "door", "yard"),
                ElementKind.PROBLEM to listOf("dry field", "strange stone", "smooth stone", "hot sun", "found a stone"),
                ElementKind.EVENTS to listOf("carried", "placed", "night", "humming", "soft sound", "heard"),
                ElementKind.ENDING to listOf("vanished", "gone", "spring", "water", "bubbled"),
                ElementKind.WHY to listOf("because", "crops", "magic", "thirst", "water for field", "turned into water")
            )
        ),
        "en-5-1" to StoryKey(
            "en-5-1",
            mapOf(
                ElementKind.WHO to listOf("meera", "students", "headmaster"),
                ElementKind.WHERE to listOf("school", "courtyard", "sunny"),
                ElementKind.PROBLEM to listOf("clock stopped", "bell", "ran late", "confused", "exams"),
                ElementKind.EVENTS to listOf("stick", "shadow", "chalk", "marked", "every hour"),
                ElementKind.ENDING to listOf("shadow clock", "checked", "praised", "solved"),
                ElementKind.WHY to listOf("because", "simple idea", "sun moves", "tell time", "helped everyone")
            )
        ),
        "hi-3-1" to StoryKey(
            "hi-3-1",
            mapOf(
                ElementKind.WHO to listOf("चिड़िया", "पक्षी", "bird"),
                ElementKind.WHERE to listOf("आँगन", "घड़ा", "pot"),
                ElementKind.PROBLEM to listOf("प्यासी", "पानी नीचे", "गर्मी", "thirsty"),
                ElementKind.EVENTS to listOf("कंकड़", "डाले", "उठाए", "pebbles"),
                ElementKind.ENDING to listOf("पानी ऊपर", "पिया", "उड़ गई", "drank"),
                ElementKind.WHY to listOf("बुद्धि", "क्योंकि", "कंकड़ से", "मेहनत", "smart")
            )
        ),
        "ml-3-1" to StoryKey(
            "ml-3-1",
            mapOf(
                ElementKind.WHO to listOf("അമ്മു", "അനുജൻ", "ammu"),
                ElementKind.WHERE to listOf("മുറ്റത്ത്", "ഗേറ്റിനടുത്ത്", "വെള്ളച്ചാൽ"),
                ElementKind.PROBLEM to listOf("വലിയ മഴ", "മഴ പെയ്തു", "rain"),
                ElementKind.EVENTS to listOf("കടലാസ് തോണി", "ഉണ്ടാക്കി", "വെള്ളത്തിൽ ഇട്ടു"),
                ElementKind.ENDING to listOf("ഒഴുകി", "ചിരിച്ചു", "കൈയടിച്ച്"),
                ElementKind.WHY to listOf("സന്തോഷം", "കളിക്കാൻ", "മഴ ആസ്വദിച്ചു", "കാരണം")
            )
        )
    )

    private val questions: Map<String, List<Question>> = mapOf(
        "en-3-1" to listOf(
            Question(
                QuestionKind.LITERAL,
                "What did Raju and his sister use to make a new crossing?",
                listOf("Two bamboo poles", "Big stones", "A wooden boat"),
                0
            ),
            Question(
                QuestionKind.INFERENCE,
                "Why did they ask a neighbour to help tie the poles?",
                listOf("So the bridge would be strong and safe for all children", "Because Raju forgot where school was", "Because it had started snowing"),
                0
            )
        ),
        "en-4-1" to listOf(
            Question(
                QuestionKind.LITERAL,
                "Where did the farmer place the cool grey stone?",
                listOf("Inside his kitchen", "Beside his door", "Under a tree"),
                1
            ),
            Question(
                QuestionKind.INFERENCE,
                "Why was the spring of water so valuable to the farmer?",
                listOf("His field was dry and needed water for crops", "He wanted to sell stones at the market", "He liked loud noises at night"),
                0
            )
        ),
        "en-5-1" to listOf(
            Question(
                QuestionKind.LITERAL,
                "What did Meera use to mark the stick's shadow each hour?",
                listOf("White chalk", "Red paint", "Small leaves"),
                0
            ),
            Question(
                QuestionKind.INFERENCE,
                "Why would Meera's shadow clock stop working on a cloudy day?",
                listOf("Shadows need sunlight to appear clearly", "The chalk would melt in the wind", "Students forget how to count"),
                0
            )
        ),
        "hi-3-1" to listOf(
            Question(
                QuestionKind.LITERAL,
                "चिड़िया ने घड़े में क्या डाला?",
                listOf("छोटे कंकड़", "पत्ते", "फूल"),
                0
            ),
            Question(
                QuestionKind.INFERENCE,
                "कंकड़ डालने से पानी ऊपर क्यों आया?",
                listOf("कंकड़ों ने नीचे जगह घेर ली", "बारिश होने लगी थी", "घड़ा टूट गया था"),
                0
            )
        ),
        "ml-3-1" to listOf(
            Question(
                QuestionKind.LITERAL,
                "അമ്മു എന്ത് ഉപയോഗിച്ചാണ് തോണി ഉണ്ടാക്കിയത്?",
                listOf("പഴയ പുസ്തകത്തിലെ കടലാസ്", "വാഴയില", "മരക്കഷണം"),
                0
            ),
            Question(
                QuestionKind.INFERENCE,
                "തോണി ഗേറ്റിനടുത്ത് വേഗത്തിൽ എത്തിയത് എന്തുകൊണ്ട്?",
                listOf("മഴവെള്ളത്തിന് നല്ല ഒഴുക്കുണ്ടായിരുന്നു", "അമ്മു തോണി എറിഞ്ഞുകൊടുത്തു", "വെള്ളം വറ്റിപ്പോയി"),
                0
            )
        )
    )

    fun storyKeyFor(passageId: String): StoryKey? = storyKeys[passageId]
    fun questionsFor(passageId: String): List<Question> = questions[passageId].orEmpty()
}