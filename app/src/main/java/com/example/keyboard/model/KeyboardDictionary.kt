package com.example.keyboard.model

/**
 * Core high-frequency multilingual vocabulary + common contractions + context bigrams
 * for fast on-device autocorrect, prefix completion, and gesture-typing decoding.
 */
object KeyboardDictionary {

    // Ordered roughly by frequency (index 0 = highest weight)
    val coreWords: List<String> = (
        "the be to of and a in that have I it for not on with he as you do at " +
        "this but his by from they we say her she or an will my one all would there their what " +
        "so up out if about who get which go me when make can like time no just him know take " +
        "people into year your good some could them see other than then now look only come its over " +
        "think also back after use two how our work first well way even new want because any these " +
        "give day most us are is was were been being am had has did does doing done having " +
        "hello hi hey thanks thank please sorry welcome morning afternoon evening night today tomorrow yesterday " +
        "great awesome amazing cool nice love happy birthday congrats congratulations best regards cheers " +
        "message chat text email call phone meeting schedule calendar reminder note list project team " +
        "keyboard type typing swipe gesture translate translation emoji sticker voice theme layout custom " +
        "what's how's where's when's who's that's there's it's I'm you're we're they're don't doesn't didn't " +
        "can't won't wouldn't couldn't shouldn't isn't aren't wasn't weren't haven't hasn't hadn't I've you've " +
        "we've they've I'll you'll he'll she'll we'll they'll I'd you'd we'd they'd let's " +
        "really very much more many most such here where why while before between through during without " +
        "always never often sometimes usually maybe probably definitely actually literally honestly seriously " +
        "friend friends family home house room office school work job city world life music movie video photo " +
        "picture camera game food coffee tea water lunch dinner breakfast pizza burger salad fruit sweet " +
        "quick fast slow easy hard simple smart bright dark light color blue red green black white gold " +
        "open close start stop send share save delete edit copy paste search find check try test build " +
        "code app android kotlin compose screen button card view model state data flow file image audio " +
        "yes yeah yep sure okay ok nope maybe wait hold soon later already still almost enough every " +
        "person man woman child kid boy girl guy team group company store shop market money price free " +
        "buy pay order deliver shipping tracking address street number name word sentence language speak " +
        "french spanish german italian japanese korean chinese portuguese arabic hindi english " +
        "bonjour merci salut oui non demain matin soir ami maison travail chat chien soleil lune amour " +
        "hola gracias buenos dias amigos casa trabajo comida agua fuego estrella luna corazon " +
        "hallo danke bitte gut morgen abend freund haus arbeit wasser liebe sonne nacht stern " +
        "about above across act actually add after again against age ago agree air almost alone along " +
        "already also although always among amount another answer anyone anything anyway anywhere appear " +
        "area arm around arrive art article artist ask assume attack attention available avoid away baby " +
        "back bad bag ball bank bar base beat beautiful became become bed before begin behind believe " +
        "benefit best better between beyond big bill billion bit black blood blue board body book born " +
        "both box boy break bring brother budget build building business buy call camera campaign can " +
        "cancer candidate capital car card care career carry case catch cause cell center central century " +
        "certain certainly chair challenge chance change character charge check child choice choose church " +
        "citizen city civil claim class clear clearly close coach cold collection college color come " +
        "commercial common community company compare computer concern condition conference congress consider " +
        "consumer contain continue control cost could country couple course court cover create crime " +
        "cultural culture cup current customer cut dark data daughter day dead deal death debate decade " +
        "decide decision deep defense degree Democrat democratic describe design despite detail determine " +
        "develop development die difference different difficult dinner direction director discover discuss " +
        "discussion disease do doctor dog door down draw dream drive drop drug during each early east " +
        "easy eat economic economy edge education effect effort eight either election else employee end " +
        "energy enjoy enough enter entire environment environmental especially establish even evening event " +
        "ever every everybody everyone everything evidence exactly example executive exist expect " +
        "experience expert explain eye face fact factor fail fall family far fast father fear federal " +
        "feel feeling few field fight figure fill film final finally financial find fine finger finish " +
        "fire firm first fish five floor fly focus follow food foot for force foreign forget form former " +
        "forward four free friend from front full fund future game garden gas general generation get girl " +
        "give glass go goal good government great green ground group grow growth guess gun guy hair half " +
        "hand hang happen happy hard have he head health hear heart heat heavy help her here herself high " +
        "him himself his history hit hold home hope hospital hot hotel hour house how however huge human " +
        "hundred husband I idea identify if image imagine impact important improve in include including " +
        "increase indeed indicate individual industry information inside instead institution interest " +
        "interesting international interview into investment involve issue it item its itself job join " +
        "just keep key kid kill kind kitchen know knowledge land language large last late later laugh " +
        "law lawyer lay lead leader learn least leave left leg legal less let letter level lie life " +
        "light like likely line list listen little live local long look lose loss lot love low machine " +
        "magazine main maintain major majority make man manage management manager many market marriage " +
        "material matter may maybe me mean measure media medical meet meeting member memory mention " +
        "message method middle might military million mind minute miss mission model modern moment money " +
        "month more morning most mother mouth move movement movie Mr Mrs much music must my myself name " +
        "nation national natural nature near nearly necessary need network never new news newspaper next " +
        "nice night no none nor north not note nothing notice now n't number occur of off offer office " +
        "officer official often oh oil ok old on once one only onto open operation opportunity option or " +
        "order organization other others our out outside over own owner page pain painting paper parent " +
        "part participant particular particularly partner party pass past patient pattern pay peace people " +
        "per perform performance perhaps period person personal phone physical pick picture piece place " +
        "plan plant play player PM point police policy political politics poor popular population position " +
        "positive possible power practice prepare present president pressure pretty prevent price private " +
        "probably problem process produce product production professional professor program project property " +
        "protect prove provide public pull purpose push put quality question quickly quite race radio " +
        "raise range rate rather reach read ready real reality realize really reason receive recent " +
        "recently recognize record red reduce reflect region relate relationship religious remain remember " +
        "remove report represent Republican require research resource respond response responsibility rest " +
        "result return reveal rich right rise risk road rock role room rule run safe same save say scene " +
        "school science scientist score sea season seat second section security see seek seem sell send " +
        "senior sense series serious serve service set seven several shake share she shoot short shot " +
        "should shoulder show side sign significant similar simple simply since sing single sister sit " +
        "site situation six size skill skin small smile so social society soldier some somebody someone " +
        "something sometimes son song soon sort sound source south southern space speak special specific " +
        "speech spend sport spring staff stage stand standard star start state statement station stay " +
        "step still stock stop store story strategy street strong structure student study stuff style " +
        "subject success successful such suddenly suffer suggest summer support sure surface system table " +
        "take talk task tax teach teacher team technology television tell ten tend term test than thank " +
        "that the their them themselves then theory there these they thing think third this those though " +
        "thought thousand threat three through throughout throw thus time to today together tonight too " +
        "top total tough toward town trade traditional training travel treat treatment tree trial trip " +
        "trouble true truth try turn TV two type under understand unit until up upon us use usually value " +
        "various very victim view violence visit voice vote wait walk wall want war watch water way we " +
        "weapon wear week weight well west western what whatever when where whether which while white who " +
        "whole whom whose why wide wife will win wind window wish with within without woman wonder word " +
        "work worker world worry would write writer wrong yard yeah year yes yet you young your yourself"
    ).split(Regex("\\s+")).distinct()

