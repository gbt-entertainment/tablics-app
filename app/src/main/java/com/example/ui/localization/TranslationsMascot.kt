package com.example.ui.localization

import com.example.ui.components.MascotEmotion

object MascotPhraseBankLocalized {

    fun phrasesFor(language: AppLanguage): List<Pair<String, MascotEmotion>> = when (language) {
        AppLanguage.EN -> enPhrases
        AppLanguage.AZ -> azPhrases
        AppLanguage.RU -> emptyList() // Handled by MascotPhraseBank.russianPhrases
    }

    private val enPhrases = listOf(
        "Honestly, I'm already tired of studying." to MascotEmotion.SAD,
        "How about a quick tea break?" to MascotEmotion.WINK,
        "How many minutes left until the bell?" to MascotEmotion.SURPRISED,
        "Hang in there, you're doing great!" to MascotEmotion.HAPPY,
        "Homework again... we've got this!" to MascotEmotion.NEUTRAL,
        "Who decided 8 AM is a good study time?!" to MascotEmotion.ANGRY,
        "Time to stretch your neck and shoulders!" to MascotEmotion.HAPPY,
        "I wish the weekend started on Monday." to MascotEmotion.SAD,
        "The textbook won't open itself, sadly." to MascotEmotion.WINK,
        "Stare at your notes long enough and they blink back." to MascotEmotion.SURPRISED,
        "Don't forget to drink some water!" to MascotEmotion.HAPPY,
        "My brain is asking for 5 minutes of quiet." to MascotEmotion.SAD,
        "One more lesson and we're closer to Friday!" to MascotEmotion.HAPPY,
        "Your streak won't keep itself alive!" to MascotEmotion.WINK,
        "Cats are so lucky — they don't go to school." to MascotEmotion.NEUTRAL,
        "Psst, ask Hex AI if you want a quick hint." to MascotEmotion.WINK,
        "All these formulas are making my eyes spin." to MascotEmotion.SAD,
        "Has anyone seen my motivation? It went to recess." to MascotEmotion.SURPRISED,
        "Back straight, eyes sharp — let's get an A!" to MascotEmotion.HAPPY,
        "If I close my notebook, does the homework disappear?" to MascotEmotion.SURPRISED,
        "Let's finish one more paragraph and rest!" to MascotEmotion.WINK,
        "Whoa, you're flying through your tasks today!" to MascotEmotion.HAPPY,
        "Completed homework gives +50 TabCoins, by the way!" to MascotEmotion.WINK,
        "Shh, complex thinking is in progress." to MascotEmotion.NEUTRAL,
        "Looking at the timetable dreaming of Saturday." to MascotEmotion.SAD,
        "You're a productivity machine today!" to MascotEmotion.HAPPY,
        "Five-minute break, then right back into action." to MascotEmotion.HAPPY,
        "My batteries drain faster than my phone's." to MascotEmotion.SAD,
        "Step by step, everything will work out great!" to MascotEmotion.HAPPY,
        "Remember to check off lessons with a quick swipe!" to MascotEmotion.HAPPY,
        "Let's save some coins for a new app theme!" to MascotEmotion.HAPPY,
        "Take a deep breath. You're doing awesome!" to MascotEmotion.HAPPY,
        "No panic! Everything is under control." to MascotEmotion.WINK,
        "Your streak is growing super fast!" to MascotEmotion.HAPPY,
        "Don't give up, even if the topic feels tricky!" to MascotEmotion.HAPPY,
        "Every solved problem makes you sharper!" to MascotEmotion.HAPPY,
        "Break time is humanity's greatest invention." to MascotEmotion.HAPPY,
        "I believe in you more than in my alarm clock." to MascotEmotion.WINK,
        "Tried tapping the mic button in search?" to MascotEmotion.SURPRISED,
        "I'm keeping an eye on your schedule, don't worry." to MascotEmotion.WINK
    )