    val wordRanks: Map<String, Int> by lazy {
        coreWords.mapIndexed { idx, w -> w.lowercase() to (coreWords.size - idx) }.toMap()
    }

    val contextBigrams: Map<String, List<String>> = mapOf(
        "i" to listOf("am", "have", "think", "will", "want", "need", "love"),
        "i'm" to listOf("going", "so", "happy", "working", "here", "ready", "sorry"),
        "you" to listOf("are", "can", "have", "want", "know", "need", "should"),
        "you're" to listOf("welcome", "amazing", "right", "the", "doing", "awesome"),
        "we" to listOf("are", "can", "will", "have", "need", "should", "got"),
        "thank" to listOf("you", "god", "goodness"),
        "thanks" to listOf("so", "for", "a", "again", "everyone"),
        "happy" to listOf("birthday", "to", "new", "holidays", "friday", "weekend"),
        "good" to listOf("morning", "night", "evening", "afternoon", "luck", "job", "idea"),
        "how" to listOf("are", "is", "do", "about", "many", "much", "long"),
        "what" to listOf("is", "are", "do", "about", "time", "do", "you"),
        "where" to listOf("are", "is", "do", "did", "can"),
        "when" to listOf("are", "is", "do", "will", "can"),
        "see" to listOf("you", "the", "what", "if", "how"),
        "talk" to listOf("to", "soon", "about", "later"),
        "on" to listOf("my", "the", "time", "a", "this"),
        "my" to listOf("way", "friend", "phone", "house", "mind", "favorite"),
        "best" to listOf("regards", "wishes", "friend", "part", "thing"),
        "looking" to listOf("forward", "for", "at", "good", "great"),
        "forward" to listOf("to", "from"),
        "let" to listOf("me", "us", "you", "them"),
        "let's" to listOf("go", "do", "meet", "check", "start", "try"),
        "have" to listOf("a", "to", "you", "been", "fun"),
        "a" to listOf("great", "good", "lot", "little", "few", "new"),
        "in" to listOf("the", "a", "my", "this", "time", "person"),
        "for" to listOf("the", "you", "a", "your", "me", "sure"),
        "to" to listOf("the", "be", "see", "do", "go", "get", "make"),
        "bonjour" to listOf("comment", "à", "tout", "mon"),
        "merci" to listOf("beaucoup", "pour", "infiniment"),
        "buenos" to listOf("dias", "tardes", "noches"),
        "guten" to listOf("morgen", "tag", "abend")
    )
}