    private val azPhrases = listOf(
        "Düzü, artıq oxumaqdan yorulmuşam." to MascotEmotion.SAD,
        "Bəlkə çay fasiləsi verək?" to MascotEmotion.WINK,
        "Zəngə neçə dəqiqə qalıb?" to MascotEmotion.SURPRISED,
        "Döz, az qalıb, əla gedirsən!" to MascotEmotion.HAPPY,
        "Yenə ev tapşırığı... Amma öhdəsindən gələrik!" to MascotEmotion.NEUTRAL,
        "Səhər saat 8-də dərsi kim icad edib?!" to MascotEmotion.ANGRY,
        "Boyunu və çiyinlərini açmaq vaxtıdır." to MascotEmotion.HAPPY,
        "Kaş tətil elə bazar ertəsindən başlayardı." to MascotEmotion.SAD,
        "Dərslik təəssüf ki, öz-özünə açılmır." to MascotEmotion.WINK,
        "Su içməyi unutma, afərin sənə!" to MascotEmotion.HAPPY,
        "Beynim 5 dəqiqə sakitlik istəyir." to MascotEmotion.SAD,
        "Daha bir dərs — və cüməyə yaxınıq!" to MascotEmotion.HAPPY,
        "Zərbə rejimini qorumağı unutma!" to MascotEmotion.WINK,
        "Pişiklərə həsəd aparıram — onlar məktəbə getmir." to MascotEmotion.NEUTRAL,
        "Pıss, çətin olsa Hex AI-dan kömək soruş." to MascotEmotion.WINK,
        "Bu düsturlardan artıq gözlərim yoruldu." to MascotEmotion.SAD,
        "Motivasiyamı görən olub? Tənəffüsə çıxıb." to MascotEmotion.SURPRISED,
        "Düz otur, diqqətli ol — əla qiymət alırıq!" to MascotEmotion.HAPPY,
        "Dəftəri bağlasam, tapşırıq yoxa çıxmaz ki?" to MascotEmotion.SURPRISED,
        "Gəl heç olmasa bir bölməni bitirək, sonra dincələk!" to MascotEmotion.WINK,
        "Əla, bu gün hər şeyi çox tez edirsən!" to MascotEmotion.HAPPY,
        "Bitmiş ev tapşırığına +50 TabCoins verilir!" to MascotEmotion.WINK,
        "Sakit, ciddi düşüncə prosesi gedir." to MascotEmotion.NEUTRAL,
        "Cədvələ baxıb şənbəni arzulayıram." to MascotEmotion.SAD,
        "Bu gün məhsuldarlıq maşını kimisən!" to MascotEmotion.HAPPY,
        "5 dəqiqə istirahət — və yenidən işə." to MascotEmotion.HAPPY,
        "Batareyalarım telefondan tez bitir." to MascotEmotion.SAD,
        "Hər şey əla olacaq, sadəcə addım-addım get!" to MascotEmotion.HAPPY,
        "Dərsləri sürüşdürərək qeyd etməyi unutma!" to MascotEmotion.HAPPY,
        "Yeni tema üçün sikkə yığaq!" to MascotEmotion.HAPPY,
        "Dərin nəfəs al. Səndə hər şey super alınır!" to MascotEmotion.HAPPY,
        "Təşvişə düşmə! Hər şey nəzarət altındadır." to MascotEmotion.WINK,
        "Mövzu qarışıq görünsə də təslim olma!" to MascotEmotion.HAPPY,
        "Həll olunan hər tapşırıq səni daha güclü edir!" to MascotEmotion.HAPPY,
        "Tənəffüs bəşəriyyətin ən yaxşı ixtirasıdır." to MascotEmotion.HAPPY,
        "Sənə zəngli saatımdan daha çox inanıram." to MascotEmotion.WINK,
        "Axtarışda mikrofon düyməsini yoxladın?" to MascotEmotion.SURPRISED,
        "Cədvəlinə nəzarət edirəm, narahat olma." to MascotEmotion.WINK,
        "Hex AI sənə kömək etməyə hazırdır!" to MascotEmotion.WINK
    )
}
